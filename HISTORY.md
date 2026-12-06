# History: Zelly's Nexus

[README](README.md) · [Contributing](CONTRIBUTING.md) · [Scope](SCOPE.md) · [History](HISTORY.md) · [Privacy](legal/PRIVACY.md) · [Security](SECURITY.md) · [Third-party notices](legal/THIRD_PARTY_NOTICES.md) · [License](LICENSE)

Modular Paper/Purpur/Folia core server plugin (Java 25, Minecraft 26.1 to 26.3).

This file summarizes the public milestone history of this repository.

## 2026-10-16 to 2026-11-01: Modular Runtime and Paper Dialogs Baseline

- Established modular per-folder configuration under `modules/<module>/config.yml` across 20 modules.
- Shipped native Paper Dialog API menus, Floodgate/Cumulus Bedrock form bridge, and LuckPerms integration.
- Consolidated authentication, homes, warps, clans, chat, tab, inventory, itemedit, ban, jail, join, motd, antibot, toolkit, thor, servercontrol, whitelist, updater, integrations, and debug modules.

## 2026-11-13 to 2026-11-15: Folia Threading, Dialog Hardening, and Config Wiring

- Routed async, entity, and region operations through `ThreadRouter` and `teleportAsync` for Paper, Purpur, and Folia compatibility.
- Removed legacy chest-inventory menus so all interfaces route through Paper Dialogs, Floodgate/Cumulus forms, optional `ui/v1` client bridge, and `/zn` commands.
- Added authentication auto-register notices, recovery code flows, account hub dialogs, pre-login isolation across chat/tab/commands, and offloaded BCrypt hashing off the main thread.
- Wired module configuration keys across auth, chat, clans, itemedit, tab, inventory, antibot, and toolkit, and added `/zn recommended` cascading across sibling plugins.

## 2026-11-17 to 2026-11-18: Zero-Alias Commands, Security Hardening, and Stabilization

- Removed all root and subcommand command aliases so every command routes strictly under `/zn <module> <action>`.
- Added MiniMessage placeholder escaping in chat and messages, optional Floodgate classpath declaration, Cumulus auth input fix, `ClickCallback.UNLIMITED_USES` with `DialogActionGuard` double-click protection, and automatic legacy config cleanup on boot.
- Added server-negotiated client UI profile and feature switches (`consumer` default) with live `profile_update` broadcasts on `/zn reload`.
- Added `require-password-for-staff` (default `true`), extended auth lockout coverage to `changePassword`, `unregister`, `verifyPin`, reload bounds, and expired-entry pruning, routed `AuthDialog` and `AuthMenu` credential updates directly through `AuthModule.runAsyncAuth`, and moved the client mod auth submit BCrypt work off the entity thread.
