<div align="center">

<img src="branding/banner.gif" alt="Create: Harmonograph. Two shafts. One pen." width="100%">

**A drawing machine for [Create](https://modrinth.com/mod/create).**<br>
Give it two spinning shafts, and it draws a pattern that you can hang on your wall.

<a href="https://www.curseforge.com/minecraft/mc-mods/create-harmonograph"><img src="branding/badges/curseforge.png" alt="Download on CurseForge" height="48"></a>
<a href="https://github.com/ISenseHostility/Create-Harmonograph/issues"><img src="branding/badges/issues.png" alt="Found a bug? Tell me" height="48"></a>
<a href="LICENSE"><img src="branding/badges/license.png" alt="License: MIT" height="48"></a>

<a href="#versions"><img src="branding/badges/lts-1.20.1.png" alt="LTS version: 1.20.1" height="48"></a>
<a href="#versions"><img src="branding/badges/lts-1.21.1.png" alt="LTS version: 1.21.1" height="48"></a>
<a href="#versions"><img src="branding/badges/lts-26.png" alt="LTS version: 26.x" height="48"></a>

<a href="#versions"><img src="branding/badges/forge.png" alt="Available for Forge" height="48"></a>
<a href="#versions"><img src="branding/badges/neoforge.png" alt="Available for NeoForge" height="48"></a>
<a href="#versions"><img src="branding/badges/fabric.png" alt="Available for Fabric" height="48"></a>
<a href="#versions"><img src="branding/badges/create.png" alt="Requires Create" height="48"></a>

</div>

## What it does

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="branding/ratio.gif" alt="Two spinning arms move one pen, which draws flowers with three and five points" width="100%">
      <h3>Spin it</h3>
      Put a shaft below each arm. The ratio between their speeds decides the pattern: 32 and 64 RPM in opposite directions gives three points, 32 and 128 RPM gives five. Reverse one of them and you get something completely different.
    </td>
    <td width="50%" valign="top">
      <img src="branding/layer.gif" alt="A sheet of paper gets a blue, an orange and a teal pattern on top of each other" width="100%">
      <h3>Layer it</h3>
      Any dye works as ink, and one dye is one line. Use another dye on a finished drawing to draw over it with a new ratio. With a wrench you can also change how far each arm reaches, from the edge of the paper to just a small circle. An iron ingot on an arm is a weight: that arm swings less and less far, and the line spirals inwards.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="branding/hang.gif" alt="A drawing on a brick wall that gets larger, while two people look at it" width="100%">
      <h3>Hang it</h3>
      Use a drawing on a wall, floor or ceiling to hang it there. A wrench makes it larger, up to 8x8 blocks. The lines stay thin and sharp, because the game remembers the settings of a drawing instead of a picture. With a glow ink sac, it glows in the dark, and a stick or a brass sheet gives it a frame. Drawings also ride along on trains and other contraptions.
    </td>
    <td width="50%" valign="top">
      <img src="branding/automate.gif" alt="A deployer puts new paper on the table as soon as a lamp lights up" width="100%">
      <h3>Automate it</h3>
      A comparator shows how far the pen is, and gives a full signal of 15 when the drawing is done. Hoppers, funnels and belts bring paper and dye, and take the drawing when it is finished. Deployers can add ink too, and swap a finished drawing for new paper. A Display Link on the table shows the progress, the speed ratio or the pattern.
    </td>
  </tr>
</table>

<div align="center">
  <img src="branding/screenshot.png" alt="A harmonograph draws a flower in a workshop with drawings on its walls, in Minecraft" width="85%">
</div>

## How to make one

<img src="branding/recipe-harmonograph.gif" alt="A feather above three wooden slabs. Below them an andesite casing between two andesite alloy. This makes one harmonograph." width="384"> <img src="branding/recipe-drawing-arm.gif" alt="Two iron sheets and an andesite alloy on the top row. Below the alloy an andesite casing, and below that a shaft. This makes two drawing arms." width="384">

One harmonograph needs two drawing arms, which is exactly what one recipe makes. Put them on any two sides of the table. Hold **Shift** over an item for a summary, or hold **W** to Ponder about it.

One source of rotation is enough: put the arms on two neighbouring sides, with a cogwheel below one and a large cogwheel below the other. These connect, and give you the ratio for three points.

## Versions

<img src="branding/badges/lts-1.20.1.png" alt="LTS version: 1.20.1" height="36"> <img src="branding/badges/lts-1.21.1.png" alt="LTS version: 1.21.1" height="36"> <img src="branding/badges/lts-26.png" alt="LTS version: 26.x" height="36">

Minecraft **1.20.1**, **1.21.1** and **26.x** are the long-term support (LTS) versions of this mod. All of them have the same features, and new versions of the mod come out for all of them.

| Minecraft | Mod loader | You also need | Support |
| --- | --- | --- | --- |
| 1.20.1 | Forge or NeoForge | [Create](https://modrinth.com/mod/create) 6.0.8 | **LTS** |
| 1.20.1 | Fabric | [Create Fabric](https://modrinth.com/mod/create-fabric) 6.0.8, [Fabric API](https://modrinth.com/mod/fabric-api) | **LTS** |
| 1.21.1 | NeoForge | [Create](https://modrinth.com/mod/create) 6.0.10 | **LTS** |
| 26.1.2 | Fabric | [Create Fly](https://modrinth.com/mod/create-fly) 6.0.9, [Fabric API](https://modrinth.com/mod/fabric-api) | **LTS** |
| 26.2 | Fabric | [Create Fly](https://modrinth.com/mod/create-fly) 6.0.9, [Fabric API](https://modrinth.com/mod/fabric-api) | **LTS** |
| 26.3 | Fabric | [Create Fly](https://modrinth.com/mod/create-fly) 6.0.9, [Fabric API](https://modrinth.com/mod/fabric-api) | **LTS** |

Is your combination not in the table? Then there is no Create for it yet. Create Fly is an unofficial version of Create for newer versions of Minecraft.

Put the jar in your `mods` folder, together with the mods from the table. On a server, both the server and the players need it.

## Building it yourself

You need Java 25 to run Gradle, and Java 17 and 21 for the older versions of Minecraft. Gradle finds them itself if they are installed. On Windows, use `gradlew.bat` instead of `./gradlew`.

| Command | What it does |
| --- | --- |
| `./gradlew build` | Makes all six jars, in `versions/<version>/build/libs` |
| `./gradlew :neoforge-1.21.1:runClient` | Starts the game with Create and this mod |
| `./gradlew :neoforge-1.21.1:runGameTests` | Runs the in-game tests and stops |
| `python3 tools/test_jars.py --accept-eula` | Tests the finished jars on real servers. It accepts the [Minecraft EULA](https://aka.ms/MinecraftEULA) for you |
| `tools/client_test/run.sh neoforge-1.21.1` | Plays the real game without a screen, and takes screenshots |

Replace `neoforge-1.21.1` with the name of any other folder in `versions`.

### Where things are

| Folder or file | What is in it |
| --- | --- |
| `shared/all` | Everything that is the same everywhere: how a line is calculated and drawn, models, textures and texts |
| `shared/create` | The code for 1.20.1 and 1.21.1, which use Create |
| `shared/create-fly` | The code for 26.x, which uses Create Fly |
| `shared/minecraft-1.20.1` | What 1.20.1 has in another place or format, such as the recipes |
| `shared/gametest-resources` | The empty room that the in-game tests of 1.20.1 and 1.21.1 use |
| `versions` | One small project for every version, with its settings and what only that mod loader needs |
| `tools` | The scripts that make the models, textures and Ponder scenes, and the tests with real servers and the real game |
| `releases.json` | Which files of every version are on CurseForge |
| `branding` | The pictures on this page, `generate.py` that draws them, and the text for CurseForge |

### Publishing

[`publish.yml`](.github/workflows/publish.yml) uploads all versions to CurseForge when you publish a release on GitHub.

1. Once: add a secret named `CURSEFORGE_TOKEN` and a variable named `CURSEFORGE_PROJECT_ID` to the repository, under **Settings > Secrets and variables > Actions**.
2. Change `mod_version` in `gradle.properties`, and write what is new in `CHANGELOG.md`.
3. Publish a release with that version as its tag, for example `v1.0.0`.

To see what it would do first, start the workflow by hand from the **Actions** page. That is a dry run, unless you turn it off.

## License

[MIT](LICENSE). This is an addon by a fan, not an official part of Create.
