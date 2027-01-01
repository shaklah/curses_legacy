# Curses Legacy

**Power at a price.** A dark-fantasy Forge mod for Minecraft 1.20.1 built around a
sanity system, layered hearts and cursed artifacts that grant great power to those
willing to pay the price.

- CurseForge: <https://www.curseforge.com/minecraft/mc-mods/curses-legacy>
- Issues: <https://github.com/shaklah/curses_legacy/issues>
- Current version: **0.1.1c** | [Changelog](CHANGELOG.md)
- License: MIT

> 0.1.1c is the first public release after a full rewrite of the original
> MCreator-based 0.0.x versions. Mechanics, balance, items and recipes changed
> substantially; back up worlds before updating from 0.0.x.

## Requirements

- Minecraft **1.20.1**
- Forge **47.4.28** (loader `[47,)`)
- Java **17**
- **Curios API 5.4.2+** (required, declared in `mods.toml`)

Integrations:

- **Iron's Spells 'n Spellbooks** — optional and detected at runtime. Mana-consuming
  spell casts cost sanity, insanity drains mana and briefly blocks mana regeneration,
  and the Cursed Helmet grants spell attributes and reacts to casts and insanity
  pulses. The mod runs normally without it.
- **Enigmatic Legacy** — not declared as a hard dependency, but required to use cursed
  equipment: the Cursed Ring (`enigmaticlegacy:cursed_ring`) must be equipped in a
  Curios slot to equip or keep cursed armor, attack with the Cursed Sword, block with
  the Cursed Shield and equip the Earring of Forgiveness. Also required for the Heart
  of Hate recipe.
- **Born in Chaos** — required for the smithing recipes of the cursed armor and the
  Cursed Sword, and for the Heart of Hate recipe.
- **AppleSkin** — optional client-side compatibility: sanity and heart overlays follow
  AppleSkin's health previews, and food that restores sanity gets a preview arrow.

## Content overview

### Sanity

Sanity is a server-authoritative 0–100 stat per player, stored in Forge persistent
player NBT and synchronized to the client for the HUD. It survives relogging and
dimension changes and resets to full on death. Creative and spectator players are not
affected.

What lowers sanity:

- taking damage: −0.5 per point of damage, up to 5 per hit;
- darkness at light level 3 or lower: −0.15 per second;
- a scary music disc playing in a jukebox within 16 blocks: −0.5 per second (if both
  scary and normal discs play, the scary one wins);
- killing a villager or a tamed pet you can see within 20 blocks: −10;
- Iron's Spells: mana-consuming casts cost `spellCastSanityCost` (default 1.0) sanity
  per 20 mana spent, up to 5 per cast; continuous channels are charged once.

What restores sanity:

- passive regeneration while above zero: +0.05 per second;
- a normal music disc in a jukebox within 16 blocks: +0.5 per second;
- a lit campfire within 5 blocks: +0.1 per second;
- your own pet within 5 blocks: +0.1 per second, and watching a pet within 20 blocks:
  +0.1 per second (both can apply);
- taming an animal: +5;
- eating sweet food (`curseslegacy:sweet_foods` tag) or cake: +1;
- sleeping through the night: +10, at most once per in-game day.

Passive regeneration does not pull you out of zero sanity; an active source is needed
to recover.

The HUD shows an animated eye next to the hotbar with a sanity meter and a trend
arrow; the numeric value can be enabled in the config. As sanity drops, the screen
loses colour, crimson capillaries and a vignette creep in, a heartbeat, whispers and
phantom footsteps grow louder, and a shadow moves at the edge of your vision. All of
these are client-local and depend on the HUD options.

At zero sanity you become **Insane**, shown by the hidden `curseslegacy:insanity`
effect:

- an immediate pulse, then every 10 seconds, drains 10% of current health (at least
  1 HP, never below 1 HP total);
- confusion hits every 13.5–22.5 seconds for 3.5 seconds;
- the camera sways and the FOV breathes;
- with Iron's Spells, each pulse also drains 10% of current mana (at least 1 mana) and
  blocks mana regeneration for 5 seconds.

With `lowSanityThreshold` (default 30), the low-sanity visuals intensify; screen
pressure starts building below 60 sanity.

### Nightmare Hound

At 30 sanity or lower (non-peaceful difficulty, non-creative players), a Nightmare
Hound may spawn 12–20 blocks away. The base interval is 2–5 minutes and scales down
to 25% (about 30–75 seconds) at zero sanity.

The hound is a translucent dark wolf with glowing eyes. It hunts only its bound
low-sanity player, cannot be damaged, tamed, fed or leashed, and drops no loot. After
landing a single bite it dissolves into smoke; if its target's sanity recovers or the
target becomes invalid, it leaves after 15 seconds. The feature can be disabled with
`enableNightmareCreatures`.

### Hearts

Three layers sit on top of vanilla health without changing `MAX_HEALTH`:

| Layer | HP per heart | Capacity | Behaviour |
| --- | --- | --- | --- |
| Silver | — | 10% of max health | Innate barrier. While it has HP, it absorbs an entire ordinary hit and the excess is discarded. Restores 0.5 HP/s after 10 seconds without damage. Refills on respawn. |
| Soul | 2 HP | 50% of max health | Absorbs ordinary damage after silver. Does not regenerate, is lost on death, and can also absorb the excess of lethal magic or wither damage. |
| Cursed | 2 HP | 200% of max health | Absorbs ordinary damage after soul hearts. Does not regenerate and is lost on death. When a heart breaks, it deals 5 damage to every other living entity within 5 blocks, including pets and other players (one burst per hit even if several hearts break). Also appears as cursed HP from the Cursed Chestplate. |

- Ordinary damage goes silver → soul → cursed → regular health. With the Cursed
  Chestplate active, regular HP is converted into cursed HP and the order becomes
  silver → soul → regular health → cursed HP.
- Magic, indirect magic and wither damage hit regular health first; excess damage
  spills into the other layers. Poison only drains regular health and never below
  1 HP (half a heart), and is fully blocked while the Cursed Chestplate is active.
  Void and `/kill` damage bypass all layers.
- Soul and cursed hearts are currently **not** changing sanity.
- Lost soul hearts are restored by Potions of Soul (or Soul Heart items); lost cursed
  hearts are restored by Cursed Heart items. Silver refills on respawn and after the
  regeneration delay.
- The HUD draws silver frames on the first red hearts, soul hearts over the last red
  slots (filled right to left) and cursed hearts as a separate row above the red
  hearts, with gain flashes and loss shakes.

### Cursed equipment

All cursed equipment needs the Cursed Ring from Enigmatic Legacy equipped in a Curios
slot. Without the ring, armor is unequipped automatically, the sword cannot attack,
the shield cannot block and the earring is unequipped. Cursed equipment cannot be
dropped in Survival (blocked in the inventory and with the drop key); only Creative
players can drop it. Cursed armor carries Curse of Binding, is fire-resistant and
enchantable.

- **Cursed Helmet** — custom model with an animated flame behind the visor and a
  burning hat that flares on spell casts and insanity pulses. Grants +100% max mana,
  spell power and mana regeneration, and +50% spell resistance, cast speed and
  cooldown reduction (with Iron's Spells installed). Potions the wearer drinks are
  drunk twice as fast and come out stronger: instant effects, regeneration, poison and
  wither gain one level, while speed, strength, jump, haste, weakness, slowness,
  absorption, health boost and resistance get a larger amplifier boost. Splash potions
  thrown by the wearer have a 20% larger radius and boosted effects. Curse: sanity is
  capped at 30 (so hounds can hunt you), spell sanity costs are doubled (up to 10 per
  cast), and each insanity pulse drains 20% of current mana.
- **Cursed Chestplate** — custom model with phantom wings. While active, converts 1
  regular HP into cursed HP every 0.25 seconds, up to 200% of max health, and doubles
  hunger and saturation exhaustion. Natural regeneration stops while the chestplate is
  worn (until cursed HP is converted back); only Instant Health potions restore cursed
  HP, and removing the chestplate slowly converts cursed HP back into regular HP. While
  airborne, press Jump again to use the wings: a regular air jump (5 second cooldown,
  reset on landing), hold Shift to launch upward, hold Ctrl to dash, or hold
  Ctrl+Shift for a long glide-dash. Jumping from the ground with Shift launches upward
  and with Ctrl dashes forward. While falling, hold Shift to hover and hold Ctrl to
  fold the wings and fall normally (otherwise the wings slow your fall). The wings
  need free space behind you and do not work in water, on ladders, in vehicles, while
  elytra flying or in creative flight.
- **Cursed Leggings** — +10% movement speed. Sprinting grants Speed I and raises it by
  one level every 5 seconds, up to Speed IV at 15 seconds; after 60 seconds of
  continuous sprinting you catch fire unless protected by the Earring of Forgiveness.
  Piglins treat you as neutral.
- **Cursed Boots** — step height +0.6 blocks, Dolphin's Grace in water, no sinking in
  powder snow and no freezing. Fall damage is increased from 3 blocks onward.
- **Cursed Sword** — 8192 durability and +0.2 entity reach. Hits on the same target
  within 16 ticks build a combo of up to 10 hits; when the combo window closes,
  Sunder detonates for up to 90% of the target's current HP (scaling with combo
  length), bypassing armor, shields, enchantments, resistance, absorption and hurt
  cooldown. Regular health takes the hit first; soul hearts (and cursed HP while the
  chestplate is active) absorb the excess. Recoil deals 25% of the burst (up to
  7.5 HP) and is blocked by the Earring of Forgiveness; recoil exceeding your current
  health becomes debt, and at 0 HP every 8 HP of debt costs 1 soul HP. Healing repays
  debt.
- **Cursed Shield** — a fire-resistant shield with 672 durability that can only be
  raised while the ring is worn. No survival recipe yet.
- **Earring of Forgiveness** — a Curios earring that can only be equipped with the
  ring and cannot be removed outside Creative. Blocks sword recoil, leggings ignition,
  extra fall damage and the chestplate's hunger/saturation penalty (HP conversion
  continues). It does not affect the helmet's curse. While the ring is worn, piglins
  are neutral and endermen ignore you. No survival recipe yet.
- **Heart of Hate / Shard of Hate** — 9 shards form a Heart of Hate and a Heart of
  Hate breaks into 9 shards. Shards are the material for smithing cursed equipment.

### Potions and heart items

- **Potion of Soul** restores 1 soul heart (2 HP); **Potion of Soul II** restores 2
  (4 HP). Brew: Strong Potion of Healing + Soul Sand → Potion of Soul; Potion of
  Soul + Glowstone Dust → Potion of Soul II. Drinking returns a glass bottle and is
  refused at full soul capacity. While the helmet is active, the potion restores
  twice as many soul hearts and is drunk twice as fast.
- **Soul Heart** and **Cursed Heart** are creative-only items (no survival recipe):
  use one to add a heart of that layer. They currently do not change sanity.
- **Cursed Shield** and **Earring of Forgiveness** also have no survival recipes yet.

### Recipes

- Cursed Helmet, Chestplate, Leggings, Boots: smithing table — corresponding Dark
  Metal armor piece (Born in Chaos) + Shard of Hate + Netherite Upgrade Smithing
  Template. Requires Born in Chaos to be installed.
- Cursed Sword: smithing table — Soul Cutlass (Born in Chaos) + Shard of Hate +
  Netherite Upgrade Smithing Template. Requires Born in Chaos.
- Heart of Hate: shaped crafting — 4 Seed of Chaos, Potion of Rampage, Guardian Heart,
  Evil Ingot and 2 Netherite Ingots. Requires Born in Chaos and Enigmatic Legacy.
- 9 Shards of Hate → 1 Heart of Hate and 1 Heart of Hate → 9 Shards of Hate: always
  available.

### Commands

- `/curseslegacy sanity get [target]`
- `/curseslegacy sanity set <value> [target]`
- `/curseslegacy sanity reset [target]`
- `/curseslegacy hearts get [target]`
- `/curseslegacy hearts set <soul> <cursed> [target]`
- `/curseslegacy hearts reset [target]`

Reading another player's value and all `set`/`reset` subcommands require permission
level 2.

### Configuration

The common config is generated at `config/curseslegacy-common.toml` and ships with
Russian comments (keys and defaults are the same in every language):

| Section | Key | Default | Purpose |
| --- | --- | --- | --- |
| `sanity` | `maxSanity` | `100.0` | Maximum sanity value (1–10000). |
| `sanity` | `lowSanityThreshold` | `30.0` | Low-sanity warning/visual threshold. |
| `sanity` | `enableInsanity` | `true` | Enable the insanity effect at zero sanity (health drain, mana effects). |
| `sanity` | `spellCastSanityCost` | `1.0` | Sanity lost per 20 mana in an Iron's Spells cast, up to 5 per cast (double with the helmet). `0` disables. |
| `sanity.nightmare` | `enableNightmareCreatures` | `true` | Allow Nightmare Hound attacks. |
| `hud` | `enableHud` | `true` | Show the sanity eye; required for sanity visuals. |
| `hud` | `enableLowSanityEffects` | `true` | Vignette, capillaries, eye animation and hallucinations. |
| `hud` | `enableScreenShaders` | `true` | Desaturation and screen distortion; disable if it conflicts with other shader mods. |
| `hud` | `enableSanitySounds` | `true` | Heartbeat and hallucination sounds. |
| `hud` | `sanitySoundVolume` | `0.8` | Volume of sanity sounds, 0–1. |
| `hud` | `showNumber` | `false` | Show the numeric sanity value above the eye. |

### Multiplayer

State is server-authoritative; clients only draw visuals and play local sounds and
send input packets. The network protocol version is **17** and is checked on
connection, so the server and every client must run the same mod version.

### Compatibility and modpacks

- Tested with **Better Combat**; not tested with **Epic Fight**.
- Adds no biomes, structures or world generation.
- Forge 1.20.1 only; no ports to other Minecraft versions or mod loaders are planned.
- MIT-licensed: modpacks may include the mod without asking.

## Building from source

Requires JDK 17.

```powershell
.\gradlew.bat build
```

```bash
./gradlew build
```

The jar is written to `build/libs/curseslegacy-0.1.1c.jar`. A successful build also
copies it to `../versions/` (a local development convenience outside the repository).

Dependencies:

- Curios is resolved from `https://maven.theillusivec4.top/` and Iron's Spells from
  CurseMaven. If local copies exist in `libs/` (for example
  `libs/curios-forge-5.4.2+1.20.1.jar` and
  `libs/irons_spellbooks-1.20.1-3.4.0.6-mapped.jar`), Gradle uses those instead; the
  folder is ignored by Git and never published. Delete `libs/` to resolve remotely.
- Mappings: **Parchment `2023.09.03-1.20.1`** on top of official Mojang names
  (plugin `org.parchmentmc.librarian.forgegradle`).

Development runs:

```powershell
.\gradlew.bat runClient
.\gradlew.bat runServer
.\gradlew.bat runClient -PclientRunDir=run-client
```

The last command starts a second client in a separate game directory for local
multiplayer testing. `run/`, `run-client*/`, `logs/`, `.gradle*/` and `build/` are
local output and are ignored by Git.

All source and resource files are UTF-8 without BOM (see `.editorconfig`). Keep the
IDE encoding at UTF-8, otherwise the Russian lang strings and `§` colour codes show up
as mojibake.

## Project layout

```
src/main/java/net/shaklah/curseslegacy/
  client/      armor and hound models, renderers, HUD, tools, sounds, client events
  command/     /curseslegacy
  compat/      Iron's Spells integration (loaded only when the mod is present)
  config/      common Forge config
  entity/      Nightmare Hound
  hearts/      silver/soul/cursed hearts, damage routing and HUD sync
  init/        items, entities, effects, particles, sounds, tags, Curios slot
  item/        cursed equipment, sword, shield, earring, Heart and Shard of Hate
  network/     SimpleChannel packets (protocol 17)
  potion/      insanity effect, Potions of Soul, helmet potion hooks
  procedures/  armor bonuses and penalties, sword combo, wing flight
  sanity/      sanity and nightmare managers, events, vision
  util/        per-player persistent data keys
src/main/resources/
  assets/curseslegacy/  models, textures, sounds, shaders, particles, lang files
  coremods/             small ASM hooks for vanilla code that Forge events cannot reach
  data/                 recipes, damage types and tags, item tags, loot tables
```

The `coremods/` hooks handle damage routing between heart layers, HUD heart
positions, healing and exhaustion with chest hearts, drop blocking for bound cursed
equipment and AppleSkin health-preview compatibility.

## License

MIT — see [LICENSE](LICENSE).
