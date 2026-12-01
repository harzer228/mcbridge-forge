import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipFile;
import net.fabricmc.mappingio.MappingReader;
import net.fabricmc.mappingio.MappingWriter;
import net.fabricmc.mappingio.adapter.MappingNsRenamer;
import net.fabricmc.mappingio.adapter.MappingSourceNsSwitch;
import net.fabricmc.mappingio.format.MappingFormat;
import net.fabricmc.mappingio.tree.MemoryMappingTree;

class ПостроениеТаблицы {
    public static void main(String[] args) throws Exception {
        var таблица = new MemoryMappingTree();
        try (var архив = new ZipFile(args[0]);
             var вход = new InputStreamReader(архив.getInputStream(архив.getEntry("mappings/mappings.tiny")),
                     StandardCharsets.UTF_8)) {
            MappingReader.read(вход, MappingFormat.TINY_2_FILE, таблица);
        }
        for (int i = 1; i <= 2; i++) {
            Path файл = Path.of(args[i]);
            var имена = MappingReader.getNamespaces(файл, MappingFormat.PROGUARD_FILE);
            var поИсходнымИменам = new MappingSourceNsSwitch(таблица, "official");
            MappingReader.read(файл, MappingFormat.PROGUARD_FILE, new MappingNsRenamer(
                    поИсходнымИменам, Map.of(имена.getFirst(), "named", имена.getLast(), "official")));
        }
        try (var выход = MappingWriter.create(Path.of(args[3]), MappingFormat.TINY_2_FILE)) {
            таблица.accept(выход);
        }
    }
}
