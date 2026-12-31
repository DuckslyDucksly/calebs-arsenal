# Caleb's Arsenal

An authentic Minecraft **26.3** (Fabric) port of the weapons from Monolith's **BLOOD (1997)**, featuring 2D animated QAV first-person viewmodels, dual-wield **Guns Akimbo**, third-person animations, client-side dynamic lighting, Survival crafting recipes, and vanilla enchantments.

> **Legal Notice:** This repository contains **no copyrighted assets** from *Blood*. You must provide your own legally owned copy of *Blood* and run the included asset extractor before building or running the mod.

## Features

- **All 12 Blood Weapons + Guns Akimbo**: Pitchfork, Flare Pistol, Sawed-Off Shotgun, Tommy Gun (45° sweeping alt-fire), Napalm Launcher, TNT Bundle, Proximity Detonator, Remote Detonator, Aerosol Can, Tesla Cannon (with charge-synced alt-fire & underwater electrocution), Life Leech (with sentry turret), and Voodoo Doll (4-point stab + eye-stab crit + AoE chant).
- **Authentic 2D QAV Viewmodels**: Native 120 Hz Blood QAV animations scaled to the HUD, reacting to world/block/sky light and dynamic lights while keeping muzzle flashes and electric arcs fullbright.
- **Third-Person Animations & Dynamic Lights**: Custom third-person weapon poses/recoil and 100% client-side muzzle, lighter, projectile, and impact lighting.
- **Client Settings & Audio**: Separate Weapon & Voiceline volume sliders (`0%–200%`), optional Caleb kill voicelines, and sound-stacking prevention.
- **Survival Friendly**: Craftable weapons & ammo, `bloodmc:blood_weapons_griefing` gamerule (default `false`), explosion item protection, and full vanilla enchantment support (Power, Punch, Flame, Quick Charge, Multishot, Piercing, Infinity, melee enchantments).

## Requirements

- **Minecraft**: `26.3`
- **Fabric Loader**: `>=0.20.1`
- **Fabric API**: `0.170.0+26.3`
- **Java**: `25`
- **Asset Extraction Tools**: `python3`, `Pillow` (`pip install pillow`), and `ffmpeg`
- A legal copy of **Blood** containing `BLOOD.RFF`, `sounds.rff`, and `TILES*.ART` *(asset extraction and build tested on **Blood: Fresh Supply (Steam)**)*

## Setup & Build

1. **Extract assets** from your *Blood* installation directory:
   ```bash
   python3 tools/extract_blood_assets.py /path/to/Blood
   ```
   *(Or set the `BLOOD_DIR` environment variable and run `python3 tools/extract_blood_assets.py`.)*

2. **Build the mod JAR**:
   ```bash
   ./gradlew build
   ```
   The compiled mod will be in `build/libs/calebs-arsenal-1.0.0.jar`.

## Controls & Commands

- **Primary Fire**: Left-Click
- **Alt Fire**: Right-Click
- **Settings Screen**: Press `B` (rebindable) or run `/calebsarsenal settings` (alias `/bloodmc settings`)
- **Block Destruction Gamerule**: `/gamerule bloodmc:blood_weapons_griefing true|false`

## License

Code in this repository is licensed under the [MIT License](LICENSE). Extracted *Blood* game assets remain the property of their respective copyright holders.
