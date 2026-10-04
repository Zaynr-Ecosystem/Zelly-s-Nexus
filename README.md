<div align="center">

# Zelly's Nexus

An all-in-one Minecraft plugin, formerly known as Zaynr Nexus. I am
building it as a solo project.

</div>

## Project Scope

Zelly's Nexus targets **Minecraft: Java Edition 26.x** and is intended to provide dialog menus for Java Edition servers. See [SCOPE.md](SCOPE.md) for the full, authoritative scope definition.

The project is currently in early development. Features, APIs, and compatibility targets may change. The project name itself is also not final and may change during development.

## Modules

Every module lives under one root command, `/zn`, with a short alias per module. `/zn help` lists the modules the sender can use. See [DOCS/COMMANDS.md](DOCS/COMMANDS.md) for every command, permission and root alias.

| Module | Command | What it covers |
|---|---|---|
| Auth | `/zn auth` | Register, login, sessions, TOTP, PIN, captcha, premium auto-login, antibot protection |
| Utilities | `/zn utils` | Spawn, homes, warps, teleport requests, kits, jails, mail, moderation |
| Chat | `/zn chat` | Local and shout chat, item and inventory showcases |
| Clans | `/zn clans` | Clans, ranks, alliances, wars, friendly fire, clan home |
| Inventory | `/zn inventory` | Inventory and ender chest view, clear, clone, give, death rollback |
| ItemEdit | `/zn itemedit` | Rename, lore, enchantments, attributes, stored server items |
| TAB | `/zn tab` | Player list header and footer, join bossbar |
| Integrations | `/zn integrations` | LuckPerms, Geyser, Floodgate and PlaceholderAPI detection |
| Debug | `/zn debug` | Self-tests for every area, saved as a dated report |

## Compatibility

| Platform | Status | Reference |
|---|---|---|
| [Paper](https://papermc.io/software/paper) | Alpha, loads and passes `/zn debug` on 26.3 | [PaperMC documentation](https://docs.papermc.io/paper/) |
| [Purpur](https://purpurmc.org/) | Expected to work as a Paper fork, not tested yet | [Purpur documentation](https://purpurmc.org/docs) |
| [Folia](https://papermc.io/software/folia) | Alpha, loads and passes `/zn debug` on 26.2 | [Folia documentation](https://github.com/PaperMC/Folia) |
| [Minecraft: Bedrock Edition](https://www.minecraft.net/about-minecraft) | Possible compatibility under consideration | [Geyser](https://geysermc.org/) and [Floodgate](https://geysermc.org/wiki/floodgate/) |
| Other server software | Under evaluation | Compatibility will be assessed individually |

Compatibility with Minecraft: Bedrock Edition depends on the integration layer provided by Geyser and Floodgate. No Bedrock compatibility is guaranteed until it has been implemented and tested.

## Download

Builds are published on [GitHub Releases](https://github.com/VictorGugug/Zelly-s-Nexus/releases). Development builds (alpha, beta, rc) are marked as pre-releases and are only published there.

## Contributing

Please read the [contribution guidelines](CONTRIBUTING.md) before opening an issue or pull request.

## Planned

An English/Spanish translation system with community translation support for
additional languages is planned beyond the current scope, without a fixed
timeline yet.

## Development Status

[+] Core Development:   [█░░░░░░░░░░░░░░░░░░░░░░░░░░░░] 3.1%

[+] Module Integration: [█░░░░░░░░░░░░░░░░░░░░░░░░░░░░] 2.8%

## Contact

I maintain this project. [Open an issue](https://github.com/VictorGugug/Zelly-s-Nexus/issues) for bugs or feature suggestions, per [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Zelly's Nexus is distributed under the [PolyForm Noncommercial License 1.0.0](LICENSE), with project-specific additional terms appended in the same file. PolyForm Noncommercial 1.0.0 is an official, published license, but it is not OSI-approved: the Open Source Initiative's Open Source Definition requires that a license not discriminate against fields of use, including commercial use, and this license restricts use to noncommercial purposes by design. No strictly noncommercial license qualifies for OSI approval, so this classification is expected and is not something this project intends to change.
