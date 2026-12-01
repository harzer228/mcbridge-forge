import argparse
import hashlib
import json
import os
import re
import subprocess
import tempfile
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

КОРЕНЬ = Path(__file__).resolve().parent
ЯДРО = "mcbridge-core-0.2.0.jar"
ВЕРСИЯ_FORGE = "1.21.1-52.1.20"


def sha256(файл):
    with файл.open("rb") as поток:
        return hashlib.file_digest(поток, "sha256").hexdigest()


def инструмент(каталог, имя):
    return каталог / "bin" / (имя + (".exe" if os.name == "nt" else "")) if каталог else имя


def скачать(папка, имя, url, отпечаток):
    файл = папка / имя
    if файл.is_file() and sha256(файл) == отпечаток:
        return файл
    with urllib.request.urlopen(url, timeout=60) as ответ:
        данные = ответ.read()
    if hashlib.sha256(данные).hexdigest() != отпечаток:
        raise ValueError(f"{имя}: SHA-256 не совпадает с inputs.json")
    with tempfile.NamedTemporaryFile(dir=папка, delete=False) as временный:
        временный.write(данные)
    путь = Path(временный.name)
    try:
        путь.replace(файл)
    finally:
        путь.unlink(missing_ok=True)
    return файл


def сборка_java(javac, папка, имя, зависимости, исходники):
    выход = папка / имя
    выход.mkdir()
    аргументы = ["-encoding", "UTF-8", "--release", "21", "-g", "-proc:none",
                 "-d", выход.as_posix(), "-classpath",
                 os.pathsep.join(путь.as_posix() for путь in зависимости)]
    аргументы.extend(файл.as_posix() for файл in sorted(исходники))
    файл_аргументов = папка / f"{имя}.args"
    файл_аргументов.write_text("\n".join('"' + аргумент.replace('"', '\\"') + '"' for аргумент in аргументы),
                              encoding="utf-8")
    subprocess.run([javac, "-J-Dfile.encoding=UTF-8", f"@{файл_аргументов}"], check=True)
    return выход


def архив_runtime(выход, каталоги):
    манифест = b"Manifest-Version: 1.0\r\nMixinConfigs: mcbridge.mixins.json\r\n\r\n"
    with zipfile.ZipFile(выход, "w") as архив:
        архив.writestr(zipfile.ZipInfo("META-INF/MANIFEST.MF"), манифест)
        for каталог in каталоги:
            for файл in sorted(каталог.rglob("*")):
                if файл.is_file():
                    архив.writestr(zipfile.ZipInfo(файл.relative_to(каталог).as_posix()), файл.read_bytes())


def main():
    parser = argparse.ArgumentParser(description="Собрать mcbridge-forge 0.2.0 для Forge 52.1.20.")
    parser.add_argument("--forge", type=Path, required=True, help="Каталог клиентской установки Forge 52.1.20")
    parser.add_argument("--java-home", type=Path, default=os.environ.get("JAVA_HOME"), help="Каталог JDK 21")
    parser.add_argument("--core", type=Path, help="Использовать локальный JAR ядра с тем же SHA-256")
    args = parser.parse_args()
    java = инструмент(args.java_home, "java")
    javac = инструмент(args.java_home, "javac")
    версия = subprocess.check_output([javac, "-version"], stderr=subprocess.STDOUT, text=True)
    if not re.search(r"\bjavac 21(?:[.\s]|$)", версия):
        parser.error(f"Требуется JDK 21. Найден {версия.strip()}.")
    список = json.loads((КОРЕНЬ / "inputs.json").read_text(encoding="utf-8"))
    библиотеки = args.forge.resolve() / "libraries"
    minecraft = библиотеки / f"net/minecraftforge/forge/{ВЕРСИЯ_FORGE}/forge-{ВЕРСИЯ_FORGE}-client.jar"
    if not minecraft.is_file():
        parser.error(f"В каталоге Forge отсутствует {minecraft.name}. Нужна клиентская установка 52.1.20.")
    библиотеки_forge = sorted(файл for файл in библиотеки.rglob("*.jar")
                             if файл != minecraft and not файл.name.endswith("-sources.jar"))
    входы = КОРЕНЬ / ".inputs"
    входы.mkdir(exist_ok=True)
    if args.core:
        ядро = args.core.resolve()
        if sha256(ядро) != список[ЯДРО][1]:
            parser.error("Хэш локального ядра отличается от inputs.json.")
        del список[ЯДРО]
    with ThreadPoolExecutor(max_workers=4) as очередь:
        файлы = dict(zip(список, очередь.map(lambda имя: скачать(входы, имя, *список[имя]), список)))
    зависимости = [файл for имя, файл in файлы.items() if имя.endswith(".jar") and имя not in (ЯДРО, "intermediary.jar")]
    if not args.core:
        ядро = файлы[ЯДРО]
    исходники = КОРЕНЬ / "forge/src"
    папка_сборки = КОРЕНЬ / "build"
    папка_сборки.mkdir(exist_ok=True)
    выход = папка_сборки / "mcbridge-forge-0.2.0.jar"
    with tempfile.TemporaryDirectory(dir=папка_сборки) as временный:
        папка = Path(временный)
        сборщик = сборка_java(javac, папка, "tools", зависимости, (КОРЕНЬ / "tools").glob("*.java"))
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [сборщик, *зависимости])), "ПостроениеТаблицы",
                        файлы["intermediary.jar"], файлы["client.txt"], файлы["server.txt"], папка / "mappings.tiny"],
                       check=True)
        загрузчик = сборка_java(javac, папка, "locator", [ядро, *библиотеки_forge],
                                (исходники / "main/java").rglob("*.java"))
        runtime = сборка_java(javac, папка, "runtime", [minecraft, *библиотеки_forge],
                              (исходники / "runtime/java").rglob("*.java"))
        архив = папка / "mcbridge-runtime.jar"
        архив_runtime(архив, [runtime, исходники / "runtime/resources"])
        # Сборщик читает наши классы как каталог, чтобы не захватить случайные ресурсы.
        классы_ядра = папка / "core"
        with zipfile.ZipFile(ядро) as источник:
            for имя in источник.namelist():
                if re.fullmatch(r"ru/mcbridge/[\w$]+\.class", имя):
                    файл = классы_ядра / имя
                    файл.parent.mkdir(parents=True, exist_ok=True)
                    файл.write_bytes(источник.read(имя))
        временный_jar = папка / выход.name
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [сборщик, *зависимости])), "ru.mcbridge.Упаковка",
                        временный_jar, папка / "mappings.tiny", архив, загрузчик,
                        исходники / "main/resources", классы_ядра, *зависимости], check=True)
        временный_jar.replace(выход)
    отпечаток = f"{sha256(выход)}  {выход.name}"
    выход.with_suffix(".jar.sha256").write_text(отпечаток + "\n", encoding="ascii")
    print(выход)
    print(отпечаток)


if __name__ == "__main__":
    main()
