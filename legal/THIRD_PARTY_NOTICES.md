# Third-party notices: Zelly's Nexus

[README](../README.md) · [Contributing](../CONTRIBUTING.md) · [Scope](../SCOPE.md) · [History](../HISTORY.md) · [Privacy](PRIVACY.md) · [Security](../SECURITY.md) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [License](../LICENSE)

Each component stays under its own licence. Zelly's Nexus is licensed under the terms in [LICENSE](../LICENSE), which do not replace the licence of any component listed here. Versions are the ones declared in the Gradle build.

## Included in the jar

Copyright notices and licence texts: [THIRD_PARTY_LICENSES.txt](THIRD_PARTY_LICENSES.txt).

| Component | Version | Licence | Use |
|---|---|---|---|
| [bStats](https://github.com/Bastian/bStats-Metrics) (bstats-bukkit, bstats-base) | 3.2.1 | [MIT](https://github.com/Bastian/bStats-Metrics/blob/master/LICENSE), Copyright (c) 2021 Bastian Oppermann | Anonymous statistics |
| [bcrypt](https://github.com/patrickfav/bcrypt) | 0.10.2 | [Apache-2.0](https://github.com/patrickfav/bcrypt/blob/master/LICENSE), Copyright 2018 Patrick Favre-Bulle | Password hashing |
| [bytes](https://github.com/patrickfav/bytes-java) | 1.5.0 | [Apache-2.0](https://github.com/patrickfav/bytes-java/blob/master/LICENSE), Copyright 2017 Patrick Favre-Bulle | Library that bcrypt needs |
| [SnakeYAML](https://bitbucket.org/snakeyaml/snakeyaml) | 2.7 | [Apache-2.0](https://bitbucket.org/snakeyaml/snakeyaml/raw/master/LICENSE.txt) | Reading and writing YAML files |

## Provided by the server (not included)

| Component | Version | Licence | Use |
|---|---|---|---|
| [Paper API](https://github.com/PaperMC/Paper) | `26.3.build.+` | [GPL-3.0, with parts under MIT](https://github.com/PaperMC/Paper/blob/main/LICENSE.md) | Compiled against |
| [Gson](https://github.com/google/gson) | 2.11.0 | [Apache-2.0](https://github.com/google/gson/blob/main/LICENSE) | Compiled against |
| [Apache Log4j Core](https://logging.apache.org/log4j/) | 2.26.0 | [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0) | Compiled against |
| [Netty](https://netty.io/) | the server's | [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0) | Used by reflection |
| Minecraft server | the server's | [Minecraft EULA](https://www.minecraft.net/en-us/eula) | Used by reflection |

## Optional plugins (not included)

| Component | Version | Licence | Use |
|---|---|---|---|
| [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) | 2.11.6 | [GPL-3.0](https://github.com/PlaceholderAPI/PlaceholderAPI/blob/master/LICENSE) | Compiled against |
| [VaultAPI](https://github.com/MilkBowl/VaultAPI) | 1.7.1 | [LGPL-3.0](https://github.com/MilkBowl/VaultAPI/blob/master/license.txt) | Compiled against |
| [Floodgate API](https://github.com/GeyserMC/Floodgate) | 2.2.4-SNAPSHOT | [MIT](https://github.com/GeyserMC/Floodgate/blob/master/LICENSE) | Compiled against |
| [Cumulus](https://github.com/GeyserMC/Cumulus) | 1.1.2 | [MIT](https://github.com/GeyserMC/Cumulus/blob/master/LICENSE) | Compiled against (Bedrock forms) |
| [PacketEvents](https://github.com/retrooper/packetevents) | any installed | [GPL-3.0](https://github.com/retrooper/packetevents/blob/2.0/LICENSE) | Used by reflection |
| [DiscordSRV](https://github.com/DiscordSRV/DiscordSRV) | any installed | [GPL-3.0](https://github.com/DiscordSRV/DiscordSRV) (as the repository page states) | Used by reflection |
| [LuckPerms](https://github.com/LuckPerms/LuckPerms) | any installed | [MIT](https://github.com/LuckPerms/LuckPerms/blob/master/LICENSE.txt) | Used by reflection |
| [ViaVersion](https://github.com/ViaVersion/ViaVersion) | any installed | [GPL-3.0, API under MIT](https://github.com/ViaVersion/ViaVersion/blob/master/LICENSE) | Used by reflection |
| [Multiverse-Core](https://github.com/Multiverse/Multiverse-Core) | any installed | [BSD-3-Clause](https://github.com/Multiverse/Multiverse-Core/blob/main/LICENSE.md) | Detected at run time (not verified against a real jar) |
| [BlockProt Reloaded](https://github.com/Zaynr-Ecosystem/BlockProt-Reloaded) | any installed | [GPL-3.0](https://github.com/Zaynr-Ecosystem/BlockProt-Reloaded/blob/main/LICENSE) | Detected at run time |

`/zn import essentials` reads the data files of EssentialsX. No EssentialsX code is used.

## Build and test tools (not included in the jar)

| Component | Version | Licence | Use |
|---|---|---|---|
| [Gradle](https://github.com/gradle/gradle) and its wrapper | 9.7.1 | [Apache-2.0](https://github.com/gradle/gradle/blob/master/LICENSE) | Build; the wrapper is in this repository |
| [Shadow](https://github.com/GradleUp/shadow) | 9.6.1 | [Apache-2.0](https://github.com/GradleUp/shadow/blob/main/LICENSE) | Packaging the jar |
| [run-paper](https://github.com/jpenilla/run-task) | 3.1.0 | [Apache-2.0](https://github.com/jpenilla/run-task/blob/master/LICENSE) | Test server |
| [JUnit](https://github.com/junit-team/junit-framework) | 6.1.3 | [EPL-2.0](https://github.com/junit-team/junit-framework/blob/main/LICENSE.md) | Tests |

## Artwork

| File | What it holds |
|---|---|
| `images/banner.png` (README banner) | A flat banner drawn in code by Zar |
| `images/icon.png` | A pixel letter Z. How it was made is not recorded |

Minecraft textures, fonts and lettering belong to Mojang Studios; none is used in this artwork, and the licence of this project does not cover them.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
