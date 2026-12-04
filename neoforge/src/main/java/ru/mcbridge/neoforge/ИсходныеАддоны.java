package ru.mcbridge.neoforge;

import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.ILaunchContext;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFileCandidateLocator;
import ru.mcbridge.Мост;

import java.io.IOException;
import java.nio.file.Path;
import java.util.zip.ZipFile;

public final class ИсходныеАддоны implements IModFileCandidateLocator {
    @Override
    public int getPriority() {
        return HIGHEST_SYSTEM_PRIORITY;
    }

    @Override
    public void findCandidates(ILaunchContext контекст, IDiscoveryPipeline загрузка) {
        try {
            for (Path файл : Мост.найтиJAR(FMLPaths.MODSDIR.get())) {
                if (!контекст.isLocated(файл) && исходныйАддон(файл)) {
                    // Дальше ПоискМодов преобразует JAR с учётом уже найденных родных модов.
                    контекст.addLocated(файл);
                }
            }
        } catch (IOException ошибка) {
            загрузка.addIssue(ModLoadingIssue.error("fml.modloadingissue.technical_error",
                    "mcbridge: " + ошибка.getMessage()).withCause(ошибка));
        }
    }

    private static boolean исходныйАддон(Path файл) {
        try (var jar = new ZipFile(файл.toFile())) {
            return jar.getEntry("fabric.mod.json") != null
                    && jar.getEntry("META-INF/neoforge.mods.toml") == null
                    && jar.getEntry("META-INF/mods.toml") == null;
        } catch (IOException нечитаемыйАрхив) {
            // Не помечаем файл, чтобы штатный скан NeoForge сообщил ошибку чтения.
            return false;
        }
    }
}
