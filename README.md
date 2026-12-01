<div align="center">

# FractionCore

**Modular guilds, territory protection and persistent gameplay for Minecraft Paper servers.**

Built for **Fraction Guild Clans v2.0** · Designed around modular architecture and modern Paper APIs.

![Version](https://img.shields.io/badge/version-0.0.3-2563eb?style=flat-square)
![Paper](https://img.shields.io/badge/Paper-1.20.6-22c55e?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-f97316?style=flat-square&logo=openjdk&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.5.1-02303A?style=flat-square&logo=gradle)
![Status](https://img.shields.io/badge/status-development%20preview-eab308?style=flat-square)
![License](https://img.shields.io/badge/license-proprietary-64748b?style=flat-square)

[**Releases**](../../releases) · [**Features**](#features) · [**Installation**](#installation) · [**Commands**](#commands) · [**Documentation**](#documentation)

</div>

---

## Overview

FractionCore is a modular Minecraft plugin that provides the foundation for guild-based gameplay on Paper servers. It combines guild management, player relations, territory protection and database-backed persistence in a single, configurable system.

The project uses the Paper command lifecycle API, Adventure components, asynchronous database operations and versioned schema migrations. Each module has its own lifecycle and configuration, allowing server administrators to control which components are enabled.

> [!IMPORTANT]
> **Development preview — v0.0.3.** Guild gameplay, cuboid protection, persistence and localization are implemented. The remaining modules are development placeholders, not production-ready features. Test the plugin in a separate environment before deploying it to a live server.

## Features

| Guilds | Territory protection | Server infrastructure |
| :--- | :--- | :--- |
| Creation and member management | Configurable cuboid flags | Modular configuration |
| Five guild ranks | Relation-aware access rules | SQLite, MySQL and PostgreSQL |
| Alliances and enemies | TNT and friendly-fire flags | Asynchronous database operations |
| Guild homes and tags | Localized denial messages | English and Polish localization |

<details>
<summary><strong>Explore all implemented features</strong></summary>

### Guild management

- Guild creation with validation, preview, confirmation, and configurable item costs.
- Member invitations, join requests, leaving, kicking, bans, and leadership transfer.
- Five guild ranks with rank-sensitive management operations.
- Guild descriptions, visibility settings, homes, and delayed teleportation.
- Alliances, enemies, neutral relations, and relation-aware colors.
- Guild tags in chat and on nameplates, including member rank indicators.
- Controlled guild disbanding with confirmation and cleanup.

### Cuboid protection

- Configurable flags for building, destroying, interaction, block use, TNT, and friendly fire.
- Flag values for public access, denial, members, allies, and leaders.
- In-memory cuboid, membership, and relation lookups on event hot paths.
- Localized denial messages and configurable post-explosion build cooldown.

### Platform & persistence

- Paper Brigadier commands registered through the command lifecycle API.
- Adventure Components, MiniMessage, and legacy color-code support.
- SQLite by default, with MySQL and PostgreSQL support.
- HikariCP connection pooling and JDBC `PreparedStatement` access.
- Java-based schema migrations from version 1 through 9.
- Asynchronous database work with Bukkit effects returned to the main thread.
- English and Polish language files with fallback handling.
- Central and per-module YAML configuration with default merging.

</details>

## Module status

| Module | Status | Scope |
| :--- | :--- | :--- |
| `guild` | ✅ Implemented | Guild gameplay and management |
| `cuboid` | ✅ Implemented | Territory flags and protection |
| `database` | ✅ Implemented | Persistence and schema migrations |
| `lang` | ✅ Implemented | Localization and message handling |
| `economy` | 🚧 Placeholder | Lifecycle and configuration |
| `egg` | 🚧 Placeholder | Lifecycle and configuration |
| `ranking` | 🚧 Placeholder | Lifecycle and configuration |
| `gui` | 🚧 Placeholder | Lifecycle and configuration |
| `tab` | 🚧 Placeholder | Lifecycle and configuration |
| `map` | 🚧 Placeholder | Lifecycle and configuration |
| `backup` | 🚧 Placeholder | Lifecycle and configuration |
| `villagers` | ⏸️ Disabled by default | Placeholder |
| `webhook` | ⏸️ Disabled by default | Placeholder |

Enabling a placeholder module does not make its advertised gameplay available. PlaceholderAPI integration is planned but not implemented.

## Requirements

| Component | Requirement |
|-----------|-------------|
| Server | Paper 1.20.6 |
| Runtime | Java 21 |
| Build | JDK 21; the included Gradle wrapper is used automatically |
| Required plugins | None |
| Database driver | The JDBC driver for the selected database must be available on the server classpath |
| Optional integration | PlugMan, only for `/guild admin plugin reload` |

> [!NOTE]
> Paper and JDBC drivers are `compileOnly` dependencies and are **not bundled** in the plugin JAR. Ensure the selected JDBC driver is available, even when using SQLite.

## Installation

1. Download `FractionCore-0.0.3.jar` from [Releases](../../releases) if available, or [build it from source](#building-from-source).
2. Copy the JAR into the server's `plugins/` directory.
3. Ensure that the appropriate JDBC driver is available on the server classpath, including when SQLite is selected.
4. Back up any existing database and configuration before upgrading.
5. Restart the server and check the console for successful module initialization and database migrations.

The plugin generates its runtime configuration in:

```text
plugins/FractionCore/
├── config.yml
├── lang/
│   ├── en_US.yml
│   └── pl_PL.yml
├── modules/
│   ├── guild.yml
│   ├── cuboid.yml
│   └── other module configs
└── data/
    └── database.db       # Default SQLite location
```

## Configuration

### Main configuration

`plugins/FractionCore/config.yml` controls language, database connectivity, connection pooling, custom join/quit messages, and module enablement.

```yaml
general:
  version: 2
  language: pl_PL
  debug: false

database:
  type: SQLITE # SQLITE, MYSQL, POSTGRESQL
  sqlite:
    file: "data/database.db"
  pool:
    max-size: 10

modules:
  guild:
    enabled: true
  cuboid:
    enabled: true
```

> [!CAUTION]
> Never commit production configurations or real database credentials.

 SQLite uses a Hikari pool size of one; MySQL and PostgreSQL use the configured pool size.

### Module configuration

Each module has a dedicated file in `plugins/FractionCore/modules/`. Missing keys are merged from bundled defaults when configuration is loaded. See [the guild system guide](docs/GUILD_SYSTEM.md) for gameplay-specific options.

### Language configuration

Translations are stored in `plugins/FractionCore/lang/`. Message resolution follows:

```text
active language → en_US → raw message key
```

Update both bundled language files when adding messages to the project.

> [!WARNING]
> `/guild admin lang reset` deletes and regenerates language files. Back up custom translations before using it.

## Commands

The root command is `/guild`, with `/g` as an alias. Arguments in `<angle brackets>` are required; arguments in `[square brackets]` are optional.

### Quick reference

| Command | Action |
| :--- | :--- |
| `/guild help` | Discover available commands |
| `/guild create <name> <tag>` | Start guild creation |
| `/guild create confirm` | Confirm guild creation |
| `/guild invite <player>` | Invite a player |
| `/guild join <tag>` | Join or request to join a guild |
| `/guild home` | Teleport to the guild home |
| `/guild cuboidflag` | View cuboid flags |
| `/guild admin module list` | View module states |

<details>
<summary><strong>Guild creation and information — full command and permission reference</strong></summary>

| Command | Permission | Description |
|---------|------------|-------------|
| `/guild create <name> <tag>` | `fractioncore.command.guild` | Start guild creation |
| `/guild create confirm` | `fractioncore.command.guild` | Confirm creation |
| `/guild info [tag]` | `fractioncore.command.guild` | Show guild information |
| `/guild help [category]` | `fractioncore.command.guild` | Show help |

</details>

<details>
<summary><strong>Membership and ranks — full command and permission reference</strong></summary>

| Command | Permission | Description |
|---------|------------|-------------|
| `/guild invite <player>` | `guild.user.invite` | Invite a player |
| `/guild invite cancel` | `guild.user.invite` | Cancel guild invitations |
| `/guild invite decline <tag>` | `guild.user.invite` | Decline an invitation |
| `/guild join <tag>` | `guild.user.join` | Accept an invitation or request to join |
| `/guild leave` | `guild.user.leave` | Leave the guild |
| `/guild kick <player>` | `guild.user.kick` | Kick a member |
| `/guild promote <player> [rank]` | `guild.user.promote` | Promote a member |
| `/guild demote <player> [rank]` | `guild.user.demote` | Demote a member |
| `/guild leader <player>` | `guild.user.leader` | Transfer leadership |
| `/guild ban <player> [reason]` | `guild.user.ban` | Ban a player |
| `/guild unban <player>` | `guild.user.unban` | Remove a guild ban |
| `/guild banlist` | `guild.user.ban` | List banned players |
| `/guild requests` | `guild.user.requests` | List join requests |
| `/guild joinaccept <player>` | `guild.user.joinaccept` | Accept a join request |
| `/guild joindecline <player>` | `guild.user.joindecline` | Decline a join request |

</details>

<details>
<summary><strong>Settings and relations — full command and permission reference</strong></summary>

| Command | Permission | Description |
|---------|------------|-------------|
| `/guild sethome` | `guild.user.sethome` | Set the guild home |
| `/guild home` | `guild.user.home` | Teleport to the guild home |
| `/guild description <text>` | `guild.user.description` | Change the guild description |
| `/guild flag <flag> <value>` | `guild.user.flag` | Change a guild setting |
| `/guild ally <tag>` | `guild.user.ally` | Send an alliance request |
| `/guild allyaccept <tag>` | `guild.user.allyaccept` | Accept an alliance |
| `/guild allydecline <tag>` | `guild.user.allydecline` | Decline an alliance |
| `/guild enemy <tag>` | `guild.user.enemy` | Declare an enemy relation |
| `/guild neutral <tag>` | `guild.user.neutral` | Restore a neutral relation |
| `/guild relations` | `guild.user.relations` | List relations |
| `/guild cuboidflag [flag] [value]` | `guild.user.cuboidflag` | List or change cuboid flags |
| `/guild disband` | `guild.user.disband` | Start disband confirmation |
| `/guild disband confirm` | `guild.user.disband` | Confirm disbanding |

</details>

<details>
<summary><strong>Administration — full command and permission reference</strong></summary>

| Command | Permission | Description |
|---------|------------|-------------|
| `/guild admin module list` | `fractioncore.admin.module` | List modules and states |
| `/guild admin module enable <module>` | `fractioncore.admin.module` | Enable a module |
| `/guild admin module disable <module>` | `fractioncore.admin.module` | Disable a module and its dependents |
| `/guild admin module reload [module]` | `fractioncore.admin.module` | Reload one or all modules |
| `/guild admin lang reload` | `fractioncore.admin.lang.reload` | Reload language files |
| `/guild admin lang reset` | `fractioncore.admin.lang.reload` | Regenerate language files |
| `/guild admin reload` | `fractioncore.admin.reload` | Reload configuration and modules |
| `/guild admin debug <true\|false>` | `fractioncore.admin.debug` | Toggle debug logging |
| `/guild admin plugin reload` | `fractioncore.admin.plugin.reload` | Reload through PlugMan |

</details>

`fractioncore.command.guild` and `guild.user.*` default to `true`. Administrative permissions default to `op`. Rank checks are also enforced in guild service logic and are not replaced by Bukkit permissions.

## Building from source

Clone the repository and use the included Gradle wrapper with JDK 21:

```bash
git clone https://github.com/Ljimmex/FractionCore.git
cd FractionCore
./gradlew clean build
```

On Windows without a Unix shell:

```bat
gradlew.bat clean build
```

The resulting artifact is:

```text
build/libs/FractionCore-0.0.3.jar
```

The build uses Gradle `9.5.1`, the Java 21 toolchain, JUnit 5, and Mockito. Configurate, HikariCP, and their runtime dependencies are unpacked into the plugin JAR; Paper and JDBC drivers are not bundled.

## Testing

Run the automated unit tests without starting a server:

```bash
./gradlew test
```

For a guided manual verification of startup, commands, permissions, persistence, guild gameplay, cuboid protection, and module lifecycle, see **[docs/TESTING.md](docs/TESTING.md)**.

To start the optional local Paper development server:

```bash
./gradlew runServer
```

The generated `run/` directory is ignored by Git. Review and accept the Minecraft EULA before starting a server, and provide any required JDBC driver.

## Project structure

```text
FractionCore/
├── src/main/java/pl/Ljimmex/fractionCore/
│   ├── command/          # Brigadier root and guild subcommands
│   ├── config/           # Global and module configuration
│   ├── database/         # JDBC, DAOs, entities, dialects, migrations
│   ├── lang/             # Language loading and message parsing
│   └── module/           # Module lifecycle and feature implementations
├── src/main/resources/   # Plugin metadata and default YAML files
├── src/test/             # JUnit and Mockito tests
├── docs/                 # Architecture, gameplay, database, and testing guides
├── build.gradle.kts
└── gradle.properties
```

## Documentation

Detailed references for server administrators and developers are available in the repository.

- [Guild system reference](docs/GUILD_SYSTEM.md) — detailed Polish gameplay and command reference.
- [Manual testing guide](docs/TESTING.md) — step-by-step verification in Polish.
- [Architecture](docs/ARCHITECTURE.md) — modules, data flow, threading, and caches.
- [Development guide](docs/DEVELOPMENT.md) — development environment and conventions.
- [Database reference](docs/DATABASE.md) — schema overview; `MigrationManager` is authoritative for migration versions.
- [API skeleton](docs/API.md) — planned API, not implemented functionality.
- [Changelog](CHANGELOG.md) — release history.

## Technology stack

![Java](https://img.shields.io/badge/Java-21-f97316?style=flat-square&logo=openjdk) ![Paper](https://img.shields.io/badge/Paper-API-22c55e?style=flat-square) ![SQLite](https://img.shields.io/badge/SQLite-003B57?style=flat-square&logo=sqlite) ![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)

| Layer | Technology |
|-------|------------|
| Language | Java 21 |
| Server API | Paper 1.20.6, Brigadier lifecycle commands |
| Text | Adventure, MiniMessage |
| Configuration | Configurate YAML 4.1.2 |
| Persistence | HikariCP 6.2.1, JDBC, SQLite/MySQL/PostgreSQL |
| Build | Gradle 9.5.1, Kotlin DSL |
| Tests | JUnit Jupiter 5.11.0, Mockito 5.14.0 |

## License & author

FractionCore is proprietary software. Redistribution or modification without the author's permission is prohibited unless otherwise stated in a dedicated license.

For bug reports or feature suggestions, use the repository's [Issues](../../issues) section if enabled. For licensing or redistribution requests, contact the author.

---

<div align="center">

**FractionCore** · Fraction Guild Clans v2.0

Developed by [Ljimex](https://github.com/Ljimex)

[Back to top](#fractioncore)

</div>
