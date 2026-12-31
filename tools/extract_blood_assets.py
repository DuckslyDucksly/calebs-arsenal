#!/usr/bin/env python3
"""
Extracts authentic BLOOD (1997) assets from a user's Blood installation
into Caleb's Arsenal's Minecraft resource directories:
  - 2D QAV weapon viewmodel animations (JSON + PNG tile sprites)
  - Weapon, ammo, and projectile item sprites (square-padded RGBA PNGs)
  - Weapon, explosion, and impact audio effects (OGG Vorbis + sounds.json)
"""
import argparse
import json
import os
import struct
import subprocess
import sys
from PIL import Image

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES_DIR = os.path.join(REPO_ROOT, "src", "main", "resources", "assets", "bloodmc")


def resolve_blood_file(blood_dir, filename):
    direct = os.path.join(blood_dir, filename)
    if os.path.isfile(direct):
        return direct
    target = filename.lower()
    for entry in os.listdir(blood_dir):
        if entry.lower() == target:
            return os.path.join(blood_dir, entry)
    return direct

# QAV animations to extract for all 12 Blood weapons
QAV_NAMES = [
    # Pitchfork
    "FORKUP", "FORKIDLE", "PFORK", "FORKDOWN",
    # Flare Pistol
    "FLARUP", "FLARIDLE", "FLARFIR2", "FLARDOWN",
    "FLAR2UP", "FLAR2I", "FLAR2F", "FLAR2FIR", "FLAR2DWN",
    # Sawed-Off Shotgun
    "SHOTUP", "SHOTI3", "SHOTI2", "SHOTI1", "SHOTF1", "SHOTF2", "SHOTF3", "SHOTL1", "SHOTDOWN",
    "2SHOTUP", "2SHOTI", "2SHOTFIR", "2SHOTF2", "2SHOTDWN",
    # Tommy Gun
    "TOMUP", "TOMIDLE", "TOMFIRE", "TOMSPRED", "TOMDOWN",
    "2TOMUP", "2TOMIDLE", "2TOMFIRE", "2TOMALT", "2TOMDOWN",
    # Napalm Launcher
    "NAPUP", "NAPIDLE", "NAPFIRE", "NAPDOWN",
    "2NAPUP", "2NAPIDLE", "2NAPFIRE", "2NAPFIR2", "2NAPDOWN",
    # TNT Bundle
    "BUNUP", "BUNIDLE", "BUNFUSE", "BUNTHRO", "BUNDROP", "BUNDOWN",
    # Proximity Detonator
    "PROXUP", "PROXIDLE", "PROXTHRO", "PROXDROP", "PROXDOWN",
    # Remote Detonator
    "REMUP1", "REMIDLE1", "REMIDLE2", "REMTHRO", "REMDROP", "REMFIRE", "REMDOWN1",
    # Aerosol Can
    "CANPREF", "CANIDLE", "CANFIRE", "CANFIRE2", "CANTHRO", "CANDROP", "CANDOWN",
    # Tesla Cannon
    "SGUNUP", "SGUNIDL1", "SGUNFIR1", "SGUNFIR4", "SGUNPRE", "SGUNPOST", "SGUNDOWN",
    "2SGUNUP", "2SGUNIDL", "2SGUNFIR", "2SGUNALT", "2SGUNPRE", "2SGUNPST", "2SGUNDWN",
    # Life Leech
    "STAFUP", "STAFIDL1", "STAFIRE1", "STAFIRE4", "STAFPRE", "STAFPOST", "STAFDOWN",
    # Voodoo Doll
    "VDUP", "VDIDLE1", "VDIDLE2", "VDFIRE1", "VDFIRE2", "VDFIRE3", "VDFIRE4", "VDSPEL1", "VDDOWN",
]

# Item texture mapping -> Blood ART tile picnum
ITEM_TILES = {
    # Weapons
    "pitchfork": 3222,
    "flare_pistol": 524,
    "sawed_off": 559,
    "tommy_gun": 558,
    "napalm_launcher": 526,
    "tnt_bundle": 589,
    "proximity_detonator": 811,
    "remote_detonator": 3463,
    "aerosol_can": 618,
    "tesla_cannon": 539,
    "life_leech": 800,
    "voodoo_doll": 525,
    # Ammo
    "flare": 816,
    "shotgun_shell": 812,
    "tommy_bullet": 817,
    "gasoline_can": 801,
    "aerosol_can_ammo": 3470,
    "tesla_charge": 548,
    "trapped_soul": 820,
    "voodoo_essence": 825,
    "remote_tnt": 810,
    # Powerups
    "guns_akimbo": 829,
    # Projectile visuals (for ThrownItemRenderer)
    "proj_flare": 2424,
    "proj_napalm": 2406,
    "proj_tesla": 2130,
    "proj_soul": 2446,
}

# Sound mapping: mod sound name -> Blood sounds.rff SFX ID
SOUND_SFX_IDS = {
    "pitchfork_stab": 503,       # PFLESH
    "pitchfork_hit_stone": 500,  # PSTONE
    "flare_fire": 420,           # FLAREF
    "shotgun_fire": 411,         # SHOTFIRE
    "shotgun_alt": 412,          # SHOTFIR2
    "shotgun_reload": 413,       # SHOTLOAD
    "shotgun_cock": 410,         # SHOTCOCK
    "tommy_fire": 431,           # _TOM
    "tommy_cock": 430,           # TOMCOCK
    "napalm_fire": 480,          # BLASTER
    "napalm_explode": 320,       # NAPLMEX2
    "tnt_fuse": 450,             # TNTFUSE
    "tnt_toss": 455,             # TNTTOSS
    "tnt_explode": 306,          # EXPLODFS
    "tnt_explode_large": 308,    # EXPLODFL
    "prox_arm": 451,             # PROXARM
    "prox_det": 452,             # PROXDET
    "remote_fire": 453,          # REMFIRE
    "spray_fire": 441,           # SPRAYFIR
    "spray_can": 440,            # SPRAYCAN
    "tesla_fire": 470,           # TESSNGFR
    "tesla_alt": 471,            # TESALTFR
    "tesla_hit": 518,            # TESSNGHT
    "life_leech_fire": 490,      # LLSNGFR3
    "life_leech_alt": 491,       # LLALTFR2
    "life_leech_hit": 521,       # LLSNGHT2
    "voodoo_stab": 460,          # VOOSTAB
    "voodoo_chant": 461,         # VOOCHANT
    "voodoo_laugh": 463,         # VOOLAUGH
    "zip_light": 402,            # ZIPLIGHT
    "powerup": 776,              # POWERUP (Guns Akimbo activation)
    "tnt_fizzle": 352,           # SIZZLE (TNT bundle fizzling in water)
    "tesla_shock": 520,          # ELECDAM2 (Tesla Cannon underwater electrocution)
}

# Authentic Caleb kill taunt & one-liner SFX IDs from Blood (sounds.rff)
CALEB_KILL_SFX_IDS = [
    734, 735, 736, 737, 738, 739, 740, 741,  # PLAY1109..PLAY1116
    4400, 4401, 4402, 4403, 4404, 4405, 4406, 4407, 4408, 4409,  # TAUNT0..TAUNT9
]


def read_rff(path):
    with open(path, "rb") as f:
        data = f.read()
    sig, ver, pad, dir_off, num_entries = struct.unpack_from("<4sHHII", data, 0)
    if sig != b"RFF\x1a":
        raise ValueError(f"Invalid RFF signature in {path}: {sig}")
    raw_dir = bytearray(data[dir_off : dir_off + num_entries * 48])
    if ver >= 0x0301:
        k0 = dir_off & 0xFF
        for i in range(len(raw_dir)):
            raw_dir[i] ^= (k0 + (i >> 1)) & 0xFF
    entries = []
    for i in range(num_entries):
        off = i * 48
        e_off, e_size = struct.unpack_from("<II", raw_dir, off + 16)
        flags = raw_dir[off + 32]
        etype = raw_dir[off + 33 : off + 36].decode("ascii", errors="replace").rstrip("\x00")
        ename = raw_dir[off + 36 : off + 44].decode("ascii", errors="replace").rstrip("\x00")
        rid, = struct.unpack_from("<I", raw_dir, off + 44)
        entries.append((ename, etype, rid, e_off, e_size, flags))
    return data, entries


def extract_rff_entry(data, entry):
    _, _, _, off, size, flags = entry
    buf = bytearray(data[off : off + size])
    if flags & 0x10:
        for i in range(min(256, len(buf))):
            buf[i] ^= (i >> 1) & 0xFF
    return bytes(buf)


def load_all_art_tiles(blood_dir):
    """Returns dict: picnum -> (width, height, xcenter, ycenter, raw_column_major_bytes)."""
    tiles = {}
    for fn in sorted(os.listdir(blood_dir)):
        if fn.lower().startswith("tiles") and fn.lower().endswith(".art"):
            with open(os.path.join(blood_dir, fn), "rb") as f:
                d = f.read()
            ver, _numtiles, start, end = struct.unpack_from("<IIII", d, 0)
            cnt = end - start + 1
            sx = struct.unpack_from(f"<{cnt}H", d, 16)
            sy = struct.unpack_from(f"<{cnt}H", d, 16 + 2 * cnt)
            picanm = struct.unpack_from(f"<{cnt}I", d, 16 + 4 * cnt)
            pix_off = 16 + 8 * cnt
            for i in range(cnt):
                w, h = sx[i], sy[i]
                size = w * h
                if w > 0 and h > 0:
                    anm = picanm[i]
                    xc = struct.unpack("b", bytes([(anm >> 8) & 0xFF]))[0]
                    yc = struct.unpack("b", bytes([(anm >> 16) & 0xFF]))[0]
                    tiles[start + i] = (w, h, xc, yc, d[pix_off : pix_off + size])
                pix_off += size
    return tiles


def tile_to_image(tile_tuple, palette):
    w, h, xc, yc, pixels = tile_tuple
    img = Image.new("RGBA", (w, h))
    out = img.load()
    for x in range(w):
        col_off = x * h
        for y in range(h):
            idx = pixels[col_off + y]
            if idx == 255:
                out[x, y] = (0, 0, 0, 0)
            else:
                r = palette[idx * 3]
                g = palette[idx * 3 + 1]
                b = palette[idx * 3 + 2]
                out[x, y] = (r, g, b, 255)
    return img


def make_square_icon(img, min_size=16):
    w, h = img.size
    side = max(w, h, min_size)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(img, ((side - w) // 2, (side - h) // 2))
    return canvas


def main():
    parser = argparse.ArgumentParser(
        description="Extract BLOOD (1997) QAV animations, sprites, and sounds for Caleb's Arsenal."
    )
    parser.add_argument(
        "blood_dir",
        nargs="?",
        default=os.environ.get("BLOOD_DIR"),
        help="Path to your BLOOD installation directory (or set BLOOD_DIR env var).",
    )
    args = parser.parse_args()
    if not args.blood_dir:
        parser.error("Provide the path to your BLOOD directory or set BLOOD_DIR.")

    blood_dir = os.path.abspath(args.blood_dir)
    blood_rff = resolve_blood_file(blood_dir, "BLOOD.RFF")
    sounds_rff = resolve_blood_file(blood_dir, "sounds.rff")
    if not os.path.isfile(blood_rff):
        sys.exit(f"ERROR: Could not find BLOOD.RFF in '{blood_dir}'.")

    os.makedirs(os.path.join(RES_DIR, "qav"), exist_ok=True)
    os.makedirs(os.path.join(RES_DIR, "textures", "qav"), exist_ok=True)
    os.makedirs(os.path.join(RES_DIR, "textures", "item"), exist_ok=True)
    os.makedirs(os.path.join(RES_DIR, "sounds"), exist_ok=True)

    print("Reading BLOOD.RFF...")
    b_data, b_entries = read_rff(blood_rff)
    pal_entry = [e for e in b_entries if e[1] == "PAL" and e[0] == "BLOOD"][0]
    palette = extract_rff_entry(b_data, pal_entry)

    print("Loading ART tiles...")
    tiles = load_all_art_tiles(blood_dir)
    print(f"Loaded {len(tiles)} ART tiles.")

    # 1. Extract QAV animations and collect referenced picnums
    qav_map = {e[0]: e for e in b_entries if e[1] == "QAV"}
    needed_qav_tiles = set()
    extracted_qavs = 0

    for qname in QAV_NAMES:
        if qname not in qav_map:
            print(f"WARNING: QAV {qname} not found in BLOOD.RFF")
            continue
        qd = extract_rff_entry(b_data, qav_map[qname])
        sig, ver, pad, nframes, tpf, dur, ox, oy = struct.unpack_from("<4sHHiiiii", qd, 0)
        frames = []
        for f in range(nframes):
            foff = 36 + f * 204
            cb, snd, pri = struct.unpack_from("<iii", qd, foff)
            layers = []
            for t in range(8):
                toff = foff + 12 + t * 24
                pic, x, y, z, stat, shade, pal, ang = struct.unpack_from("<iiiiibBH", qd, toff)
                if pic > 0 and pic in tiles:
                    tw, th, xc, yc, _ = tiles[pic]
                    needed_qav_tiles.add(pic)
                    layers.append({
                        "pic": pic,
                        "x": x,
                        "y": y,
                        "z": z,
                        "stat": stat,
                        "shade": shade,
                        "w": tw,
                        "h": th,
                        "xc": xc,
                        "yc": yc,
                    })
            frames.append({
                "cb": cb,
                "snd": snd,
                "layers": layers,
            })
        qav_json = {
            "name": qname.lower(),
            "nFrames": nframes,
            "ticksPerFrame": tpf,
            "duration": dur,
            "originX": ox,
            "originY": oy,
            "frames": frames,
        }
        out_path = os.path.join(RES_DIR, "qav", f"{qname.lower()}.json")
        with open(out_path, "w") as fp:
            json.dump(qav_json, fp, separators=(",", ":"))
        extracted_qavs += 1

    print(f"Extracted {extracted_qavs} QAV animations referencing {len(needed_qav_tiles)} unique ART tiles.")

    # Export all QAV tile PNGs
    for pic in sorted(needed_qav_tiles):
        img = tile_to_image(tiles[pic], palette)
        img.save(os.path.join(RES_DIR, "textures", "qav", f"tile_{pic}.png"))
    print(f"Exported {len(needed_qav_tiles)} QAV tile PNGs.")

    # 2. Export item & projectile textures (square-padded)
    for item_name, pic in ITEM_TILES.items():
        if pic not in tiles:
            print(f"WARNING: Item tile {pic} for {item_name} not found!")
            continue
        img = tile_to_image(tiles[pic], palette)
        icon = make_square_icon(img)
        icon.save(os.path.join(RES_DIR, "textures", "item", f"{item_name}.png"))

    # Mod icon from Voodoo Doll or Pitchfork
    icon_img = make_square_icon(tile_to_image(tiles[535], palette), 64).resize((64, 64), Image.NEAREST)
    icon_img.save(os.path.join(RES_DIR, "icon.png"))
    print(f"Exported {len(ITEM_TILES)} item textures + mod icon.")

    # 3. Extract sounds from sounds.rff -> OGG via ffmpeg
    print("Reading sounds.rff...")
    s_data, s_entries = read_rff(sounds_rff)
    sfx_by_id = {e[2]: e for e in s_entries if e[1] == "SFX"}
    raw_by_name = {e[0].lower(): e for e in s_entries if e[1] == "RAW"}

    sounds_json = {}
    extracted_sounds = 0
    for sound_name, sfx_id in SOUND_SFX_IDS.items():
        if sfx_id not in sfx_by_id:
            print(f"WARNING: SFX ID {sfx_id} ({sound_name}) not found")
            continue
        sd = extract_rff_entry(s_data, sfx_by_id[sfx_id])
        rv, pitch, pr, fmt, ls = struct.unpack_from("<iiiii", sd, 0)
        raw_name = sd[20:].split(b"\x00")[0].decode("ascii", errors="replace").lower()
        if raw_name not in raw_by_name:
            print(f"WARNING: RAW '{raw_name}' for {sound_name} not found")
            continue
        raw_bytes = extract_rff_entry(s_data, raw_by_name[raw_name])
        sample_rate = 22050 if fmt == 5 else 11025
        ogg_path = os.path.join(RES_DIR, "sounds", f"{sound_name}.ogg")
        proc = subprocess.run(
            [
                "ffmpeg", "-y", "-loglevel", "error",
                "-f", "u8", "-ar", str(sample_rate), "-ac", "1",
                "-i", "pipe:0",
                "-c:a", "libvorbis", "-q:a", "4",
                ogg_path,
            ],
            input=raw_bytes,
            capture_output=True,
        )
        if proc.returncode != 0:
            print(f"ERROR converting {sound_name}: {proc.stderr.decode()}")
            continue
        sounds_json[sound_name] = {
            "subtitle": f"subtitles.bloodmc.{sound_name}",
            "sounds": [f"bloodmc:{sound_name}"],
        }
        extracted_sounds += 1

    # Extract Caleb kill voicelines as a randomized sound pool under "caleb_kill_voiceline"
    caleb_variants = []
    for idx, sfx_id in enumerate(CALEB_KILL_SFX_IDS, start=1):
        if sfx_id not in sfx_by_id:
            print(f"WARNING: Caleb SFX ID {sfx_id} not found")
            continue
        sd = extract_rff_entry(s_data, sfx_by_id[sfx_id])
        rv, pitch, pr, fmt, ls = struct.unpack_from("<iiiii", sd, 0)
        raw_name = sd[20:].split(b"\x00")[0].decode("ascii", errors="replace").lower()
        if raw_name not in raw_by_name:
            print(f"WARNING: RAW '{raw_name}' for Caleb SFX {sfx_id} not found")
            continue
        raw_bytes = extract_rff_entry(s_data, raw_by_name[raw_name])
        sample_rate = 22050 if fmt == 5 else 11025
        variant_name = f"caleb_kill_{idx:02d}"
        ogg_path = os.path.join(RES_DIR, "sounds", f"{variant_name}.ogg")
        proc = subprocess.run(
            [
                "ffmpeg", "-y", "-loglevel", "error",
                "-f", "u8", "-ar", str(sample_rate), "-ac", "1",
                "-i", "pipe:0",
                "-c:a", "libvorbis", "-q:a", "4",
                ogg_path,
            ],
            input=raw_bytes,
            capture_output=True,
        )
        if proc.returncode != 0:
            print(f"ERROR converting {variant_name}: {proc.stderr.decode()}")
            continue
        caleb_variants.append(f"bloodmc:{variant_name}")
        extracted_sounds += 1

    if caleb_variants:
        sounds_json["caleb_kill_voiceline"] = {
            "subtitle": "subtitles.bloodmc.caleb_kill_voiceline",
            "sounds": caleb_variants,
        }

    with open(os.path.join(RES_DIR, "sounds.json"), "w") as fp:
        json.dump(sounds_json, fp, indent=2)
    print(f"Extracted {extracted_sounds} authentic Blood sounds + sounds.json.")


if __name__ == "__main__":
    main()
