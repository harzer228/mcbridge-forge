import argparse
import hashlib
import io
import os
import subprocess
import tempfile
import zipfile
from pathlib import Path

ВЛОЖЕННЫЙ_RUNTIME = "mcbridge/mcbridge-runtime.jar"


def состав(архив, имя, отчёт):
    записи = архив.infolist()
    if len(записи) != len({запись.filename for запись in записи}):
        raise ValueError(f"{имя}: повторяющиеся имена записей")
    if ошибка := архив.testzip():
        raise ValueError(f"{имя}: повреждена запись {ошибка}")
    отчёт.write(f"\n{имя}\n")
    for запись in записи:
        отчёт.write(f"{запись.file_size:>10}  {запись.filename}\n")
    return [запись.filename[:-6].replace("/", ".") for запись in записи
            if запись.filename.endswith(".class") and запись.filename.startswith("ru/mcbridge/")
            and not запись.filename.startswith("ru/mcbridge/internal/")]


def main():
    parser = argparse.ArgumentParser(description="Состав JAR и байткод классов моста без запуска мода.")
    parser.add_argument("jar", type=Path)
    parser.add_argument("--out", type=Path, default=Path("audit.txt"))
    parser.add_argument("--sha256", help="Ожидаемый SHA-256")
    args = parser.parse_args()
    файл = args.jar.resolve()
    if args.out.resolve() == файл:
        parser.error("--out должен указывать на отдельный файл")
    with файл.open("rb") as поток:
        хэш = hashlib.file_digest(поток, "sha256").hexdigest()
    if args.sha256 and args.sha256.casefold() != хэш:
        parser.error(f"SHA-256 не совпадает. Получен {хэш}")

    javap = "javap"
    if каталог := os.environ.get("JAVA_HOME"):
        javap = Path(каталог) / "bin" / ("javap.exe" if os.name == "nt" else "javap")
    with tempfile.TemporaryDirectory() as временный, args.out.open("w", encoding="utf-8") as отчёт:
        отчёт.write(f"SHA-256 {хэш}\n")
        with zipfile.ZipFile(файл) as архив:
            классы = состав(архив, файл.name, отчёт)
            цели = [(файл, классы)]
            if ВЛОЖЕННЫЙ_RUNTIME in архив.namelist():
                данные = архив.read(ВЛОЖЕННЫЙ_RUNTIME)
                путь = Path(временный) / "mcbridge-runtime.jar"
                путь.write_bytes(данные)
                with zipfile.ZipFile(io.BytesIO(данные)) as runtime:
                    цели.append((путь, состав(runtime, ВЛОЖЕННЫЙ_RUNTIME, отчёт)))
        for jar, имена in цели:
            if имена:
                отчёт.write(f"\nКлассы проекта в {jar.name}\n")
                вывод = subprocess.check_output(
                    [javap, "-J-Dfile.encoding=UTF-8", "-J-Dstdout.encoding=UTF-8", "-p", "-s", "-c",
                     "-classpath", jar, *имена],
                    encoding="utf-8",
                )
                отчёт.write(вывод)
    print(хэш, args.out)


if __name__ == "__main__":
    main()
