#!/usr/bin/env python3
"""Generates item models, client item definitions, en_us.json, and 26.3 crafting recipes."""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "bloodmc")
DATA = os.path.join(ROOT, "data", "bloodmc")

ALL_ITEMS = [
    # 12 Weapons
    "pitchfork",
    "flare_pistol",
    "sawed_off",
    "tommy_gun",
    "napalm_launcher",
    "tnt_bundle",
    "proximity_detonator",
    "remote_detonator",
    "aerosol_can",
    "tesla_cannon",
    "life_leech",
    "voodoo_doll",
    # 9 Ammo items
    "flare",
    "shotgun_shell",
    "tommy_bullet",
    "gasoline_can",
    "aerosol_can_ammo",
    "tesla_charge",
    "trapped_soul",
    "voodoo_essence",
    "remote_tnt",
    # Powerups
    "guns_akimbo",
    # 4 Projectile visual items
    "proj_flare",
    "proj_napalm",
    "proj_tesla",
    "proj_soul",
]

LANG = {
    "itemGroup.bloodmc.arsenal": "BloodMC Arsenal",
    "gamerule.bloodmc.blood_weapons_griefing": "Blood Weapons Block Destruction",
    "gamerule.bloodmc.blood_weapons_griefing.description": "Whether explosions and fire from BloodMC weapons destroy or ignite blocks.",
    # Weapons
    "item.bloodmc.pitchfork": "Pitchfork",
    "item.bloodmc.flare_pistol": "Flare Pistol",
    "item.bloodmc.sawed_off": "Sawed-Off Shotgun",
    "item.bloodmc.tommy_gun": "Tommy Gun",
    "item.bloodmc.napalm_launcher": "Napalm Launcher",
    "item.bloodmc.tnt_bundle": "TNT Bundle",
    "item.bloodmc.proximity_detonator": "Proximity Detonator",
    "item.bloodmc.remote_detonator": "Remote Detonator",
    "item.bloodmc.aerosol_can": "Aerosol Can",
    "item.bloodmc.tesla_cannon": "Tesla Cannon",
    "item.bloodmc.life_leech": "Life Leech",
    "item.bloodmc.voodoo_doll": "Voodoo Doll",
    # Ammo
    "item.bloodmc.flare": "Flares",
    "item.bloodmc.shotgun_shell": "Shotgun Shells",
    "item.bloodmc.tommy_bullet": "Tommy Gun Bullets",
    "item.bloodmc.gasoline_can": "Gasoline Can",
    "item.bloodmc.aerosol_can_ammo": "Aerosol Canister",
    "item.bloodmc.tesla_charge": "Tesla Charge",
    "item.bloodmc.trapped_soul": "Trapped Soul",
    "item.bloodmc.voodoo_essence": "Voodoo Essence",
    "item.bloodmc.remote_tnt": "Remote TNT Charge",
    # Powerups
    "item.bloodmc.guns_akimbo": "Guns Akimbo",
    # Projectiles
    "item.bloodmc.proj_flare": "Flare Projectile",
    "item.bloodmc.proj_napalm": "Napalm Projectile",
    "item.bloodmc.proj_tesla": "Tesla Bolt",
    "item.bloodmc.proj_soul": "Cursed Soul",
    # Entities
    "entity.bloodmc.flare_projectile": "Flare",
    "entity.bloodmc.napalm_projectile": "Napalm Ball",
    "entity.bloodmc.tnt_bundle": "TNT Bundle",
    "entity.bloodmc.proximity_tnt": "Proximity Mine",
    "entity.bloodmc.remote_tnt": "Remote TNT",
    "entity.bloodmc.spray_flame": "Aerosol Flame",
    "entity.bloodmc.tesla_bolt": "Tesla Bolt",
    "entity.bloodmc.life_leech_orb": "Life Leech Orb",
    "entity.bloodmc.life_leech_turret": "Life Leech Sentry",
    # Subtitles
    "subtitles.bloodmc.pitchfork_stab": "Pitchfork stabs",
    "subtitles.bloodmc.flare_fire": "Flare pistol fires",
    "subtitles.bloodmc.shotgun_fire": "Sawed-Off fires",
    "subtitles.bloodmc.shotgun_alt": "Sawed-Off blasts both barrels",
    "subtitles.bloodmc.shotgun_reload": "Sawed-Off reloads",
    "subtitles.bloodmc.tommy_fire": "Tommy Gun fires",
    "subtitles.bloodmc.napalm_fire": "Napalm Launcher fires",
    "subtitles.bloodmc.napalm_explode": "Napalm explodes",
    "subtitles.bloodmc.tnt_toss": "TNT thrown",
    "subtitles.bloodmc.tnt_explode": "TNT explodes",
    "subtitles.bloodmc.tnt_explode_large": "Massive explosion",
    "subtitles.bloodmc.prox_arm": "Proximity mine arms",
    "subtitles.bloodmc.prox_det": "Proximity mine detonates",
    "subtitles.bloodmc.remote_fire": "Remote detonator clicks",
    "subtitles.bloodmc.spray_fire": "Aerosol Can ignites",
    "subtitles.bloodmc.tesla_fire": "Tesla Cannon zaps",
    "subtitles.bloodmc.tesla_alt": "Tesla Cannon discharges",
    "subtitles.bloodmc.life_leech_fire": "Life Leech fires",
    "subtitles.bloodmc.life_leech_alt": "Life Leech sentry placed",
    "subtitles.bloodmc.voodoo_stab": "Voodoo Doll stabbed",
    "subtitles.bloodmc.voodoo_chant": "Dark incantation",
    "subtitles.bloodmc.voodoo_laugh": "Maniacal laughter",
    "subtitles.bloodmc.powerup": "Guns Akimbo activated",
    "subtitles.bloodmc.tnt_fizzle": "TNT fuse fizzles out",
    "subtitles.bloodmc.tesla_shock": "Underwater electrocution",
}

RECIPES = {
    # --- WEAPONS ---
    "pitchfork": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["III", " I ", " S "],
        "key": {"I": "minecraft:iron_ingot", "S": "minecraft:stick"},
        "result": {"id": "bloodmc:pitchfork", "count": 1},
    },
    "flare_pistol": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["IIB", "  I", "  S"],
        "key": {"I": "minecraft:iron_ingot", "B": "minecraft:blaze_powder", "S": "minecraft:stick"},
        "result": {"id": "bloodmc:flare_pistol", "count": 1},
    },
    "sawed_off": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["II ", "IIS", "  W"],
        "key": {"I": "minecraft:iron_ingot", "S": "minecraft:flint_and_steel", "W": "#minecraft:planks"},
        "result": {"id": "bloodmc:sawed_off", "count": 1},
    },
    "tommy_gun": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["III", "IRD", "W W"],
        "key": {
            "I": "minecraft:iron_ingot",
            "R": "minecraft:redstone",
            "D": "minecraft:dispenser",
            "W": "#minecraft:planks",
        },
        "result": {"id": "bloodmc:tommy_gun", "count": 1},
    },
    "napalm_launcher": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["BIB", "IDI", "  I"],
        "key": {"B": "minecraft:blaze_rod", "I": "minecraft:iron_ingot", "D": "minecraft:fire_charge"},
        "result": {"id": "bloodmc:napalm_launcher", "count": 1},
    },
    "tnt_bundle": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" S ", "GTG", " P "],
        "key": {"S": "minecraft:string", "G": "minecraft:gunpowder", "T": "minecraft:tnt", "P": "minecraft:paper"},
        "result": {"id": "bloodmc:tnt_bundle", "count": 4},
    },
    "proximity_detonator": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" R ", "ITI", " P "],
        "key": {
            "R": "minecraft:redstone",
            "I": "minecraft:iron_ingot",
            "T": "minecraft:tnt",
            "P": "#bloodmc:pressure_plates",
        },
        "result": {"id": "bloodmc:proximity_detonator", "count": 2},
    },
    "remote_detonator": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" R ", "ICI", " B "],
        "key": {
            "R": "minecraft:redstone_torch",
            "I": "minecraft:iron_ingot",
            "C": "minecraft:copper_ingot",
            "B": "#minecraft:buttons",
        },
        "result": {"id": "bloodmc:remote_detonator", "count": 1},
    },
    "aerosol_can": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" F ", "IBI", " I "],
        "key": {"F": "minecraft:flint_and_steel", "I": "minecraft:iron_ingot", "B": "minecraft:blaze_powder"},
        "result": {"id": "bloodmc:aerosol_can", "count": 1},
    },
    "tesla_cannon": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["LCL", "CRC", "I I"],
        "key": {
            "L": "minecraft:lightning_rod",
            "C": "minecraft:copper_ingot",
            "R": "minecraft:redstone_block",
            "I": "minecraft:iron_ingot",
        },
        "result": {"id": "bloodmc:tesla_cannon", "count": 1},
    },
    "life_leech": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" G ", "SBS", " S "],
        "key": {"G": "minecraft:ghast_tear", "S": "#minecraft:soul_fire_base_blocks", "B": "minecraft:blaze_rod"},
        "result": {"id": "bloodmc:life_leech", "count": 1},
    },
    "voodoo_doll": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" L ", "LNL", " L "],
        "key": {"L": "minecraft:leather", "N": "minecraft:nether_wart"},
        "result": {"id": "bloodmc:voodoo_doll", "count": 1},
    },
    # --- AMMO ---
    "flare": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:paper", "minecraft:gunpowder", "minecraft:blaze_powder"],
        "result": {"id": "bloodmc:flare", "count": 8},
    },
    "shotgun_shell": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:iron_nugget", "minecraft:iron_nugget", "minecraft:gunpowder", "minecraft:paper"],
        "result": {"id": "bloodmc:shotgun_shell", "count": 8},
    },
    "tommy_bullet": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:copper_ingot", "minecraft:gunpowder"],
        "result": {"id": "bloodmc:tommy_bullet", "count": 16},
    },
    "gasoline_can": {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": [" I ", "IBI", " I "],
        "key": {"I": "minecraft:iron_nugget", "B": "minecraft:fire_charge"},
        "result": {"id": "bloodmc:gasoline_can", "count": 4},
    },
    "aerosol_can_ammo": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:iron_nugget", "minecraft:blaze_powder", "minecraft:gunpowder"],
        "result": {"id": "bloodmc:aerosol_can_ammo", "count": 12},
    },
    "tesla_charge": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:copper_ingot", "minecraft:redstone", "minecraft:redstone"],
        "result": {"id": "bloodmc:tesla_charge", "count": 16},
    },
    "trapped_soul": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["#minecraft:soul_fire_base_blocks", "minecraft:blaze_powder", "minecraft:glowstone_dust"],
        "result": {"id": "bloodmc:trapped_soul", "count": 12},
    },
    "voodoo_essence": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:rotten_flesh", "minecraft:redstone", "minecraft:spider_eye"],
        "result": {"id": "bloodmc:voodoo_essence", "count": 8},
    },
    "remote_tnt": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ["minecraft:tnt", "minecraft:redstone"],
        "result": {"id": "bloodmc:remote_tnt", "count": 2},
    },
    # --- POWERUPS ---
    "guns_akimbo": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["GIG", "BRB", "GIG"],
        "key": {
            "G": "minecraft:gold_ingot",
            "I": "minecraft:iron_ingot",
            "B": "minecraft:blaze_powder",
            "R": "minecraft:redstone_block",
        },
        "result": {"id": "bloodmc:guns_akimbo", "count": 1},
    },
}


def main():
    os.makedirs(os.path.join(ASSETS, "items"), exist_ok=True)
    os.makedirs(os.path.join(ASSETS, "models", "item"), exist_ok=True)
    os.makedirs(os.path.join(ASSETS, "lang"), exist_ok=True)
    os.makedirs(os.path.join(DATA, "recipe"), exist_ok=True)

    for item_id in ALL_ITEMS:
        # 26.3 client item definition
        with open(os.path.join(ASSETS, "items", f"{item_id}.json"), "w") as f:
            json.dump({"model": {"type": "minecraft:model", "model": f"bloodmc:item/{item_id}"}}, f, indent=2)
        # Item model
        with open(os.path.join(ASSETS, "models", "item", f"{item_id}.json"), "w") as f:
            json.dump({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"bloodmc:item/{item_id}"},
            }, f, indent=2)

    with open(os.path.join(ASSETS, "lang", "en_us.json"), "w") as f:
        json.dump(LANG, f, indent=2)

    for name, recipe in RECIPES.items():
        with open(os.path.join(DATA, "recipe", f"{name}.json"), "w") as f:
            json.dump(recipe, f, indent=2)

    print(f"Generated {len(ALL_ITEMS)} item models/definitions, en_us.json, and {len(RECIPES)} crafting recipes.")


if __name__ == "__main__":
    main()
