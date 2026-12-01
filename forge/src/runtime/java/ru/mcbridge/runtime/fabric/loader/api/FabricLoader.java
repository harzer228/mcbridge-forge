package ru.mcbridge.runtime.fabric.loader.api;

import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;

public interface FabricLoader {
    static FabricLoader getInstance() {
        return Экземпляр.LOADER;
    }

    boolean isModLoaded(String modId);

    final class Экземпляр {
        private static final FabricLoader LOADER = id -> {
            LoadingModList список = FMLLoader.getLoadingModList();
            if (список == null) {
                throw new IllegalStateException("Forge ещё не сформировал итоговый список модов");
            }
            return список.getModFileById(id) != null;
        };

        private Экземпляр() {}
    }
}
