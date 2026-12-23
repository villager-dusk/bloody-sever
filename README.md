# Bloody Sever

The first generation models severed limbs using skeleton data and mesh cutting. Start with [CutGeometry](forge-1.19.2/src/main/java/dev/bloodysever/CutGeometry.java) in the Forge 1.19.2 and 1.20.1 source.

[CurseForge downloads](https://www.curseforge.com/minecraft/mc-mods/bloody-sever) · [Source terms](LICENSE) · [Third-party notices](THIRD_PARTY.md)

**All Rights Reserved.** This is a public source snapshot. The project does not grant an open-source license.

## Install and build

1. Create a separate Forge profile for the chosen Minecraft version. Check the release file’s dependencies, add the matching JARs to `mods/` and launch the profile. Check the Mods screen before opening an existing save.
2. For source work, select the directory containing the matching build guide. Use JDK 17. Supply the listed Epic Fight and BloodyBits JARs in the selected libs directory.
3. From that directory run `.\gradlew.bat build` in PowerShell or `bash gradlew build` in a Unix shell. Check `build/libs/` after success. A clean build and equivalence to published files remain unverified.

**Build guides** · [forge-1.19.2](forge-1.19.2/BUILDING.md) · [forge-1.20.1](forge-1.20.1/BUILDING.md)

## Source history and bug reports

Latest Java import · [2026-12-09 · 4cdaf39](https://github.com/villager-dusk/bloody-sever/commit/4cdaf39e2ffa6824def9e30fafe9e939d20065a6). The CurseForge counter covers the project’s file history.

[Report a problem](https://github.com/villager-dusk/bloody-sever/issues) with exact Forge and mod versions, steps, expected behavior and a redacted log. Name the mob, model, hit direction and first-generation file. The shared release page now features [Bloody Sever II](https://github.com/villager-dusk/bloody-sever-ii). Check the file generation before installing. Discuss proposed changes before sharing patches. Keep third-party JARs out of reports.

## 中文说明

项目源码采用 All Rights Reserved。第三方组件保留原有许可。

- [forge-1.19.2](forge-1.19.2/BUILDING.md)
- [forge-1.20.1](forge-1.20.1/BUILDING.md)
