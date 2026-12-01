# FractionCore

**A modular guild engine for Paper servers, built for Fraction Guild Clans v2.0.**

FractionCore provides guild creation and management, member ranks, invitations and join requests, guild relations, homes, chat/nameplate tags, and configurable cuboid protection. It uses modern Paper APIs, Adventure components, asynchronous database access, and versioned schema migrations.

[Features](#features) · [Requirements](#requirements) · [Installation](#installation) · [Commands](#commands) · [Building](#building-from-source) · [Testing](#testing) · [Documentation](#documentation)

> **Project status:** development preview `0.0.3`. The guild, cuboid, language, and database modules contain implemented gameplay/runtime behavior. Other registered modules are primarily lifecycle and configuration placeholders; their advertised features are not yet complete.

## Features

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

### Platform and persistence

- Paper Brigadier commands registered through the command lifecycle API.
- Adventure Components, MiniMessage, and legacy color-code support.
- SQLite by default, with MySQL and PostgreSQL support.
- HikariCP connection pooling and JDBC `PreparedStatement` access.
- Java-based schema migrations from version 1 through 9.
- Asynchronous database work with Bukkit effects returned to the main thread.
- English and Polish language files with fallback handling.
- Central and per-module YAML configuration with default merging.

### Module status

| Module | Current status |
|--------|----------------|
| `guild` | Implemented guild gameplay |
| `cuboid` | Implemented territory flags and protection |
| `database` | Implemented persistence and migrations |
| `lang` | Implemented localization |
| `economy`, `egg`, `ranking`, `gui`, `tab`, `map`, `backup` | Lifecycle/configuration placeholders |
| `villagers`, `webhook` | Placeholders, disabled by default |

An enabled placeholder module does not indicate that its advertised gameplay is ready.

## Requirements

| Component | Requirement |
|-----------|-------------|
| Server | Paper 1.20.6 |
| Runtime | Java 21 |
| Build | JDK 21; the included Gradle wrapper is used automatically |
| Required plugins | None |
| Database driver | The JDBC driver for the selected database must be available on the server classpath |
| Optional integration | PlugMan, only for `/guild admin plugin reload` |

Paper and JDBC drivers are `compileOnly` dependencies and are **not bundled** in the plugin JAR. PlaceholderAPI integration is planned, not currently implemented.

## Installation

1. Download `FractionCore-0.0.3.jar` from [Releases](../../releases), or build it from source.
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

Do not commit production configurations or real database credentials. SQLite uses a Hikari pool size of one; MySQL and PostgreSQL use the configured pool size.

### Module configuration

Each module has a dedicated file in `plugins/FractionCore/modules/`. Missing keys are merged from bundled defaults when configuration is loaded. See [the guild system guide](docs/GUILD_SYSTEM.md) for gameplay-specific options.

### Language configuration

Translations are stored in `plugins/FractionCore/lang/`. Message resolution follows:

```text
active language → en_US → raw message key
```

Update both bundled language files when adding messages to the project. `/guild admin lang reset` deletes and regenerates language files, so it also removes local translation edits.

## Commands

The root command is `/guild`, with `/g` as an alias. Arguments in `<angle brackets>` are required; arguments in `[square brackets]` are optional.

### Guild creation and information

| Command | Permission | Description |
|---------|------------|-------------|
| `/guild create <name> <tag>` | `fractioncore.command.guild` | Start guild creation |
| `/guild create confirm` | `fractioncore.command.guild` | Confirm creation |
| `/guild info [tag]` | `fractioncore.command.guild` | Show guild information |
| `/guild help [category]` | `fractioncore.command.guild` | Show help |

### Membership and ranks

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

### Settings and relations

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

### Administration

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

- [Guild system reference](docs/GUILD_SYSTEM.md) — detailed Polish gameplay and command reference.
- [Manual testing guide](docs/TESTING.md) — step-by-step verification in Polish.
- [Architecture](docs/ARCHITECTURE.md) — modules, data flow, threading, and caches.
- [Development guide](docs/DEVELOPMENT.md) — development environment and conventions.
- [Database reference](docs/DATABASE.md) — schema overview; `MigrationManager` is authoritative for migration versions.
- [API skeleton](docs/API.md) — planned API, not implemented functionality.
- [Changelog](CHANGELOG.md) — release history.

## Technology stack

| Layer | Technology |
|-------|------------|
| Language | Java 21 |
| Server API | Paper 1.20.6, Brigadier lifecycle commands |
| Text | Adventure, MiniMessage |
| Configuration | Configurate YAML 4.1.2 |
| Persistence | HikariCP 6.2.1, JDBC, SQLite/MySQL/PostgreSQL |
| Build | Gradle 9.5.1, Kotlin DSL |
| Tests | JUnit Jupiter 5.11.0, Mockito 5.14.0 |

## License and author

FractionCore is proprietary software. Redistribution or modification without the author's permission is prohibited unless otherwise stated in a dedicated license.

**Author:** [Ljimex](https://github.com/Ljimex)
