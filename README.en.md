# Minecraft Loader Bridge for Forge

[Русский](README.md)

The bridge runs Fabric add-ons for Borya on **Minecraft 1.21.1, Forge 52.1.20, and Java 21**. It requires the native Forge port of Borya (`mcfriend` 1.0.0).

## Supported add-ons

| Add-on | Tested version | Original Fabric JAR |
|---|---|---|
| Garden | `1.0.1+1.21.1` | `garden_addon-1.0.1+1.21.1.jar` |
| Herd | `1.0.1+1.21.1` | `herd_addon-1.0.1+1.21.1.jar` |

Garden and Herd were tested individually and together in single-player and on a dedicated server.

This repository contains the source code for the Forge integration and the build tools. The conversion core is available as a separate [compiled JAR](https://github.com/harzer228/mcbridge-forge/releases/tag/v0.2.0). The build compiles the published Java sources, verifies the core's SHA-256, and assembles the installable mod JAR on your computer.

## Build

1. Install [Forge 52.1.20](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.21.1.html) using **Install client**. The build tool needs the game directory containing the installer's `libraries` folder.
2. Install JDK 21 and Python 3.11 or later. Set `JAVA_HOME` to your JDK directory or pass `--java-home`.
3. Download or clone this repository. Run the following from its root:

```powershell
python -X utf8 build.py --forge "C:\path\to\.minecraft" --java-home "C:\Program Files\Java\jdk-21"
```

The build checks downloads against [inputs.json](inputs.json). It combines mapping files from Mojang and Fabric locally and caches downloads in `.inputs`. If you already have the core, pass `--core <path to JAR>`. The output is `build/mcbridge-forge-0.2.0.jar` with a SHA-256 file alongside it.

Two builds in the same environment produced SHA-256 `936ea1ebae071d385d61e0548682380fc18aeda79beeb857cee4eea0ff40c233`. Testing covered a dedicated Forge server and client with both add-ons, packet exchange, tilling soil, harvesting crops, milking a cow, and choosing a spot for a pen.

Put the **built** `mcbridge-forge-0.2.0.jar` in `mods` alongside the Forge version of Borya and the original Garden or Herd JARs. You can install either add-on or both. For multiplayer, use the same set of mods on the client and server. Get Minecraft, Borya, and the original add-ons separately.

## Compatibility and roadmap

This is an early release, so you may encounter bugs, especially in modpacks with other mods.

If a Fabric add-on fails to start with the bridge, [open a GitHub issue](https://github.com/harzer228/mcbridge-forge/issues/new). Include the add-on name and version, what happens at startup, your `latest.log`, and your mod list. Reports for unlisted add-ons are welcome too.

A **NeoForge** version of the bridge is planned. There's no release date yet.

## Inspect the JAR before installing

```powershell
python -X utf8 audit.py build/mcbridge-forge-0.2.0.jar --out audit.txt
Get-FileHash build/mcbridge-forge-0.2.0.jar -Algorithm SHA256
Start-MpScan -ScanType CustomScan -ScanPath (Resolve-Path build/mcbridge-forge-0.2.0.jar)
```

`audit.py` lists the JAR entries and uses `javap` to print the bridge's bytecode, including its embedded Forge runtime. You can also pass the standalone core JAR to inspect it. The script reads files locally without launching the mod. Pass `--sha256 <expected hash>` to verify the file automatically. SHA-256 checks file integrity. Antivirus scanning and bytecode inspection serve different purposes.

See [THIRD-PARTY.md](THIRD-PARTY.md) for the origin and licenses of the downloaded libraries. This distribution excludes the source code of Minecraft, Borya, and the add-ons.

## Contributors

- [harzer228](https://github.com/harzer228) — project author.
- ChatGPT — helped with development, testing, and documentation.
