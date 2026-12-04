# Minecraft Loader Bridge for Forge and NeoForge

[Русский](README.md)

The bridge runs Fabric add-ons for Borya on **Minecraft 1.21.1 and Java 21**. Choose the build and the Borya port (`mcfriend` 1.0.0) for your mod loader.

| Mod loader | Build instructions | Release |
|---|---|---|
| Forge **52.1.20** | [Build for Forge](#build-for-forge) | [Forge 0.2.0](https://github.com/harzer228/mcbridge-forge/releases/tag/v0.2.0) |
| NeoForge **21.1.209** | [Build for NeoForge](#build-for-neoforge) | [NeoForge 0.2.0](https://github.com/harzer228/mcbridge-forge/releases/tag/neoforge-v0.2.0) |

## Supported add-ons

| Add-on | Tested version | Original Fabric JAR |
|---|---|---|
| Garden | `1.0.1+1.21.1` | `garden_addon-1.0.1+1.21.1.jar` |
| Herd | `1.0.1+1.21.1` | `herd_addon-1.0.1+1.21.1.jar` |

Garden and Herd were tested individually and together, in single-player and on a dedicated server, on both loaders.

This repository contains the source code for the Forge and NeoForge integrations and the build tools. Each release provides the compiled conversion core as a separate JAR. The build verifies the core's SHA-256, compiles the published Java sources, and assembles the installable mod JAR on your computer.

## Build for Forge

1. Install [Forge 52.1.20](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.21.1.html) using **Install client**. The build tool needs the game directory containing the installer's `libraries` folder.
2. Install JDK 21 and Python 3.11 or later. Set `JAVA_HOME` to your JDK directory or pass `--java-home`.
3. Download or clone this repository. Run the following from its root:

```powershell
python -X utf8 build.py --forge "C:\path\to\.minecraft" --java-home "C:\Program Files\Java\jdk-21"
```

The build checks downloads against [inputs.json](inputs.json). It combines mapping files from Mojang and Fabric locally and caches downloads in `.inputs`. If you already have the core, pass `--core <path to JAR>`. The output is `build/mcbridge-forge-0.2.0.jar` with a SHA-256 file alongside it.

Two builds in the same environment produced SHA-256 `936ea1ebae071d385d61e0548682380fc18aeda79beeb857cee4eea0ff40c233`. Testing covered a dedicated Forge server and client with both add-ons, packet exchange, tilling soil, harvesting crops, milking a cow, and choosing a spot for a pen.

Put the **built** `mcbridge-forge-0.2.0.jar` in `mods` alongside the Forge version of Borya and the original Garden or Herd JARs. You can install either add-on or both. For multiplayer, use the same set of mods on the client and server. Get Minecraft, Borya, and the original add-ons separately.

## Build for NeoForge

Install **NeoForge 21.1.209** and launch the profile once so the launcher downloads the Minecraft libraries. Point the build tool at the installation directory containing `libraries`. You'll need JDK 21 and Python 3.11 or later.

```powershell
python -X utf8 build.py --neoforge "C:\path\to\.minecraft" --java-home "C:\Program Files\Java\jdk-21"
```

The build downloads the core from the release and checks its SHA-256 against `inputs.json`. If you already have the core, pass it with `--core`. Put `build/mcbridge-neoforge-0.2.0.jar`, `mcfriend-1.0.0-1.21.1-neoforge.jar`, and the original Garden and/or Herd JARs listed above into `mods`. Use matching mods on the server and clients in a profile without Connector or Forgified Fabric API.

Garden and Herd were tested individually and together on NeoForge in single-player and on a dedicated server. Both clients opened the skill screens in the combined run, and Borya finished building the pen. Two builds in the same environment produced SHA-256 `3d3f9723f2fb1a190e58354d7ed9ab1f38036f9727c9df91ba3fd30c7d92103d`.

## Compatibility

This is an early release, so you may encounter bugs, especially in modpacks. If a Fabric add-on fails to start, include the add-on, bridge and loader versions, your `latest.log`, and your mod list. Reports for unlisted add-ons are welcome too. [GitHub Issues](https://github.com/harzer228/mcbridge-forge/issues/new)

## Inspect the JAR before installing

```powershell
python -X utf8 audit.py build/mcbridge-neoforge-0.2.0.jar --out audit.txt
Get-FileHash build/mcbridge-neoforge-0.2.0.jar -Algorithm SHA256
Start-MpScan -ScanType CustomScan -ScanPath (Resolve-Path build/mcbridge-neoforge-0.2.0.jar)
```

`audit.py` lists the JAR entries and uses `javap` to print the bridge's bytecode, including its embedded runtime. It accepts Forge and NeoForge builds as well as standalone core JARs. The script reads files locally without launching the mod. Pass `--sha256 <expected hash>` to verify the file automatically. SHA-256 checks file integrity. Antivirus scanning and bytecode inspection serve different purposes.

See [THIRD-PARTY.md](THIRD-PARTY.md) for the origin and licenses of the downloaded libraries. This distribution excludes the source code of Minecraft, Borya, and the add-ons.

## Contributors

- [harzer228](https://github.com/harzer228) — project author.
- ChatGPT — helped with development, testing, and documentation.
