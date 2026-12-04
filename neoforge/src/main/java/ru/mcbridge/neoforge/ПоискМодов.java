package ru.mcbridge.neoforge;

import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.locating.IDependencyLocator;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.IncompatibleFileReporting;
import net.neoforged.neoforgespi.locating.ModFileDiscoveryAttributes;
import ru.mcbridge.ИсходныеИмена;
import ru.mcbridge.Загрузчик;
import ru.mcbridge.Мост;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

public final class ПоискМодов implements IDependencyLocator {
    @Override
    public int getPriority() {
        return LOWEST_SYSTEM_PRIORITY;
    }

    @Override
    public void scanMods(List<IModFile> найденные, IDiscoveryPipeline загрузка) {
        var родные = new LinkedHashMap<String, String>();
        var родныеАрхивы = new LinkedHashMap<String, Path>();
        найденные.forEach(мод -> мод.getModInfos().forEach(описание -> {
            String id = описание.getModId();
            родные.put(id, описание.getVersion().toString());
            if (!List.of("minecraft", "neoforge").contains(id) && Files.isRegularFile(мод.getFilePath())) {
                родныеАрхивы.put(id, мод.getFilePath());
            }
        }));
        try {
            var файлы = Мост.найтиJAR(FMLPaths.MODSDIR.get());
            boolean клиент = FMLLoader.getDist().isClient();
            if (!Мост.естьFabricКандидат(файлы, родные, клиент)) {
                return;
            }
            var загрузчик = Загрузчик.NEOFORGE;
            if (!Мост.MINECRAFT.equals(родные.get("minecraft")) || !загрузчик.версия.equals(родные.get(загрузчик.id))) {
                throw new IOException("Мост собран для Minecraft " + Мост.MINECRAFT + " и NeoForge " + загрузчик.версия);
            }
            if (родные.containsKey("connector") || родные.containsKey("forgified_fabric_api")) {
                throw new IOException("Для mcbridge требуется профиль без Sinytra Connector и Forgified Fabric API");
            }
            Path кэш = FMLPaths.GAMEDIR.get().resolve(".mcbridge").resolve("neoforge");
            Path маппинги = извлечь(кэш, "mappings.tiny");
            var minecraft = найтиMinecraft(найденные);
            Path именованные = minecraft.findResource("/");
            Path исходные = ИсходныеИмена.подготовить(именованные, маппинги,
                    кэш.resolve(Мост.ВЕРСИЯ).resolve(клиент ? "minecraft-client.jar" : "minecraft-server.jar"),
                    List.of(minecraft.getFilePath()));
            Path runtime = извлечь(кэш, "mcbridge-runtime.jar");
            var результаты = Мост.преобразовать(файлы, new Мост.Цель(маппинги, List.of(исходные),
                    кэш.resolve("mods"), родные, клиент, родныеАрхивы, runtime, классыЗапуска(именованные), загрузчик));
            if (!результаты.isEmpty()) {
                добавить(загрузка, runtime);
                результаты.forEach(результат -> добавить(загрузка, результат));
            }
        } catch (IOException ошибка) {
            загрузка.addIssue(ModLoadingIssue.error("fml.modloadingissue.technical_error",
                    "mcbridge: " + ошибка.getMessage()).withCause(ошибка));
        }
    }

    private static List<Path> классыЗапуска(Path minecraft) throws IOException {
        // Миксин-плагины аддонов используют ASM игрового загрузчика. Его модули
        // находятся в загрузочном слое, а не в списке модов NeoForge.
        var классы = new ArrayList<Path>();
        классы.add(minecraft);
        Path библиотеки = Path.of(System.getProperty("libraryDirectory", "libraries"));
        for (String имя : List.of("asm", "asm-tree", "asm-commons", "asm-analysis", "asm-util")) {
            Path архив = библиотеки.resolve("org/ow2/asm/" + имя + "/9.8/" + имя + "-9.8.jar");
            if (!Files.isRegularFile(архив)) {
                throw new IOException("NeoForge не предоставил библиотеку " + архив);
            }
            классы.add(архив);
        }
        return классы;
    }

    private static IModFile найтиMinecraft(List<IModFile> найденные) throws IOException {
        for (IModFile мод : найденные) {
            if (Files.isRegularFile(мод.findResource("net", "minecraft", "server", "MinecraftServer.class"))) {
                return мод;
            }
        }
        throw new IOException("NeoForge не передал класс MinecraftServer в списке кандидатов");
    }

    private static void добавить(IDiscoveryPipeline загрузка, Path путь) {
        загрузка.addPath(путь, ModFileDiscoveryAttributes.DEFAULT, IncompatibleFileReporting.ERROR);
    }

    private static Path извлечь(Path кэш, String имя) throws IOException {
        try (var поток = ПоискМодов.class.getResourceAsStream("/mcbridge/" + имя)) {
            if (поток == null) {
                throw new IOException("Сборка моста не содержит " + имя);
            }
            byte[] содержимое = поток.readAllBytes();
            Path папка = кэш.resolve(Мост.ВЕРСИЯ);
            Files.createDirectories(папка);
            Path результат = папка.resolve(имя);
            if (Files.isRegularFile(результат) && Arrays.equals(содержимое, Files.readAllBytes(результат))) {
                return результат;
            }
            Path временный = Files.createTempFile(папка, имя, ".tmp");
            try {
                Files.write(временный, содержимое);
                return Files.move(временный, результат, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(временный);
            }
        }
    }
}
