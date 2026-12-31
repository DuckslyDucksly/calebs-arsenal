package com.bloodmc;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import com.bloodmc.weapon.BloodWeaponType;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BloodRegistryTest {
	@BeforeAll
	static void initRegistries() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		BloodSounds.init();
		BloodGameRules.init();
		BloodItems.init();
		BloodEntities.init();
	}

	@Test
	void allTwelveWeaponsRegisteredAndMappedToAmmo() {
		assertEquals(12, BloodWeaponType.values().length);
		for (BloodWeaponType type : BloodWeaponType.values()) {
			Identifier id = Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, type.getId());
			assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Weapon not registered: " + id);
			if (type == BloodWeaponType.PITCHFORK) {
				assertNull(type.getAmmoItem());
			} else {
				assertNotNull(type.getAmmoItem(), "Weapon missing ammo item: " + type);
			}
		}
	}

	@Test
	void griefingGameruleDefaultsToFalse() {
		assertNotNull(BloodGameRules.BLOOD_WEAPONS_GRIEFING);
		assertEquals(Boolean.FALSE, BloodGameRules.BLOOD_WEAPONS_GRIEFING.defaultValue());
	}

	@Test
	void lifeLeechAltFireRequiresAmmoInSurvival() {
		assertTrue(BloodWeaponType.LIFE_LEECH.getAltAmmoCost() > 0,
				"Life Leech turret alt-fire must consume ammo in Survival to prevent infinite turret spam");
	}

	@Test
	void allEntitiesRegistered() {
		assertNotNull(BloodEntities.FLARE_PROJECTILE);
		assertNotNull(BloodEntities.NAPALM_PROJECTILE);
		assertNotNull(BloodEntities.TNT_BUNDLE);
		assertNotNull(BloodEntities.PROXIMITY_TNT);
		assertNotNull(BloodEntities.REMOTE_TNT);
		assertNotNull(BloodEntities.SPRAY_FLAME);
		assertNotNull(BloodEntities.TESLA_BOLT);
		assertNotNull(BloodEntities.LIFE_LEECH_ORB);
		assertNotNull(BloodEntities.LIFE_LEECH_TURRET);
	}

	@Test
	void gunsAkimboItemAndNewSoundsRegistered() {
		assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "guns_akimbo")));
		assertNotNull(BloodItems.GUNS_AKIMBO);
		assertNotNull(BloodSounds.POWERUP);
		assertNotNull(BloodSounds.TNT_FIZZLE);
		assertNotNull(BloodSounds.TESLA_SHOCK);
		assertNotNull(BloodSounds.CALEB_KILL_VOICELINE);
	}

	@Test
	void exactFiveAuthenticBloodWeaponsSupportAkimbo() {
		var akimboWeapons = java.util.Arrays.stream(BloodWeaponType.values())
				.filter(BloodWeaponType::supportsAkimbo)
				.toList();
		assertEquals(
				java.util.List.of(
						BloodWeaponType.FLARE_PISTOL,
						BloodWeaponType.SAWED_OFF,
						BloodWeaponType.TOMMY_GUN,
						BloodWeaponType.NAPALM_LAUNCHER,
						BloodWeaponType.TESLA_CANNON
				),
				akimboWeapons
		);
	}
}
