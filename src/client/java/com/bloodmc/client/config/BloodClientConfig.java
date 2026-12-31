package com.bloodmc.client.config;

import com.bloodmc.BloodMC;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Client-side configuration for BloodMC (separate weapon & voiceline volume multipliers 0% - 200%,
 * plus optional Caleb kill voicelines toggle).
 */
public final class BloodClientConfig {
	public static final long KILL_VOICELINE_COOLDOWN_NANOS = 4_500_000_000L;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("bloodmc-client.json");

	private static float weaponVolume = 1.0f;
	private static float voicelineVolume = 1.0f;
	private static boolean killVoicelinesEnabled = true;
	private static boolean dynamicLightsEnabled = true;

	private BloodClientConfig() {}

	public static float getWeaponVolume() {
		return weaponVolume;
	}

	public static void setWeaponVolume(float newVolume) {
		weaponVolume = Math.clamp(newVolume, 0.0f, 2.0f);
	}

	public static int getWeaponVolumePercent() {
		return Math.round(weaponVolume * 100.0f);
	}

	public static void setWeaponVolumePercent(int percent) {
		setWeaponVolume(Math.clamp(percent, 0, 200) / 100.0f);
	}

	public static float getVoicelineVolume() {
		return voicelineVolume;
	}

	public static void setVoicelineVolume(float newVolume) {
		voicelineVolume = Math.clamp(newVolume, 0.0f, 2.0f);
	}

	public static int getVoicelineVolumePercent() {
		return Math.round(voicelineVolume * 100.0f);
	}

	public static void setVoicelineVolumePercent(int percent) {
		setVoicelineVolume(Math.clamp(percent, 0, 200) / 100.0f);
	}

	public static float getVolumeForSound(Identifier id) {
		if (id != null && "caleb_kill_voiceline".equals(id.getPath())) {
			return voicelineVolume;
		}
		return weaponVolume;
	}

	public static boolean isKillVoicelinesEnabled() {
		return killVoicelinesEnabled;
	}

	public static void setKillVoicelinesEnabled(boolean enabled) {
		killVoicelinesEnabled = enabled;
	}

	public static boolean isDynamicLightsEnabled() {
		return dynamicLightsEnabled;
	}

	public static void setDynamicLightsEnabled(boolean enabled) {
		dynamicLightsEnabled = enabled;
	}

	public static boolean shouldPlayKillVoiceline(boolean enabled, long lastPlayedNanos, long nowNanos) {
		if (!enabled) {
			return false;
		}
		return lastPlayedNanos == 0L || (nowNanos - lastPlayedNanos) >= KILL_VOICELINE_COOLDOWN_NANOS;
	}

	public static void load() {
		if (!Files.exists(CONFIG_PATH)) {
			save();
			return;
		}
		try {
			String raw = Files.readString(CONFIG_PATH);
			JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
			if (obj.has("weaponVolume")) {
				setWeaponVolume(obj.get("weaponVolume").getAsFloat());
			} else if (obj.has("volume")) {
				setWeaponVolume(obj.get("volume").getAsFloat());
			}
			if (obj.has("voicelineVolume")) {
				setVoicelineVolume(obj.get("voicelineVolume").getAsFloat());
			}
			if (obj.has("killVoicelinesEnabled")) {
				killVoicelinesEnabled = obj.get("killVoicelinesEnabled").getAsBoolean();
			}
			if (obj.has("dynamicLightsEnabled")) {
				dynamicLightsEnabled = obj.get("dynamicLightsEnabled").getAsBoolean();
			}
		} catch (Exception e) {
			BloodMC.LOGGER.warn("Failed to read BloodMC client config, using defaults", e);
		}
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			JsonObject obj = new JsonObject();
			obj.addProperty("weaponVolume", weaponVolume);
			obj.addProperty("voicelineVolume", voicelineVolume);
			obj.addProperty("killVoicelinesEnabled", killVoicelinesEnabled);
			obj.addProperty("dynamicLightsEnabled", dynamicLightsEnabled);
			Files.writeString(CONFIG_PATH, GSON.toJson(obj));
		} catch (IOException e) {
			BloodMC.LOGGER.warn("Failed to save BloodMC client config", e);
		}
	}
}
