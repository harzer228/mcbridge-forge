package ru.mcbridge.forge;

import cpw.mods.jarhandling.SecureJar;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.moddiscovery.ModFile;
import net.minecraftforge.fml.loading.moddiscovery.ModFileParser;
import net.minecraftforge.forgespi.locating.IDependencyLocator;
import net.minecraftforge.forgespi.locating.IModFile;
import ru.mcbridge.ИсходныеИмена;
import ru.mcbridge.Мост;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class ПоискМодов implements IDependencyLocator {
    @Override
    public List<IModFile> scanMods(Iterable<IModFile> найденные) {
        var родные = new LinkedHashMap<String, String>();
        var родныеАрхивы = new LinkedHashMap<String, Path>();
        найденные.forEach(мод -> {
            if (мод.getModFileInfo() != null) {
                мод.getModInfos().forEach(описание -> {
                    String id = описание.getModId();
                    родные.put(id, описание.getVersion().toString());
                    if (!List.of("minecraft", "forge").contains(id) && Files.isRegularFile(мод.getFilePath())) {
                        родныеАрхивы.put(id, мод.getFilePath());
                    }
                });
            }
        });
        Path кэш = FMLPaths.GAMEDIR.get().resolve(".mcbridge");
        try {
            var файлы = Мост.найтиJAR(FMLPaths.MODSDIR.get());
            boolean клиент = !FMLLoader.getDist().isDedicatedServer();
            if (!Мост.естьFabricКандидат(файлы, родные, клиент)) {
                return List.of();
            }
            if (!Мост.MINECRAFT.equals(родные.get("minecraft")) || !Мост.FORGE.equals(родные.get("forge"))) {
                throw new IllegalStateException("Мост собран для Minecraft " + Мост.MINECRAFT + " и Forge " + Мост.FORGE);
            }
            Path маппинги = извлечь(кэш, "mappings.tiny");
            IModFile minecraft = minecraft(найденные);
            Path именованные = minecraft.findResource("/");
            Path соСсылками = ИсходныеИмена.подготовить(именованные, маппинги,
                    кэш.resolve(Мост.ВЕРСИЯ).resolve(клиент ? "minecraft-client.jar" : "minecraft-server.jar"),
                    List.of(minecraft.getFilePath()));
            Path runtime = извлечь(кэш, "mcbridge-runtime.jar");
            List<Path> classpath = List.of(соСсылками);
            var результаты = Мост.преобразовать(файлы, new Мост.Цель(маппинги, classpath, кэш.resolve("mods"),
                    родные, клиент, родныеАрхивы, runtime, List.of(именованные)));
            if (результаты.isEmpty()) {
                return List.of();
            }
            var моды = new ArrayList<IModFile>();
            моды.add(файл(runtime));
            результаты.forEach(результат -> моды.add(файл(результат)));
            return List.copyOf(моды);
        } catch (IOException ошибка) {
            throw new UncheckedIOException("Не удалось подготовить Fabric-моды: " + ошибка.getMessage(), ошибка);
        }
    }

    private static IModFile minecraft(Iterable<IModFile> найденные) throws IOException {
        for (IModFile мод : найденные) {
            if (Files.isRegularFile(мод.findResource("net", "minecraft", "server", "MinecraftServer.class"))) {
                return мод;
            }
        }
        throw new IOException("Forge не передал класс MinecraftServer в списке кандидатов");
    }

    private IModFile файл(Path путь) {
        return new ModFile(SecureJar.from(путь), this, ModFileParser::modsTomlParser);
    }

    private static Path извлечь(Path кэш, String имя) throws IOException {
        try (InputStream поток = ПоискМодов.class.getResourceAsStream("/mcbridge/" + имя)) {
            if (поток == null) {
                throw new IOException("Сборка моста не содержит " + имя);
            }
            byte[] содержимое = поток.readAllBytes();
            Path папка = кэш.resolve(Мост.ВЕРСИЯ);
            Files.createDirectories(папка);
            Path результат = папка.resolve(имя);
            if (Files.isRegularFile(результат) && java.util.Arrays.equals(содержимое, Files.readAllBytes(результат))) {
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

    @Override
    public String name() {
        return "mcbridge";
    }

    @Override
    public void scanFile(IModFile мод, Consumer<Path> класс) {
        try (var файлы = Files.walk(мод.findResource("/"))) {
            файлы.filter(Files::isRegularFile).filter(путь -> путь.toString().endsWith(".class")).forEach(класс);
        } catch (IOException ошибка) {
            throw new UncheckedIOException("Не удалось прочитать классы " + мод.getFilePath(), ошибка);
        }
    }

    @Override
    public void initArguments(Map<String, ?> аргументы) {}

    @Override
    public boolean isValid(IModFile мод) {
        return мод.getModFileInfo() != null;
    }
}
