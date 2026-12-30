# NoriAC (NRAC — Nori Anti-Cheat)

An independently developed, modular anti-cheat project for Paper and Purpur servers.

> **Current status:** Core bootstrap only (v0.1.0-SNAPSHOT). This build does not claim to detect cheats yet. Detection modules will be implemented and tested incrementally to reduce false positives.

## Requirements

- Java 25
- Paper/Purpur 26.2 (API target; verify against the exact server build before production use)

## Build

~~~bash
git clone https://github.com/programeieixp/NoriAC.git
cd NoriAC
gradle build
~~~

The plugin JAR is created in build/libs/.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| /nrac | Show plugin status | nrac.command |
| /nrac status | Show plugin status | nrac.command |
| /nrac reload | Reload configuration | nrac.admin |

## Planned modules

- Movement: Fly, Speed, NoFall, Jesus, Phase, Step
- Combat: Reach, Aim, AutoClicker, Criticals, Hitbox
- Player/world: Scaffold, FastPlace, FastBreak, interaction validation
- Packet: malformed packet handling and rate monitoring
- Platform: violation levels, staff alerts, configurable punishments, storage, and API

Planned does not mean implemented. Each check will be documented with its limitations and tested before being enabled by default.

## Development principles

- Original implementation; no copied code from closed-source or restricted anti-cheat projects.
- Conservative defaults and explicit check toggles.
- Prefer evidence over automatic punishment; false-positive testing comes first.
- Never describe a check as supported until it is implemented and verified.

## License

See LICENSE. Third-party APIs and libraries remain under their respective licenses.
