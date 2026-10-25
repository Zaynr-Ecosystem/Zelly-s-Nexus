<div align="center">

# Zelly's Nexus

**High-Performance Modular Core Infrastructure for Paper and Folia**

---

[![Build Status](https://img.shields.io/badge/Build-Passing-brightgreen.svg?style=flat-square)](#)
[![Java](https://img.shields.io/badge/Java-25-orange?style=flat-square)](https://openjdk.org/projects/jdk/25/)
[![Paper](https://img.shields.io/badge/Paper-26.x-white?style=flat-square)](https://papermc.io/)
[![Folia](https://img.shields.io/badge/Folia-Supported-blue?style=flat-square)](https://github.com/PaperMC/Folia)
[![License: PolyForm Noncommercial 1.0.0](https://img.shields.io/badge/License-PolyForm%20Noncommercial-blue.svg?style=flat-square)](LICENSE)

Java 25 bytecode, Paper and Folia 26.x (26.1 - 26.3), Folia multi-threaded task routing, Authentication, AntiBot Defense, Player Toolkit, Clans, Inventory Viewer, Item Editor, Tab Formatting, Native Paper Dialogs, and Ecosystem Integration.

</div>

---

## Overview

**Zelly's Nexus** is an all-in-one core plugin designed specifically for modern Minecraft 26.x Paper and Folia environments. It consolidates authentication, teleportation, moderation, clans, chat channels, item customization, inventory management, and tab styling into a single, cohesive architecture.

All player-facing interfaces support native Paper Dialogs and Bedrock Forms, while messages are rendered using Adventure MiniMessage.

---

## Architecture

Zelly's Nexus is built on key technical principles:

1. **Native Folia Concurrency:** Built with asynchronous execution routers to ensure region-safe operation across independent worlds.
2. **Unified Namespace:** Every feature is accessible through the primary `/zn` command prefix, supported by configurable root aliases.
3. **Modular Subsystems:** Individual modules can be toggled on or off without side effects on remaining systems.
4. **Platform Integrations:** Hooks for LuckPerms, PlaceholderAPI, Geyser, and Floodgate.

---

## Ecosystem Synergy & Infrastructure

Zelly's Nexus forms the core backbone of Zar's integrated Minecraft infrastructure:

- **Zelly's Nexus** (`/zn`): Central player services, identity management, authentication, teleportation toolkit, clan wars, and administrative tooling.
- **Zelly's Guard** (`/zg`): Territorial defense, land claims, protection stones, anti-grief, PvP toggling, death graves, and block logging.
- **BlockProt Reloaded**: Advanced container, workstation, and vehicle locking with native Paper Dialogs.

### How Nexus and Guard Communicate

When both Zelly's Nexus and Zelly's Guard run together on the same server:
- Guard detects Nexus via the shared API (`dev.zellys.nexus.api.NexusApi`).
- Guard synchronizes player language settings with Nexus.
- Guard registers a direct shortcut to the Guard Protection Hub inside the `/zn` user dashboard.
- Admins can manage security, player claims, and core features through unified dialogs.

---

## Modules & Commands

Everything is coordinated under the primary `/zn` command (with `/nexus` registered as an alias).

| Module | Command | Permission | Description |
|---|---|---|---|
| **Hub** | `/zn` | none | Opens the main interactive dashboard |
| **Auth** | `/zn auth` | `zn.auth.player` | Registration, login, sessions, PIN, TOTP, and captcha |
| **AntiBot** | `/zn antibot` | `zn.antibot.admin` | Connection heuristics, ping verification, and burst filters |
| **Toolkit** | `/zn toolkit` | `zn.<domain>.<action>` | Spawns, homes, warps, TPA requests, kits, and jails |
| **Ban** | `/zn toolkit ban` | `zn.moderation.ban` | Bans, temporary and IP bans, kicks, suspensions and the ban screens |
| **Join** | - | - | First-join, join and quit messages across chat, title, actionbar and sound |
| **Chat** | `/zn chat` | none | Local and shout channels, item and inventory showcases |
| **Clans** | `/zn clans` | `zn.clans.player` | Clan creation, rosters, alliances, wars, and clan homes |
| **Inventory** | `/zn inventory` | `zn.inventory.see` | Live player and Ender chest viewer, clear, clone, and restore |
| **ItemEdit** | `/zn itemedit` | `zn.itemedit.admin` | In-game item builder, lore editor, enchantments, and custom flags |
| **Tab** | `/zn tab` | none | Tab list header and footer formatting with dynamic placeholders |
| **Integrations** | `/zn integrations` | `zn.admin.integrations` | Inspects status of LuckPerms, Geyser, Floodgate, and PAPI |
| **Debug** | `/zn debug` | `zn.debug` | Executes automated module self-diagnostics |
| **Reload** | `/zn reload` | `zn.admin` | Hot-reloads configuration files and translation dictionaries |

---

## User Interfaces

Zelly's Nexus offers full interface parity across three display drivers:

1. **Native Paper Dialogs (`dialogs: true`):** Modal windows that do not obstruct player hotbars or require container inventories.
2. **Bedrock Forms (Cumulus API via Floodgate):** Native touch-optimized modals for Bedrock Edition clients.
3. **Classic Inventory GUIs:** Traditional inventory-based menus for standard setups.

---

## Localization

Translations are completely decoupled from compiled bytecode:

- **Adventure MiniMessage:** Supports gradients, RGB hex colors (`<#a3c6eb>`), font styling, and clickable events.
- **Bundled Languages:** Bundled with English and Spanish translation files.
- **Fallbacks:** Any key missing in a language file safely falls back to English without server exceptions.

---

## Installation & Building

### Requirements
- **Java 25+**
- **Paper, Purpur, or Folia 26.x (26.1 - 26.3)**

### Compile from Source

```bash
git clone https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus.git
cd Zelly-s-Nexus
./gradlew :paper:shadowJar
```

```powershell
# Windows
.\gradlew.bat :paper:shadowJar
```

The compiled JAR is generated in:
`paper/build/libs/ZellysNexus-0.1.0-alpha.jar`

---

## File Layout

```
plugins/ZellysNexus/
├── config.yml                  # Main configuration and module enable switches
├── lang/
│   ├── lang.yml                # Enabled languages and sync settings
│   ├── translations_en.yml     # Bundled English language file
│   └── translations_es.yml     # Bundled Spanish language file
└── storage/
    └── nexus.sqlite            # Authentication hashes, homes, warps, and clan data
```

---

## License

Zelly's Nexus is distributed under the **PolyForm Noncommercial License 1.0.0**, with project-specific additional terms detailed in the [LICENSE](LICENSE) file. You may view, study, and modify this project for noncommercial purposes.
