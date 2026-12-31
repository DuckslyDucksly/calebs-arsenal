package com.bloodmc;

import com.bloodmc.weapon.BloodWeaponType;
import com.bloodmc.weapon.VoodooStabType;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BloodAssetIntegrityTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/bloodmc");
	private static final Path DATA = Path.of("src/main/resources/data/bloodmc");

	@Test
	void everyWeaponTypeHasValidQavAnimationsAndExistingTilePngs() throws IOException {
		for (BloodWeaponType weapon : BloodWeaponType.values()) {
			verifyQav(weapon.getUpQav());
			verifyQav(weapon.getIdleQav());
			verifyQav(weapon.getFireQav());
			verifyQav(weapon.getAltQav());
			if (weapon.getReloadQav() != null) {
				verifyQav(weapon.getReloadQav());
			}
			if (weapon.supportsAkimbo()) {
				verifyQav(weapon.getAkimboUpQav());
				verifyQav(weapon.getAkimboIdleQav());
				verifyQav(weapon.getAkimboFireQav());
				verifyQav(weapon.getAkimboAltQav());
			}
		}
		// Sawed-Off second-barrel firing animation referenced directly in BloodWeaponItem
		verifyQav("shotf2");
		// All 4 Voodoo Doll stab animations (chest, shoulder, groin, eye critical)
		for (VoodooStabType stab : VoodooStabType.values()) {
			verifyQav(stab.getQavName());
		}
	}

	@Test
	void allExtractedQavFilesAreValidAndReferenceExistingTiles() throws IOException {
		try (var stream = Files.list(ASSETS.resolve("qav"))) {
			List<Path> qavFiles = stream.filter(p -> p.toString().endsWith(".json")).toList();
			assertTrue(qavFiles.size() >= 70, "Expected at least 70 QAV animations, found " + qavFiles.size());
			for (Path qavPath : qavFiles) {
				String name = qavPath.getFileName().toString().replace(".json", "");
				verifyQav(name);
			}
		}
	}

	private void verifyQav(String qavName) throws IOException {
		Path qavPath = ASSETS.resolve("qav").resolve(qavName + ".json");
		assertTrue(Files.exists(qavPath), "Missing QAV json: " + qavPath);
		JsonObject root = JsonParser.parseString(Files.readString(qavPath)).getAsJsonObject();
		int nFrames = root.get("nFrames").getAsInt();
		int tpf = root.get("ticksPerFrame").getAsInt();
		assertTrue(nFrames > 0, "QAV " + qavName + " has 0 frames");
		assertTrue(tpf > 0, "QAV " + qavName + " has non-positive ticksPerFrame");

		JsonArray frames = root.getAsJsonArray("frames");
		assertEquals(nFrames, frames.size(), "Frame array mismatch in " + qavName);
		for (JsonElement fe : frames) {
			for (JsonElement le : fe.getAsJsonObject().getAsJsonArray("layers")) {
				int pic = le.getAsJsonObject().get("pic").getAsInt();
				Path tilePng = ASSETS.resolve("textures/qav/tile_" + pic + ".png");
				assertTrue(Files.exists(tilePng) && Files.size(tilePng) > 0,
						"Missing QAV tile PNG " + tilePng + " referenced by " + qavName);
			}
		}
	}

	@Test
	void allSoundsInSoundsJsonExistAsNonEmptyOggFiles() throws IOException {
		Path soundsJson = ASSETS.resolve("sounds.json");
		assertTrue(Files.exists(soundsJson));
		JsonObject root = JsonParser.parseString(Files.readString(soundsJson)).getAsJsonObject();
		assertTrue(root.size() >= 25, "Expected at least 25 Blood sounds, found " + root.size());

		for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
			JsonArray sounds = entry.getValue().getAsJsonObject().getAsJsonArray("sounds");
			assertFalse(sounds.isEmpty());
			for (JsonElement se : sounds) {
				String soundId = se.getAsString().replace("bloodmc:", "");
				Path ogg = ASSETS.resolve("sounds/" + soundId + ".ogg");
				assertTrue(Files.exists(ogg) && Files.size(ogg) > 0, "Missing/empty OGG sound: " + ogg);
			}
		}

		assertTrue(root.has("caleb_kill_voiceline"), "Missing caleb_kill_voiceline in sounds.json");
		JsonArray calebLines = root.getAsJsonObject("caleb_kill_voiceline").getAsJsonArray("sounds");
		assertEquals(18, calebLines.size(), "Expected all 18 Caleb kill voicelines extracted");
	}

	@Test
	void allWeaponsAndAmmoHaveModelsTexturesAndRecipes() throws IOException {
		List<String> craftables = List.of(
				"pitchfork", "flare_pistol", "sawed_off", "tommy_gun",
				"napalm_launcher", "tnt_bundle", "proximity_detonator", "remote_detonator",
				"aerosol_can", "tesla_cannon", "life_leech", "voodoo_doll",
				"flare", "shotgun_shell", "tommy_bullet", "gasoline_can",
				"aerosol_can_ammo", "tesla_charge", "trapped_soul", "voodoo_essence", "remote_tnt",
				"guns_akimbo"
		);
		for (String id : craftables) {
			assertTrue(Files.exists(ASSETS.resolve("items/" + id + ".json")), "Missing client item def: " + id);
			assertTrue(Files.exists(ASSETS.resolve("models/item/" + id + ".json")), "Missing item model: " + id);
			assertTrue(Files.exists(ASSETS.resolve("textures/item/" + id + ".png")), "Missing item texture: " + id);

			Path recipePath = DATA.resolve("recipe/" + id + ".json");
			assertTrue(Files.exists(recipePath), "Missing crafting recipe: " + id);
			JsonObject recipe = JsonParser.parseString(Files.readString(recipePath)).getAsJsonObject();
			assertEquals("bloodmc:" + id, recipe.getAsJsonObject("result").get("id").getAsString());
		}

		assertTrue(Files.exists(DATA.resolve("tags/item/pressure_plates.json")), "Missing bloodmc:pressure_plates tag");
		JsonObject sawedOff = JsonParser.parseString(Files.readString(DATA.resolve("recipe/sawed_off.json"))).getAsJsonObject();
		assertEquals("#minecraft:planks", sawedOff.getAsJsonObject("key").get("W").getAsString());
		JsonObject tommyGun = JsonParser.parseString(Files.readString(DATA.resolve("recipe/tommy_gun.json"))).getAsJsonObject();
		assertEquals("#minecraft:planks", tommyGun.getAsJsonObject("key").get("W").getAsString());

		Path enchTagDir = Path.of("src/main/resources/data/minecraft/tags/item/enchantable");
		for (String tag : List.of("sharp_weapon.json", "melee_weapon.json", "weapon.json", "fire_aspect.json", "bow.json", "crossbow.json", "vanishing.json")) {
			assertTrue(Files.exists(enchTagDir.resolve(tag)), "Missing vanilla enchantable tag: " + tag);
		}
	}
}
