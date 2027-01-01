# Changelog

All notable changes to Curses Legacy are listed here. Versions follow
`<major>.<minor>.<patch>` with optional letter suffixes for pre-release builds.

## [0.1.1c] — 2026-12-31

First public release after the full rewrite of the mod. The previous CurseForge
release was `0.0.13` (2024-12-16), which was built on MCreator; `0.1.1c` is a
ground-up rebuild on Forge 47 with new mechanics, balance, models and recipes.

> **Upgrade warning:** worlds created with 0.0.x saves should be backed up before
> updating. Mechanics, item behaviour, recipes and balance changed substantially, and
> some old items/blocks from 0.0.x are no longer part of the mod.

### Added

- **Sanity system** (0–100, server-authoritative, configurable maximum):
  - losses from damage, darkness, scary music discs, killing villagers/pets and
    (optionally) Iron's Spells casts;
  - recovery from passive regeneration, normal music discs, lit campfires, nearby or
    watched pets, taming animals, sweet food/cake and sleeping;
  - low-sanity visuals (desaturation, vignette, pulsing capillaries, animated eye,
    camera sway, FOV breathing) and whisper/phantom-step/heartbeat sounds;
  - **Insanity** at zero sanity: periodic health drain, confusion pulses, camera/FOV
    distortion, and optional Iron's Spells mana drain with a short regeneration block.
- **Sanity HUD**: animated eye next to the hotbar with a colored meter, trend arrow and
  optional numeric value; AppleSkin compatibility for health and sanity previews.
- **Nightmare Hound**: a translucent, unkillable wolf that hunts low-sanity players,
  bites once and vanishes; its spawn interval scales with sanity.
- **Layered hearts** that do not change maximum health:
  - **Silver hearts** — innate damage-absorbing barrier (10% of max health) with a
    10-second regeneration delay;
  - **Soul hearts** — up to 50% of max health, 2 HP per heart, restoreable with the new
    **Potion of Soul** / **Potion of Soul II** (brewed from Strong Healing, Soul Sand
    and Glowstone Dust);
  - **Cursed hearts** — up to 200% of max health, 2 HP per heart, explode for 5 damage
    in a 5-block radius when broken (including pets and other players);
  - full damage routing rules for ordinary, magic/wither, poison, void and Sunder
    damage, with dedicated heart HUD layers and animations.
- **Potion of Soul** and **Potion of Soul II**, plus creative-only **Soul Heart** and
  **Cursed Heart** items.
- **Reworked cursed armor set**:
  - Cursed Helmet — new model, animated visor flame and burning hat reactions, Iron's
    Spells attributes, enhanced potions/splash potions and the sanity cap curse;
  - Cursed Chestplate — new model with animated phantom wings, HP-to-cursed-HP
    conversion, doubled hunger drain, flight controls (air jump, launch, dash, hover,
    glide-dash) and the hunger penalty;
  - Cursed Leggings — will rework in 0.1.1d;
  - Cursed Boots — will rework in 0.1.1e.
- **Cursed Sword** — new model and behaviour: extended reach, 10-hit combo and Sunder
  detonation (up to 90% of the target's current HP), recoil with recoil debt and soul
  HP cost, healing repaying debt.
- **Heart of Hate / Shard of Hate** materials and conditional recipes for the armor,
  sword and Heart of Hate.
- **Commands**: `/curseslegacy sanity get|set|reset` and
  `/curseslegacy hearts get|set|reset` with optional target player.
- **Common config** (`config/curseslegacy-common.toml`) for sanity, nightmare creatures
  and HUD/effect/sound settings.
- Curios is now a hard dependency (5.4.2+); Iron's Spells 'n Spellbooks is an optional
  integration loaded only when present.

### Changed

- Complete rewrite of the codebase, assets and models; removed MCreator-generated code
  and legacy GeckoLib prototypes.
- Sanity and heart state are server-authoritative and synchronized to clients; all
  gameplay effects are applied on the server.
- Cursed equipment requires the Enigmatic Legacy **Cursed Ring** to equip/use and can
  only be dropped in Creative; cursed armor carries Curse of Binding.
- Wing air jumps are no longer limited to a fixed number of jumps: the chestplate now
  has a 5-second air-jump cooldown that resets on landing, plus launch, dash, hover
  and glide-dash controls.
- Updated textures, sounds, particles, shaders and Russian/English localization.
- Build tooling updated: Forge 47.4.28, Parchment mappings `2023.09.03-1.20.1`, JDK 17.

### Removed

- Leftover MCreator-generated code, legacy GeckoLib armor prototypes and outdated
  0.0.x content that is no longer part of the mod.

### Known limitations

- `Soul Heart`, `Cursed Heart`, `Cursed Shield` and `Earring of Forgiveness` currently
  have no survival recipes and are available from the creative inventory (or commands)
  only. 
- The armor, Cursed Sword and Heart of Hate recipes require **Born in Chaos**, and the
  Heart of Hate recipe also requires **Enigmatic Legacy**; cursed equipment needs the
  Enigmatic Legacy Cursed Ring to function.
- Iron's Spells integration is optional; its attributes and mana effects only work when
  the mod is installed.
- The mod has not been play-tested in every environment yet: multiplayer, dedicated
  servers and upgrading old worlds should be tested with a backup first.

## Earlier versions

- `0.0.13` — 2024-12-16 — last public MCreator-based build (superseded by 0.1.1c).
- Internal builds `0.1.1`, `0.1.1a`, `0.1.1b` were development snapshots of the rewrite
  and were not published separately.
