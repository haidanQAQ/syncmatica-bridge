# Syncmatica Bridge

A client-side Fabric mod for Minecraft 26.3. Queue schematic shares in a singleplayer world and send them automatically through Syncmatica when you next join the selected server.

English | [简体中文](README_zh.md)

## Installation

Download `syncmatica-bridge-26.3-0.1.1.jar` from the [v0.1.1 prerelease](https://github.com/haidanQAQ/syncmatica-bridge/releases/tag/v0.1.1) and place it in your client's `mods` folder. The server uses its existing Syncmatica installation.

| Dependency | Version |
| --- | --- |
| Minecraft Java Edition | 26.3 |
| Java | 25 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.166.2+26.3 (build and verification version) |
| Syncmatica | 0.3.20 |
| Litematica | 0.29.1 |
| MaLiLib | 0.30.2 |

## Usage

1. In a singleplayer world, open the Litematica placement list and Shift-click **Share**.
2. Select a server from your saved Multiplayer list and click **Queue share**. The picker shows the first and last two characters of the host and hides the port. You can quit the game once you see the save confirmation.
3. Using the same game instance and account, join the selected server normally. After the Syncmatica handshake, the mod uploads the queued shares and reports success in chat.
4. Open **Queued shares** in the upper left of the pause menu to view or remove jobs. You can retry after joining the selected server.

The queue lives in `syncmatica-bridge/pending` inside the game instance. Each job stores a copy of the schematic and its placement, including dimension, position, rotation, mirror settings, and subregion changes supported by Syncmatica. The queue survives game restarts and world replacements as long as this directory remains in place. Join using the server address you selected when queuing the share. A hostname and an IP address are matched separately.

Interrupted uploads retry from the beginning on a later join, subject to Syncmatica's existing permissions and quotas. If the server already registered the placement, Bridge checks its UUID and schematic checksum against the synced list before clearing the job. Shift-clicking **Share** in multiplayer still uses Syncmatica's usual flow.

## In-game verification

- Queue a share in singleplayer, quit Minecraft, then restart and check that the job appears in **Queued shares**.
- Join a different server and confirm the job remains queued. Join the selected server and verify the synced placement's dimension, coordinates, orientation, and subregion changes.
- After the success message, reconnect and check for duplicates. Place the same schematic at another position and confirm both placements can be queued.
- Interrupt a transfer and reconnect. Check that the job remains available and can finish on retry.
- Shift-click **Share** in multiplayer and confirm that direct sharing still works.

## Build from source

Use Java 25. Put these dependencies in the Git-ignored `local-mods` directory.

- `syncmatica-fabric-26.3-0.3.20.jar`
- `litematica-fabric-26.3-0.29.1.jar`
- `malilib-fabric-26.3-0.30.2.jar`

Run `./gradlew build` on Linux or macOS, or `gradlew.bat build` on Windows. Find the JAR in `build/libs`. To build against local Minecraft dependencies, pass `-PlocalMinecraftClasspath=path` with a UTF-8 file containing one JAR path per line. Include the unobfuscated Minecraft 26.3 JAR, Fabric Loader, Mixin, and the Minecraft libraries needed for compilation.

[Upstream Syncmatica 26.3-0.3.20](https://github.com/sakura-ryoko/syncmatica/tree/26.3-0.3.20) · [CC0-1.0](LICENSE)
