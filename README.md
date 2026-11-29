# hierophantics for NeoForge 26.3

**Unofficial port for Minecraft 26.3, NeoForge 26.3.0.98 through 26.3.0.102 and Java 25.** All credit for the original project goes to its original owners, authors and credited contributors. [Original project](https://github.com/Robotgiggle/hierophantics) · [Pinned source and original notices](https://github.com/Robotgiggle/hierophantics/tree/120756cfe9f94669c5f920229d0934129fd4bfb3)

Please do not open pull requests on this fork. Send proposed changes for the original project to its maintainers under their contribution rules. Report problems specific to the NeoForge 26.3 port in this fork’s issue tracker when enabled. See the original material below for its authors, artist, translation, and contributor credits and relative asset links. Recorded attribution: Robotgiggle (2025)

## Build the port

From the root of a local checkout of the `neoforge-26.3` branch, use JDK 25 and the Gradle wrapper in `port/`. Guide conversion also uses Python 3. The first build needs network access for the wrapper, plugins and ordinary Gradle dependencies.

Set `HEXPORT_MAVEN` to a Maven directory containing the exact paths and SHA-256 values in the [build-input lock](port/dependency-lock.json). Use the pinned Hex Casting JAR and POM and any additional files listed for this project. The historical HexPort-produced artifacts are currently available through the local build-input kit. A fresh checkout needs access to those exact files before it can build.

```sh
cd port
./gradlew "-PhexLocalMaven=${HEXPORT_MAVEN:?Set HEXPORT_MAVEN to the extracted maven directory}" :jar
```

In Windows PowerShell, run `cd port` followed by `.\gradlew.bat "-PhexLocalMaven=$env:HEXPORT_MAVEN" :jar`. The gameplay JAR appears in `port/build/libs/` relative to the repository root. Copy that JAR and its required mods into a fresh NeoForge 26.3.0.98 through 26.3.0.102 profile’s `mods/` directory.

### Required runtime dependencies

- Hex Casting `[1.0.0]`
- Kotlin for Forge `[6.4.0,)`

### Optional runtime integrations

No addon-specific optional loader dependencies are declared.

### Pinned local build and verification inputs

- `at.petrak.hexcasting:hexcasting:1.0.0+26.3.r34.e4eb6b46ee9b` (pinned-base)

## Notices

The original notice and upstream authoring files are retained at their original paths. The port build also carries the applicable project notice. The pinned upstream source remains at the repository root. The NeoForge 26.3 implementation, build, and guide inputs live in `port/`. [Port provenance](port/PORT-SOURCE.json)


## Original upstream documentation

# Hierophantics
[![powered by hexdoc](https://img.shields.io/endpoint?url=https://hexxy.media/api/v0/badge/hexdoc?label=1)](https://github.com/hexdoc-dev/hexdoc)

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/hierophantics) | [Modrinth](https://modrinth.com/mod/hierophantics) | [Web Book](https://robotgiggle.github.io/hierophantics)

An addon to Hex Casting that lets you embed extracted minds into yourself to make conditional hexes, or into villagers to merge and upgrade them. Inspired by a certain concept from the Foundryside trilogy.

Insert villager minds into yourself by laying on an Imbuement Bed and flaying an apprentice-level villager into the bed block. You can then configure the minds to cast hexes for you based on various trigger conditions (when I take damage, when I break a block, etc). With enough minds, you can have an automated reponse set up for any eventuality!

Insert allay minds into yourself via the same process as above, but with an allay rather than a villager. Rather than providing automated casting, this grants a temporary status effect that significantly reduces the amount of media you spend on all your spells. It may also have some interesting effects on your perception of the world...

Insert villager minds into another villager by letting it sleep on the Imbuement Bed and flaying any other villager into the bed block. The sleeping villager's level will be increased by one tier, and all the trade offers from the flayed villager will be transferred into the sleeping one. You can use this to easily upgrade villagers for other flay recipes, or to merge entire trading halls into a single villager!

## Build inputs from public sources

To prepare the locked dependencies from public sources, use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod/blob/neoforge-26.3/port/README.md#build-from-source) with this port and its producer checkouts. Pass its Maven directory to the documented wrapper command.
