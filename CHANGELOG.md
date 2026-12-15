# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+26.3`.

## [Unreleased]

## [1.2.0+26.4] - 2026-12-15

### Added

- Support Fabric's Mod Protocols, which mods use since Fabric API 0.167 to require each other on the client and the server. The new **Ignore Mod Protocol Mismatches** setting, off by default, joins servers whose Mod Protocols do not match instead of disconnecting; while it is off, the disconnect message points to it. Hidden, faked, Mimic Vanilla and Mimic Server settings also apply to the Mod Protocols reported to the server.
- Join notices and the server report list the Mod Protocol mismatches that were ignored, and the report shows the server's Mod Protocols and those hidden and faked.
- Hidden mods are also removed from the mod list vanilla sends since Minecraft 26.4, and Mimic Vanilla sends it empty.

### Changed

- Update to Minecraft 26.4.
- Until a mode is chosen, OneConfig mode applies while OneConfig is installed, and Custom mode otherwise. A mode chosen before stays chosen.

## [1.1.0+26.3] - 2026-11-27

### Added

- Add a mode button at the top of the settings screen: Disabled turns the mod off without losing the settings, Custom uses the mod's own settings, and OneConfig uses the settings set in OneConfig.
- Add optional OneConfig support: the join notices and the default settings can be edited in OneConfig, which also opens the server settings. Server settings still apply in OneConfig mode, and new ones start as a copy of OneConfig's default settings.
- Add a "modlist Settings..." button to serverlist's Add Server and Edit Server Info screens that opens the server's settings.
- Add a mod icon.

## [1.0.1+26.3] - 2026-11-17

### Changed

- Choose what is reported to the server with a single "Reported Mods" option (Unchanged, Mimic Vanilla, Mimic Server, Custom) instead of three buttons. The client brand, hidden mods and fake mods are only shown for Custom, and translation protection only when something is hidden.
- Adding a server profile now adds it to the list and clears the address box instead of opening it; use Edit to change it.

### Fixed

- Removing a server profile now removes it at once instead of darkening the screen and leaving the profile editable until the list was reopened.
- The server profile list shows profiles added or edited in the meantime when you return to it.
- Section titles on the settings screens no longer show a selection border when clicked.

## [1.0.0+26.3] - 2026-11-17

### Added

- Show join notices in chat that list ignored registry entries, the mods only the server has, and the client's mods the server announced no channels for. Mismatched mods never block joining.
- Add an option, off by default, to join servers that send registry entries or registries the client does not have. Unknown blocks, items and entity types appear as configurable placeholders (air, air and the invisible marker by default), and the disconnect message points to the option while it is off.
- Edit what the server sees: a custom client brand, hidden mods (by channel namespace, including their outgoing data and login answers) and fake mods (by namespace, mirroring the server's channels, or by channel ID).
- Add one-click buttons to mimic a vanilla client, mimic the server's mod set, or restore the real mods.
- Keep hidden mods' translation keys and key binding names untranslated when signs and anvils send text back to the server.
- Add settings profiles: default settings plus per-server settings matched by address.
- Add a server report that shows what the last server announced and what the client reported.
- Add a configuration screen built from vanilla widgets, reachable from Mod Menu (optional) and an "Open modlist Settings" key binding, unbound by default.
- Add English and Simplified Chinese translations.
