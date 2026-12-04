# Сторонние компоненты

Точные версии, URL и SHA-256 находятся в [inputs.json](inputs.json). Установочный JAR собирается локально из этих библиотек. Публичный JAR ядра содержит скомпилированный код моста.

| Компонент | Версия | Исходный проект |
|---|---|---|
| Tiny Remapper | 0.15.0 | [FabricMC](https://github.com/FabricMC/tiny-remapper), LGPL-3.0 |
| Mapping IO | 0.8.0 | [FabricMC](https://github.com/FabricMC/mapping-io), Apache-2.0 |
| Fabric Loader | 0.16.14 | [FabricMC](https://github.com/FabricMC/fabric-loader), Apache-2.0 |
| ASM | 9.10.1 | [OW2](https://gitlab.ow2.org/asm/asm), BSD-3-Clause |
| Gson | 2.11.0 | [Google](https://github.com/google/gson), Apache-2.0 |
| Intermediary | 1.21.1 | [FabricMC](https://github.com/FabricMC/intermediary) |
| Официальные таблицы имён Minecraft | 1.21.1 | [Mojang](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json), условия в начале скачиваемых файлов |

Сборщик меняет пространства имён классов библиотек, чтобы их версии не конфликтовали с Forge или NeoForge. Изменение выполняется [исходником упаковщика](tools/Упаковка.java) во время локальной сборки. Minecraft, Forge и NeoForge принадлежат их авторам. Автор мода «Боря» — Donila.
