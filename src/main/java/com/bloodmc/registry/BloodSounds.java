package com.bloodmc.registry;

import com.bloodmc.BloodMC;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class BloodSounds {
	public static final SoundEvent PITCHFORK_STAB = register("pitchfork_stab");
	public static final SoundEvent PITCHFORK_HIT_STONE = register("pitchfork_hit_stone");
	public static final SoundEvent FLARE_FIRE = register("flare_fire");
	public static final SoundEvent SHOTGUN_FIRE = register("shotgun_fire");
	public static final SoundEvent SHOTGUN_ALT = register("shotgun_alt");
	public static final SoundEvent SHOTGUN_RELOAD = register("shotgun_reload");
	public static final SoundEvent SHOTGUN_COCK = register("shotgun_cock");
	public static final SoundEvent TOMMY_FIRE = register("tommy_fire");
	public static final SoundEvent TOMMY_COCK = register("tommy_cock");
	public static final SoundEvent NAPALM_FIRE = register("napalm_fire");
	public static final SoundEvent NAPALM_EXPLODE = register("napalm_explode");
	public static final SoundEvent TNT_FUSE = register("tnt_fuse");
	public static final SoundEvent TNT_TOSS = register("tnt_toss");
	public static final SoundEvent TNT_EXPLODE = register("tnt_explode");
	public static final SoundEvent TNT_EXPLODE_LARGE = register("tnt_explode_large");
	public static final SoundEvent PROX_ARM = register("prox_arm");
	public static final SoundEvent PROX_DET = register("prox_det");
	public static final SoundEvent REMOTE_FIRE = register("remote_fire");
	public static final SoundEvent SPRAY_FIRE = register("spray_fire");
	public static final SoundEvent SPRAY_CAN = register("spray_can");
	public static final SoundEvent TESLA_FIRE = register("tesla_fire");
	public static final SoundEvent TESLA_ALT = register("tesla_alt");
	public static final SoundEvent TESLA_HIT = register("tesla_hit");
	public static final SoundEvent LIFE_LEECH_FIRE = register("life_leech_fire");
	public static final SoundEvent LIFE_LEECH_ALT = register("life_leech_alt");
	public static final SoundEvent LIFE_LEECH_HIT = register("life_leech_hit");
	public static final SoundEvent VOODOO_STAB = register("voodoo_stab");
	public static final SoundEvent VOODOO_CHANT = register("voodoo_chant");
	public static final SoundEvent VOODOO_LAUGH = register("voodoo_laugh");
	public static final SoundEvent ZIP_LIGHT = register("zip_light");
	public static final SoundEvent POWERUP = register("powerup");
	public static final SoundEvent TNT_FIZZLE = register("tnt_fizzle");
	public static final SoundEvent TESLA_SHOCK = register("tesla_shock");
	public static final SoundEvent CALEB_KILL_VOICELINE = register("caleb_kill_voiceline");

	private BloodSounds() {}

	private static SoundEvent register(String name) {
		Identifier id = Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// Triggers static initialization
	}
}
