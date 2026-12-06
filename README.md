<div align="center">

<!-- BANNER: 640px wide. Replace the src below with the project banner; keep the image in this place. -->
<img src="images/banner.png" alt="Zaynr Ecosystem banner" width="640" />

# Zelly's Nexus

![Version 0.1.0-alpha](https://img.shields.io/badge/version-0.1.0--alpha-blue?style=flat-square) ![Java 25](https://img.shields.io/badge/Java-25-orange?style=flat-square) ![Paper, Purpur and Folia 26.1.2 to 26.3](https://img.shields.io/badge/Paper%20%7C%20Purpur%20%7C%20Folia-26.1.2--26.3-informational?style=flat-square) ![License](https://img.shields.io/badge/license-GPL--3.0--or--later-blue?style=flat-square)

**Everyday server services in one modular plugin: login, homes, warps, clans, chat, bans, economy and more.**

</div>

## Features

- 20 modules, each with its own switch and settings: `auth`, `antibot`, `toolkit`, `ban`, `join`, `chat`, `inventory`, `clans`, `itemedit`, `tab`, `integrations`, `updater`, `debug`, `servercontrol`, `motd`, `jail`, `homes`, `warps`, `economy`, `trades`.
- One command, `/zn`, with registered shortcuts such as `/zn spawn`.
- Native Paper dialogs on Java and Floodgate forms on Bedrock.
- English and Spanish built in; a missing key falls back to English.
- Modules that change what everyone sees (`motd`, `tab`, `join`, `chat`) stay off until you turn them on.

## Install

Download the jar from [Releases](https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus/releases), or build from source with Java 25:

```bash
./gradlew :paper:shadowJar
```

```powershell
.\gradlew.bat :paper:shadowJar
```

Copy `paper/build/libs/ZellysNexus-0.1.0-alpha.jar` into the server's `plugins/` folder and restart.

## Quick start

1. Start the server once with the jar in `plugins/`.
2. Run `/zn recommended all` to apply the suggested setup, then restart.
3. Join and run `/zn menu`. `/zn help` lists what you can use.

Full walkthrough: [First-time configuration](https://zaynr-ecosystem.github.io/ftc/).

## Commands and permissions

Everything runs under `/zn <module> <action>`. Operators get the administration nodes (such as `zn.admin`) by default. Full list: [commands and permissions](https://zaynr-ecosystem.github.io/nexus/commands/).

## Configuration

Files live in `plugins/ZellysNexus/`: `config.yml` for global settings and `modules/<group>/<module>/config.yml` for each module, with the module's data in `data/<group>/<module>/`. Settings can also be edited in game with `/zn config`. Module switches need a restart; most other changes apply with `/zn reload`. Reference: [configuration](https://zaynr-ecosystem.github.io/nexus/configuration/).

## Integrations

| Plugin | What Nexus does with it |
|---|---|
| PlaceholderAPI | Provides `%znexus_...%` placeholders |
| Vault | Acts as the economy provider when the economy module is on |
| DiscordSRV | Relays bans, kicks, joins and clan events |
| ViaVersion | Clients older than 1.21.6 get commands instead of dialogs |
| EssentialsX | `/zn import essentials` brings over homes and warps |
| Geyser and Floodgate | Bedrock players get forms |
| Zelly's Guard, BlockProt Reloaded | Shared menus and recommended setup |

LuckPerms is detected for permissions. Multiverse-Core world aliases are implemented but not verified against a real Multiverse-Core jar. Other plugins can use the `NexusApi` service.

Nexus sends anonymous statistics to bStats; turn them off in `plugins/bStats/config.yml`.

## Compatibility

| Server | Minecraft | Java | Status |
|---|---|---|---|
| Paper | 26.1.2 to 26.3 | 25 | Supported |
| Purpur | 26.1.2 to 26.3 | 25 | Supported |
| Folia | 26.1.2 to 26.3 | 25 | Supported (`folia-supported: true`) |
| Spigot, CraftBukkit | any | n/a | Not supported |
| Older than 26.1.2 | n/a | n/a | Not supported |

## Wiki

[English](https://zaynr-ecosystem.github.io/nexus/) · [Español](https://zaynr-ecosystem.github.io/es/nexus/)

## Support

Run `/zn debug all` and check the [wiki](https://zaynr-ecosystem.github.io/nexus/) first. Report bugs and ideas in this repository's [issue tracker](https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus/issues) with the server version, plugin version and the report, without passwords or player data. You can support development through [GitHub Sponsors](https://github.com/sponsors/Zaynr-Ecosystem). Donations give nothing in return.

Publisher: Zar. Contact: vgomez89@outlook.com.

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [SCOPE.md](SCOPE.md) before opening a pull request. `./gradlew build` must pass.

## Security

Report vulnerabilities privately as described in [SECURITY.md](SECURITY.md). What is stored and sent: [PRIVACY.md](legal/PRIVACY.md).

## License

Zelly's Nexus is free software under the GNU GPL v3 (GPL-3.0-or-later); see [LICENSE](LICENSE). The names, logos and the project's requests on forks and money are in the [project policy](https://zaynr-ecosystem.github.io/policy/).

Third-party components keep their own licences: [third-party notices](legal/THIRD_PARTY_NOTICES.md) and [licence texts](legal/THIRD_PARTY_LICENSES.txt).

## Credits

Made by Zar, the author.

- Libraries in the jar: [bStats](https://github.com/Bastian/bStats-Metrics) by Bastian Oppermann, [bcrypt](https://github.com/patrickfav/bcrypt) and [bytes](https://github.com/patrickfav/bytes-java) by Patrick Favre-Bulle, [SnakeYAML](https://bitbucket.org/snakeyaml/snakeyaml).
- Built on the [Paper API](https://github.com/PaperMC/Paper). Optional integrations and their licences are in the [third-party notices](legal/THIRD_PARTY_NOTICES.md).
- Banners and icons: flat artwork drawn in code by Zar, with no Minecraft textures or lettering.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
