<!--
Copyright (c) 2026 Zar

This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.

Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
plus this project's additional terms. Both are included in full in the
LICENSE file at the root of this repository.
-->

# Command Guide

This guide lists every command of Zelly's Nexus, its syntax, the permission node it needs and where it can be run. Angle brackets mark a required argument and square brackets mark an optional one.

## Overview

### The unified route

Every feature is reachable through one root command, `/zn <module> <action>`. Each module also has a short alias. `/zn` or `/zn user` opens the player hub, `/zn config` opens the configuration editor dialog, and `/zn recommended` applies the recommended setup. Java players see native Paper dialogs by default (`use_dialogs: true`), and Bedrock players get Floodgate forms when Floodgate is installed. `/zn help` lists the modules the sender can use.

| Module | Route | Aliases |
|---|---|---|
| Auth | `/zn auth` | `a` |
| Antibot | `/zn antibot` | `ab` |
| Ban | `/zn ban` | `b` |
| Toolkit (teleportation, player, server, moderation, kits) | `/zn toolkit` | `tools` |
| Chat | `/zn chat` | `c` |
| Inventory | `/zn inventory` | `inv` |
| Clans | `/zn clans` | `clan` |
| ItemEdit | `/zn itemedit` | `ie` |
| Join | `/zn join` | `j` |
| Tab | `/zn tab` | `t` |
| Integrations | `/zn integrations` | `int` |
| Updater | `/zn updater` | `up` |
| Debug | `/zn debug` | `dbg` |
| Server Control | `/zn servercontrol` | `sc` |
| Whitelist | `/zn whitelist` | `wl` |
| MOTD | `/zn motd` | `motd` |
| Jail | `/zn jail` | `jail` |
| Thor | `/zn thor` | `thor` |
| Homes | `/zn homes` | `home` |
| Warps | `/zn warps` | `warp` |

A module appears only when `enabled: true` in its own `modules/<module>/config.yml`. Every module starts disabled; a disabled module still registers its commands and answers with a message that names it and shows both ways out.

### Root aliases

Most actions can also be run as a direct root command, for example `/spawn` instead of `/zn toolkit spawn`. These aliases are optional and are controlled in `config.yml`:

- `commands.register-root-aliases` turns every optional root alias on or off. The default is `true`.
- `commands.disabled-root-aliases` lists root command names that are never registered. The default list is `kill`, `kick`, `time`, `weather`, `msg` and `gamemode`. These names collide with vanilla commands, so the vanilla versions keep working. Remove a name from the list to let Zelly's Nexus replace the vanilla command. The `/zn` route is unaffected and always works.

`/zn` is always registered. `/auth`, `/zantibot`, `/clan`, `/inventory` and `/itemedit` are registered whenever their module is enabled, whatever these two settings say.

Root aliases follow the same permission, console and login rules as the `/zn` route.

### Permissions

Every command section lists the node and its default. "Everyone" means the node is granted to all players by default and "Operators" means it is granted to operators only.

Teleportation, Player, Server, Moderation and Kits actions use the node `zn.<domain>.<action>`, where the domain is `teleport`, `player`, `server`, `moderation` or `kit`. The following nodes are also accepted for these actions:

- `zn.admin` and `zn.toolkit.admin` grant every action of these five domains.
- `zn.toolkit.<action>` grants a single action, for example `zn.toolkit.heal`.
- `zn.toolkit.mod` is accepted for `socialspy` and for the moderation actions `ban`, `banip`, `tempban`, `tempbanip`, `unban`, `unbanip`, `suspend`, `unsuspend`, `kick`, `kickall`, `kill`, `mute`, `unmute`, `jail`, `unjail`, `togglejail`, `jails`, `jailedplayers`, `burn`, `extinguish`, `lightning`, `nuke`, `removeentities` and `whois`.
- `zn.moderation.mute` is also accepted for `unmute`, and `zn.moderation.jail` for `unjail`, `togglejail`, `jails` and `jailedplayers`.
- `zn.teleport.home` is also accepted for `sethome`, `delhome`, `homes` and `renamehome`; `zn.teleport.warp` for `warps` and `warpinfo`; `zn.teleport.tpa` for `tpahere`, `tpaccept`, `tpdeny`, `tpacancel` and `tptoggle`; and `zn.teleport.rtp` or `zn.toolkit.rtp` for `tpr`.

Other legacy nodes: `zellysnexus.itemedit` grants `zn.itemedit.admin`, and `zn.antibot` grants `zn.antibot.admin`.

`zn.admin` is also checked by `/zn reload` and by the administrative Clans actions. The plugin does not declare it, so it is held by operators and by anyone it is granted to explicitly.

With `admin_tiers.enabled: false` (default) `zn.admin` grants every admin capability. With `true`, the chain is `zn.admin.t1`, `zn.admin.t2`, `zn.admin.t3` and `zn.admin.owner`, each satisfying the lower ones; `zn.admin.custom` is opt-in. Every click re-checks its node at click time in every renderer.

### Core commands

| Command | Syntax | Permission | Console |
|---|---|---|---|
| `/zn user` | none | none | No |
| `/zn config` | `[module]` | `zn.admin` | No |
| `/zn menu` | `[inventory\|dialog\|auto]` | none | No |
| `/zn recommended` | `<all\|config\|modules\|<module>> [force]` / `undo <target>` | `zn.admin.owner` | Yes |
| `/zn help` | none | none | Yes |
| `/zn reload` | none | `zn.admin` | Yes |

### Console

The Console column states whether the console can run the command. "Yes (target required)" means the console must name a target player. Commands marked "No" must be run by a player.

### Login gate

When the Auth module is enabled, a player who has not logged in is gated. Movement, block breaking and placing, interaction, chat, item drops and pickups, damage and inventory clicks are blocked. The only commands that work are `/zn`, `/zn menu`, `/zn help`, `/zn auth` (and `/zn a`) and the Auth root aliases that are registered; `/zn` and `/zn menu` open the login form instead of the menu, or show the login message when dialogs are off. Every other command is cancelled and the player is asked to log in. Inside `/zn auth`, only `login`, `register`, `captcha`, `form` and `menu` work before login. `/zn antibot` is not open before login.

If the Auth module is enabled but fails to load, no player can join: every join is refused with a translated message until the module loads again after a restart.

The arguments of `/login`, `/l`, `/register`, `/reg`, `/changepassword`, `/changepw`, `/email`, `/pin` and `/totp`, and of the `login`, `register`, `changepassword`, `unregister`, `email`, `pin`, `totp` and `otp` actions of `/auth` and `/zn auth`, are replaced with `***` in the server log.

## Auth

Route: `/zn auth` (alias `a`). All Auth commands are player-only. The module permission is `zn.auth.player`, which everyone holds by default. Administrative actions also need `zn.auth.admin`, which operators hold by default. Before login only `login`, `register`, `captcha`, `form` and `menu` work. The root aliases `/auth`, `/login`, `/l`, `/register`, `/reg`, `/changepassword`, `/changepw`, `/logout`, `/pin`, `/totp` and `/email` run the matching action; only `/auth` is always registered.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/auth` | `[action]` | Opens the Auth menu, or runs an action below. | `zn.auth.player` | Everyone | No | `/zn auth` |
| `/register`, `/reg` | `<password>` | Registers an account. | `zn.auth.player` | Everyone | No | `/zn auth register` |
| `/login`, `/l` | `<password> [totp] [pin]` | Logs in. A TOTP code and a PIN are required when the account has them. | `zn.auth.player` | Everyone | No | `/zn auth login` |
| `/logout` | none | Logs out of the current session. | `zn.auth.player` | Everyone | No | `/zn auth logout` |
| none | `<password>` | Unregisters the account. | `zn.auth.player` | Everyone | No | `/zn auth unregister` |
| `/changepassword`, `/changepw` | `<old> <new>` | Changes the password. | `zn.auth.player` | Everyone | No | `/zn auth changepassword` |
| `/email` | `add <email>`, `change <email>`, `recover`, `recover <code> <newPassword>` | Manages the recovery email; `recover` issues a code, then resets the password with it. | `zn.auth.player` | Everyone | No | `/zn auth email` |
| `/totp` | `setup`, `confirm <code>`, `disable` | Manages two-factor codes. | `zn.auth.player` | Everyone | No | `/zn auth totp` |
| none | `generate`, `verify <code>` | Generates and verifies a one-time code. | `zn.auth.player` | Everyone | No | `/zn auth otp` |
| `/pin` | `set <pin>`, `verify <pin>`, `reset` | Manages the secondary PIN. | `zn.auth.player` | Everyone | No | `/zn auth pin` |
| none | `<on\|off>` | Turns remembering the session on or off. | `zn.auth.player` | Everyone | No | `/zn auth remember` |
| none | `[answer]` | Issues a captcha challenge, or answers it. | `zn.auth.player` | Everyone | No | `/zn auth captcha` |
| none | `[code]` | Issues a verification code, or confirms it. | `zn.auth.player` | Everyone | No | `/zn auth verification` |
| none | none | Opens the login and register form when dialogs are enabled. | `zn.auth.player` | Everyone | No | `/zn auth form` |
| none | none | Opens the Auth menu. | `zn.auth.player` | Everyone | No | `/zn auth menu` |
| none | `<player>` | Deletes the account of an online player. | `zn.auth.admin` | Operators | No | `/zn auth delacc` |
| none | `[player]` | Enables premium mode for the sender after a verified premium session, or for an online player as an administrator. | `zn.auth.player` / `zn.auth.admin` | Everyone / Operators | No | `/zn auth premium` |
| none | `<player>` | Marks an online player as cracked. | `zn.auth.admin` | Operators | No | `/zn auth cracked` |
| none | `<player>` | Marks an online player as freemium. | `zn.auth.admin` | Operators | No | `/zn auth freemium` |
| none | `<player>` | Shows the authentication log of an online player. | `zn.auth.admin` | Operators | No | `/zn auth getlogs` |
| none | `reload`, `purge [days]`, `forcelogin <player>` | Reloads auth data, purges inactive accounts (30 days by default) or logs an online player in. | `zn.auth.admin` | Operators | No | `/zn auth admin` |
| none | `[action]` | Runs an Antibot action; requires the Antibot permission. | `zn.antibot.admin` | Operators | No | `/zn auth antibot` or `/zn auth ab` |

Premium mode is trusted only from an online-mode server, an online-mode proxy whose forwarded UUID is trusted, or a direct verifier that is enabled. A UUID shape alone is never proof. Administrators can set another online player's mode, and every change is written to that account's log with the actor and the old and new mode.

Floodgate players auto-login through their Bedrock identity when `auto-login-bedrock` is enabled. Linked Bedrock accounts follow `bedrock.linked-accounts`; when it is false they use the password flow. Premium names that are not verified follow `premium.name-protection`, which is `password` by default and can be `kick`.

## Antibot

Route: `/zn antibot` (alias `ab`). Root aliases: `/zantibot` is always registered and `/antibot` is optional. Permission: `zn.antibot.admin`, held by operators by default; `zn.antibot` grants it. The commands work from the console and are not available before login.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/zantibot`, `/antibot` | `[action]` | Opens the Antibot menu for players, or prints the usage. | `zn.antibot.admin` | Operators | Yes | `/zn antibot` |
| none | none | Opens the Antibot menu. | `zn.antibot.admin` | Operators | Yes | `/zn antibot menu` |
| none | none | Shows the connection rate, blocked count and panic state. | `zn.antibot.admin` | Operators | Yes | `/zn antibot status` |
| none | `<on\|off>` | Turns panic mode on or off; panic mode blocks every new connection. | `zn.antibot.admin` | Operators | Yes | `/zn antibot panic` |
| none | none | Lists the blocked addresses. | `zn.antibot.admin` | Operators | Yes | `/zn antibot list` |
| none | `<address>` | Adds an address to the block list. | `zn.antibot.admin` | Operators | Yes | `/zn antibot add` or `/zn antibot block` |
| none | `<address>` | Removes an address from the block list. | `zn.antibot.admin` | Operators | Yes | `/zn antibot remove` or `/zn antibot unblock` |

## Teleportation

Route: `/zn toolkit <action>`. Every command is also available as an optional root alias with the same name, and `/rtp` is an additional alias of `/tpr`. The nodes `zn.teleport.sethome`, `zn.teleport.delhome`, `zn.teleport.homes`, `zn.teleport.renamehome`, `zn.teleport.warps`, `zn.teleport.warpinfo`, `zn.teleport.tpahere`, `zn.teleport.tpaccept`, `zn.teleport.tpdeny`, `zn.teleport.tpacancel` and `zn.teleport.tptoggle` are declared for operators, but those actions are open to everyone through `zn.teleport.home`, `zn.teleport.warp` and `zn.teleport.tpa`, as described in the Permissions overview.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/spawn` | none | Teleports to the server spawn. | `zn.teleport.spawn` | Everyone | No | `/zn toolkit spawn` |
| `/setspawn` | none | Sets the server spawn to the current position. | `zn.teleport.setspawn` | Operators | No | `/zn toolkit setspawn` |
| `/home` | `[name]` | Teleports to a home; the name defaults to `home`. | `zn.teleport.home` | Everyone | No | `/zn toolkit home` |
| `/sethome` | `[name]` | Saves the current position as a home; the name defaults to `home`. | `zn.teleport.sethome` | Everyone | No | `/zn toolkit sethome` |
| `/delhome` | `<name>` | Deletes a home. | `zn.teleport.delhome` | Everyone | No | `/zn toolkit delhome` |
| `/homes` | none | Lists the saved homes. | `zn.teleport.homes` | Everyone | No | `/zn toolkit homes` |
| `/renamehome` | `<home> <newName>` | Renames a home. | `zn.teleport.renamehome` | Everyone | No | `/zn toolkit renamehome` |
| `/warp` | `[name]` | Teleports to a warp, or lists the warps when no name is given. | `zn.teleport.warp` | Everyone | No | `/zn toolkit warp` |
| `/setwarp` | `<name>` | Creates a warp at the current position. | `zn.teleport.setwarp` | Operators | No | `/zn toolkit setwarp` |
| `/delwarp` | `<name>` | Deletes a warp. | `zn.teleport.delwarp` | Operators | No | `/zn toolkit delwarp` |
| `/warps` | none | Lists the warps. | `zn.teleport.warps` | Everyone | Yes | `/zn toolkit warps` |
| `/warpinfo` | `<name>` | Shows the coordinates and world of a warp. | `zn.teleport.warpinfo` | Everyone | Yes | `/zn toolkit warpinfo` |
| `/tpa` | `<player>` | Sends a teleport request to a player. | `zn.teleport.tpa` | Everyone | No | `/zn toolkit tpa` |
| `/tpahere` | `<player>` | Asks a player to teleport to you. | `zn.teleport.tpahere` | Everyone | No | `/zn toolkit tpahere` |
| `/tpaccept` | none | Accepts the pending teleport request. | `zn.teleport.tpaccept` | Everyone | No | `/zn toolkit tpaccept` |
| `/tpdeny` | none | Denies the pending teleport request. | `zn.teleport.tpdeny` | Everyone | No | `/zn toolkit tpdeny` |
| `/tpacancel` | none | Cancels the requests you sent. | `zn.teleport.tpacancel` | Everyone | No | `/zn toolkit tpacancel` |
| `/tpaall` | none | Sends a teleport request to every online player that accepts requests. | `zn.teleport.tpaall` | Operators | No | `/zn toolkit tpaall` |
| `/tptoggle` | none | Toggles whether you receive teleport requests. | `zn.teleport.tptoggle` | Everyone | No | `/zn toolkit tptoggle` |
| `/tpr`, `/rtp` | none | Teleports to a random location within the configured range. | `zn.teleport.tpr` | Operators | No | `/zn toolkit tpr` |
| `/settpr` | `<min> <max>` | Sets the random teleport range until the next restart. The range is not saved; `rtp-min` and `rtp-max` in modules/toolkit.yml apply again on the next start. | `zn.teleport.settpr` | Operators | Yes | `/zn toolkit settpr` |
| `/back` | none | Returns to the last saved location. | `zn.teleport.back` | Operators | No | `/zn toolkit back` |
| `/top` | none | Teleports to the highest block at the current position. | `zn.teleport.top` | Operators | No | `/zn toolkit top` |
| `/bottom` | none | Teleports to the bottom of the world at the current position. | `zn.teleport.bottom` | Operators | No | `/zn toolkit bottom` |
| `/jump` | none | Teleports to the block you are looking at, up to 32 blocks away. | `zn.teleport.jump` | Operators | No | `/zn toolkit jump` |
| `/tpo` | `<player>` | Teleports to a player without a request. | `zn.teleport.tpo` | Operators | No | `/zn toolkit tpo` |
| `/tphere` | `<player>` | Teleports a player to you. | `zn.teleport.tphere` | Operators | No | `/zn toolkit tphere` |
| `/tpall` | none | Teleports every online player to you. | `zn.teleport.tpall` | Operators | No | `/zn toolkit tpall` |
| `/tppos` | `<x> <y> <z>` | Teleports to coordinates in the current world. | `zn.teleport.tppos` | Operators | No | `/zn toolkit tppos` |

## Player

Route: `/zn toolkit <action>`. Every command is also available as an optional root alias with the same name. Additional aliases: `/wb` for `/workbench`, `/ec` for `/enderchest` and `/r` for `/reply`. `/msg` and `/gamemode` are in the default disabled list.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/heal` | `[player]` | Restores health to full. | `zn.player.heal` | Operators | Yes (target required) | `/zn toolkit heal` |
| `/feed` | `[player]` | Restores the food level to full. | `zn.player.feed` | Operators | Yes (target required) | `/zn toolkit feed` |
| `/fly` | `[player]` | Toggles flight. | `zn.player.fly` | Operators | Yes (target required) | `/zn toolkit fly` |
| `/god` | `[player]` | Toggles god mode. | `zn.player.god` | Operators | Yes (target required) | `/zn toolkit god` |
| `/speed` | `<1-10> [player]` | Sets walk and fly speed. | `zn.player.speed` | Operators | Yes (target required) | `/zn toolkit speed` |
| `/workbench`, `/wb` | none | Opens a crafting table. | `zn.player.workbench` | Operators | No | `/zn toolkit workbench` |
| `/enderchest`, `/ec` | none | Opens your ender chest. | `zn.player.enderchest` | Operators | No | `/zn toolkit enderchest` |
| `/disposal` | none | Opens a disposal inventory. | `zn.player.disposal` | Operators | No | `/zn toolkit disposal` |
| `/hat` | none | Places the held item on your head. | `zn.player.hat` | Operators | No | `/zn toolkit hat` |
| `/zn prank` | `[player] [level]` | Executes a prank on a player (levels 1-5, 5.5/6) or opens dialog/inventory menu. | `zn.player.prank` | Operators | Yes (with target) | `/zn prank`, `/zn toolkit prank` |
| `/ping` | `[player]` | Shows the latency of a player. | `zn.player.ping` | Everyone | Yes (target required) | `/zn toolkit ping` |
| `/near` | none | Lists players within the configured radius. | `zn.player.near` | Everyone | No | `/zn toolkit near` |
| `/msg` | `<player> <text>` | Sends a private message. | `zn.player.msg` | Everyone | Yes | `/zn toolkit msg` |
| `/reply`, `/r` | `<text>` | Replies to the last private message. | `zn.player.reply` | Everyone | No | `/zn toolkit reply` |
| `/msgtoggle` | none | Toggles receiving private messages. | `zn.player.msgtoggle` | Everyone | No | `/zn toolkit msgtoggle` |
| `/socialspy` | none | Toggles viewing the private messages of others. | `zn.player.socialspy` | Operators | No | `/zn toolkit socialspy` |
| `/nick` | `[name]` | Sets the display name, or resets it when no name is given. | `zn.player.nick` | Everyone | No | `/zn toolkit nick` |
| `/realname` | `<nick>` | Shows the real name behind a nickname. | `zn.player.realname` | Everyone | Yes | `/zn toolkit realname` |
| `/suicide` | none | Kills yourself. | `zn.player.suicide` | Everyone | No | `/zn toolkit suicide` |
| `/mail` | `read \| clear \| send <player> <text>` | Reads or clears your mail, or sends mail to an online player. | `zn.player.mail` | Everyone | Yes (send only) | `/zn toolkit mail` |
| `/getpos` | none | Shows your coordinates and world. | `zn.player.getpos` | Everyone | No | `/zn toolkit getpos` |
| `/seen` | `<player>` | Shows how long ago a player was last online. | `zn.player.seen` | Everyone | Yes | `/zn toolkit seen` |
| `/helpop` | `<text>` | Sends a message to online staff. | `zn.player.helpop` | Everyone | Yes | `/zn toolkit helpop` |
| `/more` | none | Fills the held stack to its maximum size. | `zn.player.more` | Operators | No | `/zn toolkit more` |
| `/repair` | none | Restores the durability of the held item. | `zn.player.repair` | Operators | No | `/zn toolkit repair` |
| `/unlimited` | none | Toggles unlimited block placement. | `zn.player.unlimited` | Operators | No | `/zn toolkit unlimited` |
| `/gamemode` | `<survival\|creative\|adventure\|spectator> [player]` | Sets the game mode. | `zn.player.gamemode` | Operators | Yes (target required) | `/zn toolkit gamemode` |

## Server

Route: `/zn toolkit <action>`. Every command is also available as an optional root alias with the same name. `/time` and `/weather` are in the default disabled list.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/time` | `<day\|noon\|night\|midnight\|ticks> [world]` | Sets the world time. | `zn.server.time` | Operators | Yes | `/zn toolkit time` |
| `/weather` | `<clear\|rain\|thunder> [world]` | Sets the weather. | `zn.server.weather` | Operators | Yes | `/zn toolkit weather` |
| `/thunder` | `[world]` | Toggles thunder. | `zn.server.thunder` | Operators | Yes | `/zn toolkit thunder` |
| `/broadcast` | `<text>` | Broadcasts a message to all players. | `zn.server.broadcast` | Operators | Yes | `/zn toolkit broadcast` |
| `/motd` | none | Shows the server message of the day. | `zn.server.motd` | Everyone | Yes | `/zn toolkit motd` |
| `/rules` | none | Shows the server rules. | `zn.server.rules` | Everyone | Yes | `/zn toolkit rules` |
| `/powertool` | `<command\|clear\|list\|toggle>` | Binds a command to the held item, clears the binding, lists the bindings or toggles powertools. | `zn.server.powertool` | Operators | No | `/zn toolkit powertool` |

## Moderation

Route: `/zn toolkit <action>`. Every command is also available as an optional root alias with the same name, and `/ext` is an additional alias of `/extinguish`. `/kill` and `/kick` are in the default disabled list. See the Permissions overview for the legacy nodes accepted here. The ban, IP ban, kick, suspend and unsuspend actions need the ban module; with `modules.ban.enabled: false` they reply that it is disabled, and their screens and settings come from `modules/ban.yml`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/ban` | `<player> [reason]` | Permanently bans a player. | `zn.moderation.ban` | Operators | Yes | `/zn toolkit ban` |
| `/tempban` | `<player> <minutes> [reason]` | Bans a player for the given number of minutes. | `zn.moderation.tempban` | Operators | Yes | `/zn toolkit tempban` |
| `/unban` | `<player>` | Lifts a player ban. | `zn.moderation.unban` | Operators | Yes | `/zn toolkit unban` |
| `/banip` | `<ip\|player> [reason]` | Permanently bans an IP address. | `zn.moderation.banip` | Operators | Yes | `/zn toolkit banip` |
| `/tempbanip` | `<ip\|player> <minutes> [reason]` | Bans an IP address for the given number of minutes. | `zn.moderation.tempbanip` | Operators | Yes | `/zn toolkit tempbanip` |
| `/unbanip` | `<ip>` | Lifts an IP ban. | `zn.moderation.unbanip` | Operators | Yes | `/zn toolkit unbanip` |
| `/suspend` | `<player> [duration] [reason]` | Suspends a player; without a reason it opens the suspend dialog for online staff. | `zn.moderation.suspend` | Operators | Yes | `/zn toolkit suspend` |
| `/unsuspend` | `<player>` | Lifts a suspension. | `zn.moderation.unsuspend` | Operators | Yes | `/zn toolkit unsuspend` |
| `/kick` | `<player> [reason]` | Kicks a player. | `zn.moderation.kick` | Operators | Yes | `/zn toolkit kick` |
| `/kickall` | none | Kicks every online player except the sender. | `zn.moderation.kickall` | Operators | Yes | `/zn toolkit kickall` |
| `/kill` | `[player]` | Kills a player, or yourself. | `zn.moderation.kill` | Operators | Yes (target required) | `/zn toolkit kill` |
| `/vanish` | none | Toggles invisibility from other players. | `zn.moderation.vanish` | Operators | No | `/zn toolkit vanish` |
| `/mute` | `<player>` | Mutes a player in chat. | `zn.moderation.mute` | Operators | Yes | `/zn toolkit mute` |
| `/unmute` | `<player>` | Unmutes a player. | `zn.moderation.unmute` | Operators | Yes | `/zn toolkit unmute` |
| `/jail` | `<player> [jail]` | Jails a player in the named jail, or in the first defined jail. | `zn.moderation.jail` | Operators | Yes | `/zn toolkit jail` |
| `/togglejail` | `<player> [jail]` | Jails a player, or releases a player who is already jailed. | `zn.moderation.togglejail` | Operators | Yes | `/zn toolkit togglejail` |
| `/unjail` | `<player>` | Releases a jailed player. | `zn.moderation.unjail` | Operators | Yes | `/zn toolkit unjail` |
| `/setjail` | `<name>` | Creates a jail at the current position. | `zn.moderation.setjail` | Operators | No | `/zn toolkit setjail` |
| `/deljail` | `<name>` | Deletes a jail. | `zn.moderation.deljail` | Operators | Yes | `/zn toolkit deljail` |
| `/jails` | none | Lists the jails. | `zn.moderation.jails` | Operators | Yes | `/zn toolkit jails` |
| `/jailedplayers` | none | Lists the jailed players. | `zn.moderation.jailedplayers` | Operators | Yes | `/zn toolkit jailedplayers` |
| `/sudo` | `<player> <command>` | Makes a player run a command. | `zn.moderation.sudo` | Operators | Yes | `/zn toolkit sudo` |
| `/burn` | `<player>` | Sets a player on fire for the configured duration. | `zn.moderation.burn` | Operators | Yes | `/zn toolkit burn` |
| `/extinguish`, `/ext` | `[player]` | Extinguishes a player. | `zn.moderation.extinguish` | Operators | Yes (target required) | `/zn toolkit extinguish` |
| `/lightning` | `[player]` | Strikes lightning at a player, or at the block you are looking at. | `zn.moderation.lightning` | Operators | Yes (target required) | `/zn toolkit lightning` |
| `/nuke` | `[player]` | Drops five primed TNT above a player, or above yourself. | `zn.moderation.nuke` | Operators | Yes (target required) | `/zn toolkit nuke` |
| `/removeentities` | none | Removes monsters in the sender's world. | `zn.moderation.removeentities` | Operators | Yes | `/zn toolkit removeentities` |
| `/whois` | `[player]` | Shows the address, UUID and game mode of a player. | `zn.moderation.whois` | Operators | Yes (target required) | `/zn toolkit whois` |

## Kits

Route: `/zn toolkit <action>`. Every command is also available as an optional root alias with the same name.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/kit` | `[name]` | Gives a kit, or lists the kits when no name is given. | `zn.kit.kit` | Everyone | Yes (list only) | `/zn toolkit kit` |
| `/kits` | none | Lists the kits. | `zn.kit.kits` | Everyone | Yes | `/zn toolkit kits` |
| `/showkit` | `<name>` | Shows the item count of a kit. | `zn.kit.showkit` | Everyone | Yes | `/zn toolkit showkit` |
| `/createkit` | `<name> [cooldownSeconds]` | Creates a kit from your inventory with an optional cooldown in seconds. | `zn.kit.createkit` | Operators | No | `/zn toolkit createkit` |
| `/delkit` | `<name>` | Deletes a kit. | `zn.kit.delkit` | Operators | Yes | `/zn toolkit delkit` |
| `/kitreset` | `<player> [kit]` | Resets the cooldown of one kit, or of every kit, for a player. | `zn.kit.kitreset` | Operators | Yes | `/zn toolkit kitreset` |

## Clans

Route: `/zn clans` (alias `clan`). Root aliases: `/clan` is always registered and `/clans` is optional. All Clans commands are player-only. The module permission is `zn.clans.player`, held by everyone by default. Administrative actions also need `zn.admin`. Running the command without an action opens the clan menu when dialogs are enabled. The Command column lists the root alias once per row because every action is a subcommand of it.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/clan create` | `<name>` | Creates a clan. | `zn.clans.player` | Everyone | No | `/zn clans create` |
| `/clan disband` | none | Disbands your clan. | `zn.clans.player` | Everyone | No | `/zn clans disband` |
| `/clan invite` | `<player>` | Invites an online player. | `zn.clans.player` | Everyone | No | `/zn clans invite` |
| `/clan accept` | none | Accepts a clan invitation. | `zn.clans.player` | Everyone | No | `/zn clans accept` |
| `/clan kick` | `<player>` | Removes a member. | `zn.clans.player` | Everyone | No | `/zn clans kick` |
| `/clan leave` | none | Leaves your clan. | `zn.clans.player` | Everyone | No | `/zn clans leave` |
| `/clan ally` | `<add\|remove> <clan>` | Adds or removes an alliance. | `zn.clans.player` | Everyone | No | `/zn clans ally` |
| `/clan rival` | `<add\|remove> <clan>` | Adds or removes a rivalry. | `zn.clans.player` | Everyone | No | `/zn clans rival` |
| `/clan war` | `<start\|end> <clan>` | Starts or ends a war. | `zn.clans.player` | Everyone | No | `/zn clans war` |
| `/clan rank` | `create <rank> \| delete <rank> \| set <player> <rank> \| list` | Manages clan ranks. | `zn.clans.player` | Everyone | No | `/zn clans rank` |
| `/clan home` | none | Teleports to the clan home. | `zn.clans.player` | Everyone | No | `/zn clans home` |
| `/clan home-set` | none | Sets the clan home at the current position. | `zn.clans.player` | Everyone | No | `/zn clans home-set` |
| `/clan description` | `<text>` | Sets the clan description. | `zn.clans.player` | Everyone | No | `/zn clans description` |
| `/clan verify` | `<clan>` | Marks a clan as verified. | `zn.clans.player` and `zn.admin` | Operators | No | `/zn clans verify` |
| `/clan ban` | `<player>` | Bans a player from clans. | `zn.clans.player` and `zn.admin` | Operators | No | `/zn clans ban` |
| `/clan unban` | `<player>` | Lifts a clan ban. | `zn.clans.player` and `zn.admin` | Operators | No | `/zn clans unban` |
| `/clan ff` | `<on\|off>` | Turns your personal friendly fire on or off. | `zn.clans.player` | Everyone | No | `/zn clans ff` |
| `/clan clanff` | `<on\|off>` | Turns friendly fire inside the clan on or off. | `zn.clans.player` | Everyone | No | `/zn clans clanff` |
| `/clan globalff` | `<on\|off>` | Turns global friendly fire on or off. | `zn.clans.player` and `zn.admin` | Operators | No | `/zn clans globalff` |
| `/clan bb` | `[text]` | Posts to the clan bulletin board, or shows it when no text is given. | `zn.clans.player` | Everyone | No | `/zn clans bb` |
| `/clan stats` | `<clan>` | Shows the statistics of a clan. | `zn.clans.player` | Everyone | No | `/zn clans stats` |
| `/clan roster` | `<clan>` | Shows the members of a clan. | `zn.clans.player` | Everyone | No | `/zn clans roster` |
| `/clan list` | none | Lists the clans. | `zn.clans.player` | Everyone | No | `/zn clans list` |
| `/clan lookup` | `<player>` | Shows the clan of an online player. | `zn.clans.player` | Everyone | No | `/zn clans lookup` |
| `/clan regroup` | none | Teleports online clan members to you. | `zn.clans.player` | Everyone | No | `/zn clans regroup` |
| `/clan trust` | `<player>` | Trusts a player. | `zn.clans.player` | Everyone | No | `/zn clans trust` |
| `/clan untrust` | `<player>` | Removes the trust of a player. | `zn.clans.player` | Everyone | No | `/zn clans untrust` |
| `/clan mute` | `<player>` | Mutes a clan member. | `zn.clans.player` | Everyone | No | `/zn clans mute` |
| `/clan setbanner` | `<banner>` | Sets the clan banner. | `zn.clans.player` | Everyone | No | `/zn clans setbanner` |
| `/clan kills` | none | Shows your clan kills. | `zn.clans.player` | Everyone | No | `/zn clans kills` |
| `/clan mostkilled` | none | Shows who your clan has killed most. | `zn.clans.player` | Everyone | No | `/zn clans mostkilled` |
| `/clan coords` | none | Shows the coordinates of online clan members. | `zn.clans.player` | Everyone | No | `/zn clans coords` |
| `/clan vitals` | none | Shows the health and food of online clan members. | `zn.clans.player` | Everyone | No | `/zn clans vitals` |
| `/clan rivalries` | none | Lists your clan rivals. | `zn.clans.player` | Everyone | No | `/zn clans rivalries` |
| `/clan profile` | `[clan]` | Shows the profile of a clan; defaults to your own. | `zn.clans.player` | Everyone | No | `/zn clans profile` |
| `/clan rename` | `<name>` | Renames your clan. | `zn.clans.player` | Everyone | No | `/zn clans rename` |
| `/clan locale` | `<locale>` | Sets the clan language. | `zn.clans.player` | Everyone | No | `/zn clans locale` |
| `/clan help` | none | Lists the clan subcommands. | `zn.clans.player` | Everyone | No | `/zn clans help` |
| `/clan menu` | none | Opens the clan menu. | `zn.clans.player` | Everyone | No | `/zn clans menu` |

## Chat

Route: `/zn chat` (alias `c`). All Chat commands are player-only. The root aliases `/shout`, `/chattoggle` and `/hidechat` are optional. While typing in chat, `[item]`, `[inv]` and `[ender]` are replaced by the held item and by clickable inventory and ender chest links.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | none | Opens the Chat menu when dialogs are enabled. | none | Everyone | No | `/zn chat` or `/zn chat menu` |
| `/shout` | `[on\|off]` | Toggles, or sets, chatting to the whole server instead of nearby players. | `zn.chat.shout` | Operators | No | `/zn chat shout` |
| `/chattoggle`, `/hidechat` | none | Toggles hiding chat messages for yourself. | none | Everyone | No | `/zn chat toggle` |

## Inventory

Route: `/zn inventory` (alias `inv`). Root aliases: `/inventory` is always registered; `/invsee`, `/endersee`, `/ecsee`, `/clearinventory`, `/ci` and `/invrollback` are optional. All Inventory commands are player-only. The `/zn inventory` and `/inventory` routes need `zn.inventory.see` to be entered, in addition to the node of the action. The optional root aliases need only the node of their own action. All nodes are held by operators by default.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/inventory` | none | Opens the Inventory menu when dialogs are enabled. | `zn.inventory.see` | Operators | No | `/zn inventory menu` |
| `/invsee` | `<player>` | Opens the inventory of an online player. | `zn.inventory.see` | Operators | No | `/zn inventory see` |
| `/endersee`, `/ecsee` | `<player>` | Opens the ender chest of an online player. | `zn.inventory.see` | Operators | No | `/zn inventory endersee` |
| `/clearinventory`, `/ci` | `[player]` | Clears the inventory of an online player; defaults to yourself. | `zn.inventory.clear` | Operators | No | `/zn inventory clear` |
| none | `<player>` | Clears the ender chest of an online player. | `zn.inventory.clear` | Operators | No | `/zn inventory enderclear` |
| none | `<source> <target>` | Copies the inventory of one online player to another. | `zn.inventory.clone` | Operators | No | `/zn inventory clone` |
| none | `<source> <target>` | Copies the ender chest of one online player to another. | `zn.inventory.clone` | Operators | No | `/zn inventory enderclone` |
| none | `<player> <material> [amount]` | Gives items to an online player. | `zn.inventory.give` | Operators | No | `/zn inventory give` |
| none | `<player> <material> [amount]` | Adds items to the ender chest of an online player. | `zn.inventory.give` | Operators | No | `/zn inventory endergive` |
| `/invrollback` | `[player]` | Restores the last death backup of the player. Without a player it opens the backup browser when dialogs are enabled, and restores the caller's own backup when dialogs are off. | `zn.inventory.rollback` | Operators | No | `/zn inventory rollback` |
| none | none | Discards the death backups of players who are offline. | `zn.inventory.admin` | Operators | No | `/zn inventory reload` |

## ItemEdit

Route: `/zn itemedit` (alias `ie`). Root aliases: `/itemedit` is always registered; `/ie`, `/rename` and `/lore` are optional. All ItemEdit commands are player-only and need `zn.itemedit.admin`, held by operators by default; the legacy node `zellysnexus.itemedit` grants it. Most actions edit the item in the main hand.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/itemedit`, `/ie` | none | Opens the item editor when dialogs are enabled. Running `/zn itemedit` without an action does the same. | `zn.itemedit.admin` | Operators | No | `/zn itemedit menu` |
| `/rename` | `<name>` | Renames the held item. | `zn.itemedit.admin` | Operators | No | `/zn itemedit rename` |
| `/lore` | `add <text> \| set <line> <text> \| clear` | Adds, replaces or clears lore lines; line numbers start at 0 and the line limit is configurable. | `zn.itemedit.admin` | Operators | No | `/zn itemedit lore` |
| none | `<enchantment> <level>` | Adds an enchantment to the held item. | `zn.itemedit.admin` | Operators | No | `/zn itemedit enchant` |
| none | `[true\|false]` | Toggles, or sets, the unbreakable flag. | `zn.itemedit.admin` | Operators | No | `/zn itemedit unbreakable` |
| none | `add <attribute> <amount> [slot] [operation] \| remove <attribute>` | Adds or removes an attribute modifier. | `zn.itemedit.admin` | Operators | No | `/zn itemedit attribute` |
| none | `<number>` | Sets the custom model data. | `zn.itemedit.admin` | Operators | No | `/zn itemedit custommodeldata` |
| none | `add <flag> \| remove <flag> \| clear` | Adds, removes or clears item flags. | `zn.itemedit.admin` | Operators | No | `/zn itemedit flags` |
| none | none | Shows the type, model data, flags and enchantments of the held item. | `zn.itemedit.admin` | Operators | No | `/zn itemedit info` |
| none | `<data>` | Adds an item from its Base64-encoded form to your inventory. | `zn.itemedit.admin` | Operators | No | `/zn itemedit import` |
| none | `list \| save <key> \| get <key> \| delete <key>` | Saves the held item under a key, gives a saved item, deletes it or lists the keys. | `zn.itemedit.admin` | Operators | No | `/zn itemedit storage` |
| none | `create <key> \| give <key> [player] [amount]` | Saves the held item as a server item, or gives a server item to yourself or another online player. | `zn.itemedit.admin` | Operators | No | `/zn itemedit serveritem` |

## Tab

Route: `/zn tab` (alias `t`). No root aliases exist for this module. All Tab commands are player-only.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | none | Opens the Tab menu when dialogs are enabled. Running `/zn tab` without an action does the same. | none | Everyone | No | `/zn tab menu` |
| none | none | Shows the number of teams and online players. | none | Everyone | No | `/zn tab info` |
| none | none | Reloads the tab list for every online player. | `zn.admin.reload` | Operators | No | `/zn tab reload` |
| none | none | Toggles the custom tab list for yourself. | none | Everyone | No | `/zn tab toggle` |

## Integrations

Route: `/zn integrations` (alias `int`). No root aliases exist for this module. All Integrations commands are player-only and need `zn.admin.integrations`, held by operators by default.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | none | Opens the Integrations menu when dialogs are enabled. Running `/zn integrations` without an action does the same. | `zn.admin.integrations` | Operators | No | `/zn integrations menu` |
| none | `<player>` | Shows the LuckPerms primary group and prefix of an online player. | `zn.admin.integrations` | Operators | No | `/zn integrations perms` |
| none | `<player>` | Reports whether an online player joined through Floodgate. | `zn.admin.integrations` | Operators | No | `/zn integrations bedrock` |

## Debug

Route: `/zn debug` (alias `dbg`). The Debug module is disabled by default; enable it with `modules.debug.enabled` in `config.yml` and restart the server. No root aliases exist for this module. Each run saves a dated report under the plugin data folder.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `[area]` | Runs the self-tests of an area, or of every area when none is given. The areas are `translation`, `auth`, `clans`, `files`, `toolkit`, `threads`, `world` and `all`. | `zn.debug` | Operators | Yes | `/zn debug` |
| none | none | Opens the diagnostics menu for players when dialogs are enabled. | `zn.debug` | Operators | Yes | `/zn debug menu` |

## Server Control

Route: `/zn servercontrol` (alias `sc`). Root aliases: `/stop`, `/restart`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `stop [seconds] [reason]` | Initiates a graceful server stop with broadcast countdown. | `zn.admin.owner` | Operators | Yes | `/zn servercontrol stop` |
| none | `restart [seconds] [reason]` | Initiates a graceful server restart with countdown and restart script check. | `zn.admin.owner` | Operators | Yes | `/zn servercontrol restart` |
| none | `cancel` | Cancels an active stop or restart countdown. | `zn.admin.owner` | Operators | Yes | `/zn servercontrol cancel` |
| none | `status` | Reports whether a shutdown or restart countdown is currently active. | `zn.admin.owner` | Operators | Yes | `/zn servercontrol status` |

## Whitelist

Route: `/zn whitelist` (alias `wl`). Root alias: `/whitelist`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `on` | Enables the server whitelist. | `zn.admin.t3` | Operators | Yes | `/zn whitelist on` |
| none | `off` | Disables the server whitelist. | `zn.admin.t3` | Operators | Yes | `/zn whitelist off` |
| none | `add <player>` | Adds a player (Java or Bedrock Floodgate) to the whitelist. | `zn.admin.t3` | Operators | Yes | `/zn whitelist add` |
| none | `remove <player>` | Removes a player from the whitelist. | `zn.admin.t3` | Operators | Yes | `/zn whitelist remove` |
| none | `list` | Lists all players currently on the whitelist. | `zn.admin.t3` | Operators | Yes | `/zn whitelist list` |
| none | `reload` | Reloads the whitelist from disk. | `zn.admin.t3` | Operators | Yes | `/zn whitelist reload` |

## MOTD

Route: `/zn motd` (alias `motd`).

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `edit` | Opens the MOTD editor GUI or dialog. | `zn.admin.t3` | Operators | No | `/zn motd edit` |
| none | `preview` | Previews the rendered MOTD in chat. | `zn.admin.t3` | Operators | Yes | `/zn motd preview` |
| none | `setline <1|2> <text>` | Sets line 1 or 2 of the server MOTD. | `zn.admin.t3` | Operators | Yes | `/zn motd setline` |
| none | `preset <name>` | Applies a predefined MOTD preset. | `zn.admin.t3` | Operators | Yes | `/zn motd preset` |
| none | `icon <filename>` | Selects the server list icon file from the icons folder. | `zn.admin.t3` | Operators | Yes | `/zn motd icon` |
| none | `reload` | Reloads MOTD configuration and server icon. | `zn.admin.t3` | Operators | Yes | `/zn motd reload` |

## Jail

Route: `/zn jail` (alias `jail`). Root aliases: `/jail`, `/unjail`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `<player> [duration] [reason]` | Imprisons a player at the specified jail location. | `zn.admin.t1` | Operators | Yes | `/zn jail` |
| none | `unjail <player>` | Releases a player from jail early. | `zn.admin.t1` | Operators | Yes | `/zn unjail` |
| none | `jaillist` | Lists all jailed players, sentences, and remaining times. | `zn.admin.t1` | Operators | Yes | `/zn jaillist` |

## Thor

Route: `/zn thor` (alias `thor`). Root alias: `/thor`, `/lightning`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `[player]` | Strikes lightning at target player or block with configured options. | `zn.admin.t2` | Operators | Yes | `/zn thor` |
| none | `menu` | Opens the Thor options configuration GUI or dialog. | `zn.admin.t2` | Operators | No | `/zn thor menu` |

## Homes

Route: `/zn homes` (alias `home`). Root aliases: `/home`, `/sethome`, `/delhome`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `[name]` | Teleports to your named home (defaults to "home"). | `zn.homes.use` | Everyone | No | `/home`, `/zn homes` |
| none | `set [name]` | Sets a named home at your current location. | `zn.homes.use` | Everyone | No | `/sethome` |
| none | `del <name>` | Deletes a named home. | `zn.homes.use` | Everyone | No | `/delhome` |
| none | `list` | Opens the interactive homes navigator GUI or dialog. | `zn.homes.use` | Everyone | No | `/zn homes list` |

## Warps

Route: `/zn warps` (alias `warp`). Root aliases: `/warp`, `/setwarp`, `/delwarp`.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| none | `[name]` | Teleports to a server warp. | `zn.warps.use` | Everyone | No | `/warp`, `/zn warps` |
| none | `set <name>` | Creates a warp at your current location. | `zn.warps.admin` | Operators | No | `/setwarp` |
| none | `del <name>` | Deletes a server warp. | `zn.warps.admin` | Operators | No | `/delwarp` |
| none | `list` | Opens the interactive warps navigator GUI or dialog. | `zn.warps.use` | Everyone | No | `/zn warps list` |

## Core

These commands belong to the root command and are always available.

| Command | Syntax | Description | Permission | Default | Console | Route |
|---|---|---|---|---|---|---|
| `/zn` | `[menu]` | Opens the navigation dialog for players when dialogs are enabled, and lists the available modules otherwise. | none | Everyone | Yes (module list) | `/zn`, `/zn menu` |
| none | none | Lists the modules the sender can use. | none | Everyone | Yes | `/zn help` |
| none | none | Reloads `config.yml`. The language applies at once to every command message, to the login gate and to every menu opened afterwards; a dialog that is already open, and the tab list header and footer until the next join or `/zn tab reload`, keep the old text. The dialogs setting applies at once. Changing a module toggle needs a server restart; the sender is told and a warning is logged. | `zn.admin` | Operators | Yes | `/zn reload` |
