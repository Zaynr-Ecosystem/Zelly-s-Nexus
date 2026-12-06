# Privacy: Zelly's Nexus

[README](../README.md) · [Contributing](../CONTRIBUTING.md) · [Scope](../SCOPE.md) · [History](../HISTORY.md) · [Privacy](PRIVACY.md) · [Security](../SECURITY.md) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [License](../LICENSE)

Zelly's Nexus runs on a Minecraft server that someone else may operate. The **server operator** decides what is collected and for how long, and is the person to contact about your data. The author of Zelly's Nexus receives no player data from your server. The only outside services contacted are listed below.

## What is stored on the server

Everything is stored under `plugins/ZellysNexus/`. Which items exist depends on the modules the operator turned on.

| Data | Protection |
|---|---|
| Player UUID and name | plain |
| Password, PIN and recovery code (auth module) | hashed with bcrypt |
| Two-factor secret | encrypted; the key is stored in the same data folder |
| Last IP address and a short login history with IP addresses (auth module) | plain, removed after the retention period |
| Staff access to account data | written to an access log |
| IP bans and join protection data | plain |
| Homes, balances, trades, mail, nicknames, clans, jail, last seen, join statistics | plain |

Commands that carry a password or code are masked in the server console log. Minecraft encrypts the connection only on online-mode servers: on an offline-mode server, passwords travel unencrypted unless the operator adds encryption.

## Outside services

Nexus makes exactly three outgoing network calls. Each has a switch in `config.yml` (Admin hub > Player Data > Network), is printed in the console at every start, and is listed in game with `/zn data network`. A test fails the build if the code opens any other connection. Discord relay (`integrations.discordsrv.enabled`) hands text to the separate DiscordSRV plugin and opens no connection of its own.

| Call | Host | What is sent | When | Switch (default) |
|---|---|---|---|---|
| Update check | `api.github.com` | One anonymous request for the public tag list of the plugin repository. No player data. | At start (`updater.check-on-boot`) and on `/zn updater check` | `network.update-checks` (on) |
| Premium name lookup | `api.mojang.com` | The name of a player who is joining, for auth name protection. Off: no name is sent and name protection cannot tell premium names apart. | When a player joins, if the auth module is on | `network.mojang-lookup` (on) |
| Usage statistics (bStats, plugin `31729`) | `bstats.org` | Anonymous server statistics (server software and version, Java, operating system, player count) and these charts: language, interface mode, Bedrock support, build channel, economy on or off, enabled modules, detected integrations. No player data. | Every 30 minutes, after start | `network.metrics-enabled` (on, applies after a restart); the whole server can also turn it off in `plugins/bStats/config.yml` |

## Retention and deletion

- IP addresses (account, login history, IP ban history, plugin log files) are removed after `privacy.ip-retention-days` days (default 90; `0` keeps them forever). The address of an IP ban in force stays until the ban ends. Data backups and the server's own logs are not purged.
- Daily plugin logs are deleted after `logs.retention-days` days (default 14).
- A player can delete their account with `/zn auth unregister <password>`.
- An administrator can delete everything Nexus stores about one player, online or offline, with `/zn data delete <player> <code>` (admin access code, audited). The access log keeps the date, the staff member and the UUID. The record of a ban in force is kept (`privacy.keep-active-bans`). In data backups only the files and entries stored under the player's UUID are removed. The AntiBot address blocklist, the server's own files and other plugins' data are not touched.
- `/zn auth admin purge [days]` removes inactive accounts.

## Age and contact data

The minimum age is 13, or the higher age (up to 16) that applies where the operator or the player lives. The plugin never asks for or stores email addresses or phone numbers. E-mail and phone values saved by older versions are removed on the first start, after a backup in `backups/`.

To access or delete your data, ask the server operator.

## Questions

Write to the publisher, Zar, at vgomez89@outlook.com, without personal data in the message. Never post personal data in a public issue.

---

*Last updated: 2026-11-29.*
