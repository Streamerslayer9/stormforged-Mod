# Stormforged

A Forge 1.20.1 mod about fire and lightning magic. Mine Stormsteel, craft three elemental staffs powered by a recharging mana bar, wear a set of armor that awakens around you, and awaken a 12-perk tree at the Stormheart Altar. Everything on screen is animated.

Requires **Minecraft 1.20.1** and **Forge 47.x** (the build is set to 47.3.0 in `gradle.properties`). No other mods needed.

## Building the jar

You need **JDK 17**. The project ships without the Gradle wrapper jar (a binary I couldn't bundle), so do one of these once:

- **Easiest:** download any Forge 1.20.1 MDK from https://files.minecraftforge.net and copy its `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` into this folder. Or copy them from any existing Forge 1.20.1 project.
- **Or** install Gradle 8.1+ and run `gradle wrapper --gradle-version 8.1.1` in this folder.

Then run `./build.sh` (Windows: `build.bat`), or `./gradlew build`. The mod jar is `build/libs/stormforged-1.0.0.jar`. Drop it in your `mods` folder. For a dev client: `./gradlew runClient`.

**No local setup?** Push this folder to a GitHub repository. The included workflow (`.github/workflows/build.yml`) builds the jar in the cloud with no wrapper needed; download it from the Actions tab (artifact `stormforged-jar`).

The first build downloads Minecraft and Forge, so it needs internet and a few minutes.

## Getting started

1. **Find Stormsteel.** Mine **Stormsteel Ore** (iron pickaxe or better, underground anywhere in the Overworld) and smelt the raw ore. No ore yet? Craft ingots from 1 iron ingot + 1 blaze powder + 1 copper ingot (makes 2).
2. **Craft your first staff.** The Ember Staff is the cheapest. Hold it and right-click; watch the mana bar in the top-left.
3. **Build the Stormheart Altar.** Right-click it to open the perk tree (or press **K** anywhere). Sneak + right-click it to fully recharge your mana.
4. **Spend ingots on perks,** gear up in Stormsteel armor, and hunt Storm Wisps in the mountains.

## Recipes

| Item | Recipe |
|---|---|
| Stormsteel Ingot (x2) | 1 iron ingot + 1 blaze powder + 1 copper ingot (shapeless). Or smelt/blast Raw Stormsteel or the ore block. |
| Block of Stormsteel | 9 ingots. Also crafts back into 9 ingots. |
| Ember Staff | Top row ingot, fire charge, ingot; 2 sticks straight down the middle |
| Storm Staff | Same layout with a lightning rod in the middle of the top row |
| Inferno Staff | Same layout with a magma block on top and 2 blaze rods as the handle |
| Stormbrand Blade | 2 ingots + 1 stick (sword shape) |
| Pickaxe / Axe / Shovel / Hoe | Standard shapes with ingots and sticks |
| Helmet / Chestplate / Leggings / Boots | Standard armor shapes with ingots |
| Stormheart Altar | Row 1: ingot, lightning rod, ingot. Row 2: obsidian in the middle. Row 3: 3 obsidian |

## Staffs and mana

Right-click to cast. Each cast costs mana, starts a cooldown, and uses 1 durability. Mana: 100 max, regenerates 4 per second (configurable). Creative mode casts for free.

| Staff | Spell | Mana |
|---|---|---|
| Ember Staff | Fast fireball with a flame trail | 15 |
| Storm Staff | Lightning strike where you aim (36 blocks, must be 4+ blocks away) | 35 |
| Inferno Staff | Fire shockwave: 8 damage, ignite and knockback in a 6 block radius | 50 |

## Armor and weapon

- **Stormbrand Blade:** diamond-tier sword that sets targets on fire.
- **Stormsteel armor:** slightly better than diamond. **Full set bonus:** +50 max mana, double mana regeneration, permanent fire resistance, immune to lightning, and a 20% chance on melee hits to arc lightning to nearby mobs. Putting the set on plays an awakening effect, and sparks and embers cling to you while it's worn.

## Perks

Open with **K** or the altar. Perks cost **Stormsteel Ingots** from your inventory, and each branch is a chain of four. Drag to pan, scroll to zoom, click a node to unlock it. **Respec** refunds every ingot spent (creative players are refunded nothing).

| Branch | Perks (cost) |
|---|---|
| Arcane | Arcane Reservoir: +25 mana (2). Swift Recovery: +30% regen (3). Frugal Casting: -15% staff cost (5). Mana Surge: +8 mana per kill (6). |
| Ember | Kindled Strikes: melee ignites (2). Twin Flame: Ember Staff fires two fireballs (4). Inferno Mastery: +2 radius and +4 damage (6). Phoenix Heart: survive a killing blow once per 5 minutes with a firestorm (10). |
| Storm | Static Step: +10% speed (2). Thunder Cadence: -40% Storm Staff cooldown (4). Tempest Call: Storm Staff also strikes 2 nearby enemies (6). Storm Aura: zaps close enemies for 3 damage every 1.5 s (8). |

Completing a branch triggers a MASTERY celebration. Perks, mana and the Phoenix timer survive death.

## World content

- **Stormsteel Ore:** veins of up to 7 from deep caves up to y=100. Fortune works, Silk Touch keeps the ore. Glows faintly and crackles.
- **Storm Wisp:** a floating storm cloud with a glowing face, four orbiting lightning shards and a swaying tail (a custom 3D model, animated in code). Spawns in mountain biomes. Throws fireballs like a blaze, ignores lightning, zaps its target every few seconds, and has its own ambient, hurt, death and zap sounds. Drops Raw Stormsteel and blaze powder. Wearing the full set makes you immune to its zaps.
- **Advancements:** a Stormforged tab with 8 advancements.

## Sound

21 custom sound events (Ogg Vorbis, with subtitles for the in-world ones), all synthesized from scratch for this mod: staff casts and impacts, the Storm Staff's charge-up, the Inferno eruption, a mana-fail thud, the armor set awakening and fizzling, Phoenix Heart, the altar, the Storm Wisp, and a full set of perk-screen sounds (hover, charge, unlock fanfare, mastery, deny, respec). They are mapped in `assets/stormforged/sounds.json`; swap any `.ogg` in `assets/stormforged/sounds/` for your own with the same name.

## Polish

Animated mana bar with cost preview, lagging trail, sparks and a shake when you can't afford a spell. Animated item and block textures. Particle effects for every spell (flame trails, lightning beams and rings, an Inferno eruption). A fully animated perk screen with a comet-and-shockwave unlock sequence, cursor sparks, parallax, sonar pings and fades.

## Config

`config/stormforged-common.toml` (created on first launch): base max mana, regen per second, armor set bonus and Arcane Reservoir bonus. Perk costs and spell numbers are in the source (see below).

## For modders: where things are

- `perk/Perk.java`: perk list, costs and branch layout. Effects live in `mana/ManaHelper`, the staff classes and `event/ModEvents`.
- `item/*StaffItem.java`: each staff only implements `cast(...)`. Copy `EmberStaffItem` to add one, register it in `registry/ModItems`, then add a lang entry, item model, texture and recipe.
- `client/PerkScreen.java` and `client/ManaOverlay.java`: all UI drawing and animation.
- Textures are plain PNGs under `src/main/resources/assets/stormforged/textures`; animated ones are vertical strips with a `.mcmeta`. Replace any with your own art using the same file name.
- Worldgen, recipes, loot, advancements and biome modifiers are datapack JSON under `src/main/resources/data/stormforged`.

## Troubleshooting

- *Build fails with "Could not find gradlew":* see "Building the jar" above.
- *Wrong Java:* Forge 1.20.1 needs JDK 17 (not 8 or 21 as the toolchain for Gradle).
- *Perk key does nothing:* check Controls > Stormforged; it defaults to K and needs no open screen.

## License

MIT. See `LICENSE`.
