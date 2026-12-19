# Syncmatica Bridge

A client-side Fabric mod for Minecraft 26.3. Choose a destination for a Litematica placement from singleplayer or multiplayer. Bridge shares through Syncmatica on the current server or queues the share until you join the destination.

English | [简体中文](README_zh.md)

## Installation

Download `syncmatica-bridge-26.3-0.2.0.jar` from the [v0.2.0 prerelease](https://github.com/haidanQAQ/syncmatica-bridge/releases/tag/v0.2.0) and place it in your client's `mods` folder. The server uses its existing Syncmatica installation.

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

1. Open the Litematica placement list in singleplayer or multiplayer and Shift-click **Share**.
2. Select a server. The picker shows the saved Multiplayer list and includes your current server even if you joined it by direct connection. Addresses show only the first and last two characters of the host, with the port hidden.
3. Click **Share now** for the current server. If you choose a different server or you're in singleplayer, click **Queue share**. Using the same instance and account, join the destination normally to send the queued share. Syncmatica reports success in chat after the server confirms it.
4. Open **Queued shares** in the upper left of the pause menu to view or remove jobs. You can retry after joining the selected server.

The queue lives in `syncmatica-bridge/pending` inside the game instance. Each job stores a copy of the schematic and its placement, including dimension, position, rotation, mirror settings, and subregion changes supported by Syncmatica. The queue survives game restarts and world replacements as long as this directory remains in place. Join using the server address you selected when queuing the share. A hostname and an IP address are matched separately.

Interrupted uploads retry from the beginning on a later join, subject to Syncmatica's existing permissions and quotas. If the server already registered the placement, Bridge checks its UUID and schematic checksum against the synced list before clearing the job. Litematica's **Shared Schematics** main menu entry appears in multiplayer.

## In-game verification

- Queue a share in singleplayer, quit Minecraft, then restart and check that the job appears in **Queued shares**.
- Join a different server and confirm the job remains queued. Join the selected server and verify the synced placement's dimension, coordinates, orientation, and subregion changes.
- After the success message, reconnect and check for duplicates. Place the same schematic at another position and confirm both placements can be queued.
- Interrupt a transfer and reconnect. Check that the job remains available and can finish on retry.
- From server A, choose A and confirm that the share appears without reconnecting. Choose server B for another share and verify it only appears after joining B.
- Confirm that Litematica's **Shared Schematics** entry is hidden in singleplayer and visible in multiplayer. The placement list's **Share** button should open the picker in both modes.

## Build from source

Use Java 25. Put these dependencies in the Git-ignored `local-mods` directory.

- `syncmatica-fabric-26.3-0.3.20.jar`
- `litematica-fabric-26.3-0.29.1.jar`
- `malilib-fabric-26.3-0.30.2.jar`

Run `./gradlew build` on Linux or macOS, or `gradlew.bat build` on Windows. Find the JAR in `build/libs`. To build against local Minecraft dependencies, pass `-PlocalMinecraftClasspath=path` with a UTF-8 file containing one JAR path per line. Include the unobfuscated Minecraft 26.3 JAR, Fabric Loader, Mixin, and the Minecraft libraries needed for compilation.

[Upstream Syncmatica 26.3-0.3.20](https://github.com/sakura-ryoko/syncmatica/tree/26.3-0.3.20) · [CC0-1.0](LICENSE)
