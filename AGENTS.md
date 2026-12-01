# FractionCore — Agent Guide

## Project overview

FractionCore is a proprietary Java 21 plugin for Paper-based Minecraft servers. It is the core engine for Fraction Guild Clans v2.0 and currently has version `0.0.3` in `gradle.properties`.

The implemented gameplay is centered on guild creation and management, ranks, invitations and join requests, guild relations, homes and settings, chat/nameplate tags, disbanding, and cuboid protection flags. Configuration, language, and database infrastructure are implemented. Most other registered modules are lifecycle/configuration placeholders; an enabled placeholder module does not mean its advertised gameplay is complete.

This is a server plugin, not a standalone application. It has no required external plugins, but it does use bundled Java libraries and requires the appropriate JDBC driver on the server classpath. PlaceholderAPI integration, public guild events, and the broader external API described in `docs/API.md` are still planned.

Primary user documentation is in `README.md`. `docs/GUILD_SYSTEM.md` is the detailed Polish gameplay reference; most other documentation and source comments are in English. `index.html` is an interactive roadmap portal, not part of the plugin runtime.

## Technology and key configuration files

- **Language/runtime:** Java 21, Paper API `1.20.6-R0.1-SNAPSHOT`.
- **Build:** Gradle Kotlin DSL with the included Gradle `9.5.1` wrapper.
- **Commands:** Paper's Brigadier command API, registered through Paper lifecycle events.
- **Text:** Adventure `Component` and MiniMessage, with legacy `&`/`§` color parsing.
- **Configuration:** Configurate YAML `4.1.2`.
- **Persistence:** HikariCP `6.2.1`, JDBC, and `SqlDialect`; SQLite is the default, with MySQL and PostgreSQL options.
- **Tests:** JUnit Jupiter `5.11.0` and Mockito `5.14.0`.
- **Development server:** `xyz.jpenilla.run-paper` `3.0.2`, configured for Paper 1.20.6 with 2 GB minimum/maximum heap.

Important files:

- `build.gradle.kts` — dependencies, Java toolchain, tests, resource expansion, JAR packaging, and `runServer`.
- `gradle.properties` — group, project version/description, and Gradle performance settings. The group is `pl.Ljimex`; this differs from the Java package below and should not be silently normalized.
- `settings.gradle.kts` — root project name.
- `gradle/wrapper/gradle-wrapper.properties` — wrapper version and distribution.
- `src/main/resources/plugin.yml` — plugin metadata and permission nodes. `${version}` and `${description}` are expanded by `processResources`.
- `src/main/resources/config.yml` — default global, database, and module-enablement settings.
- `src/main/resources/modules/*.yml` — default per-module settings.
- `src/main/resources/lang/{pl_PL,en_US}.yml` — default translations.
- `.gitignore` — excludes Gradle/build output, IDE files, and the `run/` development server.

## Build, test, and run commands

Use JDK 21 and the wrapper rather than a system Gradle installation:

```bash
./gradlew build          # Compile, run tests, and package the plugin
./gradlew test           # Run the JUnit suite
./gradlew clean build    # Clean rebuild
./gradlew runServer      # Download/start a local Paper 1.20.6 server
```

On Windows without a Unix shell, use `gradlew.bat` with the same arguments. To run one test class:

```bash
./gradlew test --tests 'pl.Ljimmex.fractionCore.database.config.DatabaseTypeTest'
```

The build produces `build/libs/FractionCore-0.0.3.jar` for the current version. The `jar` task directly unpacks runtime dependencies into the plugin JAR and excludes duplicate entries; there is no Shadow plugin. Paper and JDBC drivers are `compileOnly` and are not bundled. Configurate, HikariCP, and their runtime dependencies are bundled.

`runServer` is an interactive, long-running manual test environment; its files belong under the ignored `run/` directory. Use `op YourNickname` in the server console when administrator permissions are needed.

For deployment, copy the built JAR into a Paper server's `plugins/` directory and restart the server. The server administrator must also provide the JDBC driver for the selected database engine, including SQLite, as required by `build.gradle.kts`. There is no automated CI or deployment configuration in this repository.

At runtime the plugin writes to `plugins/FractionCore/`:

- `config.yml`
- `modules/*.yml`
- `lang/pl_PL.yml` and `lang/en_US.yml`
- `data/database.db` by default when SQLite is selected

Back up a live database and configuration before deploying schema or migration changes.

## Source layout and module divisions

All main Java code uses the case-sensitive base package `pl.Ljimmex.fractionCore`:

```text
src/main/java/pl/Ljimmex/fractionCore/
├── FractionCore.java             # Plugin startup/shutdown and service wiring
├── FractionCoreLoader.java       # Empty Paper plugin-loader extension point
├── command/                      # Brigadier root/admin commands
│   └── guild/                    # One class per guild subcommand plus helpers
├── config/                       # ConfigManager, ModuleConfig, DebugManager
│   └── model/                    # Object-mapped main configuration models
├── cuboid/model/                 # Cuboid actions, flag types, and flag values
├── database/
│   ├── async/                    # DatabaseExecutor and task exception
│   ├── config/                   # Database settings and engine enum
│   ├── dao/                      # DAO interfaces and JDBC implementations
│   ├── dialect/                  # Cross-engine SQL differences
│   ├── entity/                   # Guild/player/cuboid/relation entities
│   └── migration/                # Versioned Java migrations
├── lang/                         # Language loading, parsing, and placeholders
├── listener/                     # Global join/quit message listener
├── module/                       # BaseModule, ModuleManager, and module states
│   └── modules/                  # Registered feature modules
│       └── guild/
│           ├── listener/         # Guild chat, connection, home, cuboid listeners
│           └── service/          # GuildService facade and tag service
│               └── impl/         # Focused managers, caches, results, cuboid logic
└── util/                         # Time utilities
```

Tests mirror main packages under `src/test/java/pl/Ljimmex/fractionCore/`.

### Startup and runtime flow

`FractionCore.onEnable()` performs the main composition:

1. Initialize `ConfigManager` and `DebugManager`.
2. Register 13 modules: `database`, `lang`, `economy`, `guild`, `cuboid`, `egg`, `ranking`, `gui`, `tab`, `map`, `villagers`, `backup`, and `webhook`.
3. Load enabled states and enable modules in dependency order.
4. When `database`, `lang`, and `guild` are running, create `GuildService` from database DAOs, `DatabaseExecutor`, guild configuration, and `LangManager`.
5. Inject the service into `GuildModule`, register cuboid protection when `cuboid` is running, and register `/guild` (alias `/g`) through Paper's command lifecycle.
6. Register global player connection messages.

`ModuleManager` topologically sorts dependencies, enables dependencies before dependents, disables dependents when a dependency is disabled, and detects dependency cycles. `BaseModule` owns listener registration and cleanup; commands use Paper's lifecycle API rather than reflective Bukkit command registration. `guild` depends on `database` and `lang`; `cuboid` depends on `guild`. Other dependency declarations are in each module class.

Only `database`, `lang`, `guild`, and `cuboid` currently contain substantive runtime behavior. The remaining modules have empty `onEnable()`/`onDisable()` methods, although their dependency and configuration structure already exists. `villagers` and `webhook` are disabled by default.

`GuildService` is the facade used by commands. It delegates creation, membership, ranks, settings, disbanding, relations, and cuboids to focused managers sharing `GuildContext`. `GuildCommand` assembles Brigadier nodes from `command/guild/` classes; `GuildAdminCommand` handles module, language, reload, debug, and PlugMan-related administration.

### Persistence and threading

DAO implementations use JDBC `PreparedStatement`s and try-with-resources. Their methods are synchronous and generally throw `SQLException`. `DatabaseExecutor` provides a fixed pool of four daemon threads for blocking database work. SQLite is forced to a Hikari pool size of one; MySQL/PostgreSQL use the configured pool size.

Keep blocking DAO calls off the Bukkit main thread. Existing asynchronous command paths fetch/mutate data through `DatabaseExecutor`, then schedule player, inventory, world, scoreboard, and message effects back onto the main server thread with Bukkit's scheduler (or `DatabaseExecutor.sync`). Do not call Bukkit API methods from arbitrary database threads, and check that a player is still online before applying delayed effects.

Schema migrations are Java objects listed in `MigrationManager`; `schema_version` records the latest applied version. Migrations currently run from version 1 through 9. Add a new, later migration for schema changes rather than changing an already released migration. Use `SqlDialect` for engine-specific SQL and verify behavior on every affected database engine.

### Configuration and localization

`ConfigManager` creates missing files, object-maps the main configuration, and merges missing defaults into existing main/module YAML files. Main settings require corresponding classes in `config/model/`; module settings are read through `ModuleConfig` using dot-separated paths.

`LangManager` loads YAML language files and resolves active language → `en_US` → raw key. Messages support prefixes, `{placeholder}` substitution, MiniMessage, and legacy color codes. Add or update keys in both bundled language files when changing user-facing text. `/guild admin lang reset` deletes and regenerates language files, so it is destructive to local translation edits.

## Development conventions

- Use 4-space indentation and follow the existing class/method naming and package layout. No formatter, Checkstyle, SpotBugs, or other lint task is configured.
- Keep command classes thin: parse/validate command input and permissions there, then delegate gameplay to `GuildService` or the appropriate manager.
- Keep business operations separated from main-thread side effects, following the existing async result/`apply...Effects` pattern.
- Use Adventure components and language keys for player output rather than bypassing `LangManager`/`MessageParser`.
- Use Configurate APIs already present in the project; do not introduce a second YAML/configuration framework.
- Use try-with-resources for every JDBC connection, statement, and result set. Bind user-originated values with prepared-statement parameters.
- Register permissions in `plugin.yml` as well as enforcing them in Brigadier `.requires(...)` checks. Preserve guild-rank checks in service/manager logic.
- When adding a module, extend `BaseModule`, declare dependencies, register it in `FractionCore.registerModules()`, and add its enablement to `config.yml`. If it has a dedicated config, add the resource under `src/main/resources/modules/` and its filename to `ConfigManager.MODULE_CONFIG_FILES`.
- When changing commands, update the Brigadier node, `plugin.yml` permissions if needed, both language files, and relevant command documentation.
- Update `CHANGELOG.md` and relevant docs for user-visible changes. Some existing docs are stale; see below.

## Testing strategy

The current suite contains nine focused unit-test classes covering time utilities, database engine/rank/entity behavior, cuboid flag values, async executor behavior, player-guild/relation caches, and result records. Tests use package-private JUnit 5 classes, descriptive camelCase method names, JUnit assertions, and Mockito where a Paper/entity object is needed.

Add tests beside the code under test using the same package structure. Prefer isolated logic that does not require a running Bukkit server. There is no MockBukkit dependency, database integration-test harness, or automated end-to-end server suite; do not assume those facilities exist.

After unit tests, manually verify gameplay-affecting changes with `./gradlew runServer` or a separate Paper test server. Check startup logs, database migration behavior, affected commands/permissions, relogging, and module reload/disable behavior where relevant. Test both success and denial paths for protection and rank-sensitive changes.

## Security and operational considerations

- Never commit real database credentials, production configs, databases, or the generated `run/` server. Defaults in resources intentionally contain empty passwords.
- Do not log database passwords or other connection secrets.
- Preserve permission checks on administrative commands and rank/ownership checks on guild mutations.
- Preserve prepared-statement parameter binding and resource cleanup when editing DAOs.
- Treat migrations as production data changes: append versions, consider existing installations, and recommend backups.
- Keep Bukkit/world/inventory/player operations on the main thread and database I/O off it.
- Ensure the correct external JDBC driver is present when testing or deploying; a successful JAR build alone does not provide it.

## Documentation map and known staleness

- `docs/GUILD_SYSTEM.md` — detailed Polish guild/cuboid behavior and commands.
- `docs/ARCHITECTURE.md` — high-level module and data-flow overview.
- `docs/DEVELOPMENT.md` — developer setup and local server configuration.
- `docs/TESTING.md` — step-by-step Polish manual verification guide for builds, gameplay, persistence, and module lifecycle.
- `docs/DATABASE.md` — schema overview, but its migration table only documents versions 1–3; `MigrationManager` is authoritative through version 9.
- `docs/API.md` — explicitly a skeleton; planned events/API features are not implemented.
- `docs/FGC_Roadmap_v2.pdf` and `docs/Fraction_Guild_Clans_v2.0_Dokumentacja.pdf` — product roadmap/specification.
- `CHANGELOG.md` — release history and feature scope.

Use source and build files as authoritative where docs disagree. In particular, the changelog's initial note about bundled JDBC drivers no longer matches the current `compileOnly` driver configuration.
