# Legion 3000

Standalone Fabric mod for Minecraft 26.2. No Mythlings code or dependency.

## Commands
- `/legion spawn` — assemble 3,000 player-shaped soldiers in a 60 × 50 formation in front of you.
- `/legion cancel` — cancel the remaining queued spawns.
- `/legion remove` — remove every soldier spawned by this mod.

Soldiers use Minecraft's built-in `minecraft:mannequin` avatar entity: a full player model, not an armor stand or zombie. Each gets a randomized skin from the 26.2 built-in player skins and two bundled CC0 skin textures, Netherite armor with varied trims, and a Netherite sword. Mannequins have no AI, are immovable, invulnerable, silent, and have their NPC description hidden.

The formation and all soldier facings use your player's body yaw, not your camera look direction. Spawning is throttled to 12 soldiers per server tick to smooth server load. Each soldier is tagged so the mod can remove its own soldiers without touching other mannequins. Their entity pitch is set slightly upward so their gaze angles above eye level.

The two additional 64×64 skin PNGs are downloaded during the GitHub build from MojoLauncher under CC0 1.0:
- Cyan Hoodie
- Rose Explorer

Skin source and license: https://mojolauncher.net/mojo-launcher-skin-download/

Requires Minecraft 26.2, Fabric Loader 0.19.5+, Fabric API 0.161.0+26.2, and Java 25.
