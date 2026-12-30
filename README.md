# hexpose for NeoForge 26.3

**Unofficial port for Minecraft 26.3, NeoForge 26.3.0.98 through 26.3.0.102 and Java 25.** All credit for the original project goes to its original owners, authors and credited contributors. [Original project](https://github.com/miyucomics/hexpose) · [Pinned source and original notices](https://github.com/miyucomics/hexpose/tree/9f97e8482d369de3bd2f3e2ae4a803b071521f83)

Please do not open pull requests on this fork. Send proposed changes for the original project to its maintainers under their contribution rules. Report problems specific to the NeoForge 26.3 port in this fork’s issue tracker when enabled. See the original material below for its authors, artist, translation, and contributor credits and relative asset links. Recorded attribution: Miyu (2026)

## Build the port

From the root of a local checkout of the `neoforge-26.3` branch, use JDK 25 and the included Gradle wrapper. Guide conversion also uses Python 3. The first build needs network access for the wrapper, plugins and ordinary Gradle dependencies.

Set `HEXPORT_MAVEN` to a Maven directory containing the exact paths and SHA-256 values in the [build-input lock](dependency-lock.json). Use the pinned Hex Casting JAR and POM and any additional files listed for this project. Use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod#build-from-source) to produce the locked inputs from sibling checkouts.

```sh
./gradlew "-PhexLocalMaven=${HEXPORT_MAVEN:?Set HEXPORT_MAVEN to the extracted maven directory}" :jar
```

In Windows PowerShell, run `.\gradlew.bat "-PhexLocalMaven=$env:HEXPORT_MAVEN" :jar`. The gameplay JAR appears in `build/libs/` relative to the repository root. Copy that JAR and its required mods into a fresh NeoForge 26.3.0.98 through 26.3.0.102 profile’s `mods/` directory.

### Required runtime dependencies

- Hex Casting `[1.0.0]`
- Kotlin for Forge `[6.4.0,)`
- MoreIotas `[0.1.2+26.3.1,)`

### Optional runtime integrations

No addon-specific optional loader dependencies are declared.

### Pinned local build and verification inputs

- `at.petrak.hexcasting:hexcasting:1.0.0+26.3.r35.8c7ca0dc8cf1` (pinned-base)
- `org.hexcasting.addons.fixture:moreiotas:0.1.2+26.3.1.r34.b22010d34be5` (hexpose-runtime)

## Notices

The original notice and upstream authoring files are available in the pinned source. The port build also carries the applicable project notice. The pinned revision above preserves the original source. The root contains the NeoForge 26.3 build. [Port provenance](PORT-SOURCE.json)


## Original upstream documentation

# Hexpose

A Hexcasting addon all about getting information about the world! A pun on Hexcasting and expose.

## Build inputs from public sources

To prepare the locked dependencies from public sources, use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod/blob/neoforge-26.3/README.md#build-from-source) with this port and its producer checkouts. Pass its Maven directory to the documented wrapper command.
