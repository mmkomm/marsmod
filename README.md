# Mars Mod

A Minecraft mod developed for **The Martian Mindset**, Cluster of Excellence at the University of Bremen. It adds a Mars dimension with its own terrain, resources, machines and survival mechanics, to communicate the Cluster's research to a young audience.

- **Minecraft:** Java Edition 26.2
- **Mod loader:** NeoForge

## Repository structure

| Folder | Content | Who works here |
|---|---|---|
| `src/` | Source code and the integrated game assets | Programming |
| `art/` | Textures, models and sounds as delivered by the art team | Art |
| `art/templates/` | Templates for the art team | — |
| `docs/` | Project documentation | Both |
| `deliveries/` | Builds of the mod to try, each with a test guide | Programming |

The art team only works in `art/`. Files there are reviewed and then integrated into `src/main/resources/`, so the art team never has to change anything in `src/`.

## Building

Requirements: a JDK to run Gradle (17 or newer). The mod itself targets **Java 25**; Gradle downloads it automatically if it is not installed.

| Command | What it does |
|---|---|
| `gradlew build` | Builds the mod; the jar is in `build/libs/` |
| `gradlew runClient` | Starts Minecraft with the mod |
| `gradlew runServer` | Starts a dedicated server with the mod |
| `gradlew runData` | Generates data files into `src/generated/resources/` |

On Linux and macOS, use `./gradlew`. The versions of Minecraft, NeoForge and the mod are set in `gradle.properties`.

## Configuration

Settings that can be changed without a new build are in `config/marsmod-common.toml` (created on the first start):

| Setting | Default | What it does |
|---|---|---|
| `mars.gravity` | 0.38 | Gravity on Mars as a fraction of the Earth's. Falls are slower, and fall damage is reduced in the same proportion |
| `mars.jump_height` | 3.0 | How many blocks high living beings can jump on Mars; the jump force is worked out from this and the gravity |

## World generation

The Mars terrain, biomes and caves are data files in `src/main/resources/data/marsmod/`, written by `tools/worldgen/generate_mars_worldgen.py` from the vanilla data of Minecraft 26.2. The usage is described at the top of the script. To change the terrain, change the constants in the script and run it again, rather than editing the files by hand.

## Blocks and items

The block states, models, textures, names, loot tables, recipes and tags of the blocks and items are written into `src/main/resources/` by `tools/assets/generate_block_assets.py`, from the files in `art/` and the vanilla data of Minecraft 26.2. After changing a texture in `art/` or a recipe in the script, run it again; the usage is described at the top of the script.

## License

The code is released under the MIT License (see `LICENSE`). The build files are based on the NeoForge MDK (see `TEMPLATE_LICENSE.txt`).
