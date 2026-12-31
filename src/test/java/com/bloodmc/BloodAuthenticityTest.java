package com.bloodmc;

import com.bloodmc.weapon.BloodEnchantmentHelper;
import com.bloodmc.weapon.BloodWeaponItem;
import com.bloodmc.weapon.BloodWeaponType;
import com.bloodmc.weapon.GunsAkimboState;
import com.bloodmc.weapon.QavPlaybackState;
import com.bloodmc.weapon.VoodooStabType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BloodAuthenticityTest {
	@AfterEach
	void tearDown() {
		GunsAkimboState.clearAll();
	}

	// --- Guns Akimbo State ---

	@Test
	void gunsAkimboActivatesForThirtySecondsAndExpiresExactlyOnLastTick() {
		UUID playerId = UUID.randomUUID();
		assertFalse(GunsAkimboState.isActive(playerId));
		assertEquals(0, GunsAkimboState.getRemainingTicks(playerId));

		int granted = GunsAkimboState.activate(playerId);
		assertEquals(600, granted);
		assertTrue(GunsAkimboState.isActive(playerId));

		for (int i = 0; i < 599; i++) {
			assertFalse(GunsAkimboState.tickPlayer(playerId), "Should not expire early at tick " + i);
			assertTrue(GunsAkimboState.isActive(playerId));
		}
		assertEquals(1, GunsAkimboState.getRemainingTicks(playerId));

		assertTrue(GunsAkimboState.tickPlayer(playerId), "Should expire on 600th tick");
		assertFalse(GunsAkimboState.isActive(playerId));
		assertEquals(0, GunsAkimboState.getRemainingTicks(playerId));
		assertFalse(GunsAkimboState.tickPlayer(playerId), "Ticking inactive player returns false");
	}

	@Test
	void gunsAkimboRefreshAndClearBehavior() {
		UUID playerId = UUID.randomUUID();
		GunsAkimboState.activate(playerId, 100);
		assertEquals(100, GunsAkimboState.getRemainingTicks(playerId));

		// Re-activating refreshes back to full 30 seconds
		GunsAkimboState.activate(playerId);
		assertEquals(GunsAkimboState.DURATION_TICKS, GunsAkimboState.getRemainingTicks(playerId));

		// Clear removes immediately
		GunsAkimboState.clear(playerId);
		assertFalse(GunsAkimboState.isActive(playerId));

		// Zero/negative duration does not activate
		assertEquals(0, GunsAkimboState.activate(playerId, -5));
		assertFalse(GunsAkimboState.isActive(playerId));
	}

	// --- Voodoo Doll 4-Point Stab + Eye-Stab Critical ---

	@Test
	void voodooDollHasFourDistinctStabPointsWithEyeCriticalHighestDamage() {
		VoodooStabType[] stabs = VoodooStabType.values();
		assertEquals(4, stabs.length);

		Set<String> qavs = new HashSet<>();
		Set<Float> damages = new HashSet<>();
		int criticalCount = 0;
		for (VoodooStabType stab : stabs) {
			qavs.add(stab.getQavName());
			damages.add(stab.getDamage());
			if (stab.isCritical()) {
				criticalCount++;
				assertEquals(VoodooStabType.EYE, stab);
			}
		}
		assertEquals(Set.of("vdfire1", "vdfire2", "vdfire3", "vdfire4"), qavs);
		assertEquals(4, damages.size(), "Each Voodoo stab point should deal distinct scaled damage");
		assertEquals(1, criticalCount, "Only the eye stab should be marked critical");

		float eyeDamage = VoodooStabType.EYE.getDamage();
		for (VoodooStabType stab : stabs) {
			if (stab != VoodooStabType.EYE) {
				assertTrue(eyeDamage > stab.getDamage(),
						"Eye stab (" + eyeDamage + ") must exceed " + stab + " (" + stab.getDamage() + ")");
			}
		}
	}

	@Test
	void voodooDollRandomSelectionCoversAllFourStabs() {
		RandomSource rng = RandomSource.create(2026);
		EnumSet<VoodooStabType> seen = EnumSet.noneOf(VoodooStabType.class);
		for (int i = 0; i < 100; i++) {
			seen.add(VoodooStabType.selectRandom(rng));
		}
		assertEquals(EnumSet.allOf(VoodooStabType.class), seen);
	}

	// --- QAV Chaining (Sawed-Off Reload shotl1) & Akimbo Switching ---

	@Test
	void sawedOffChainsReloadAnimationAfterSecondOrBothBarrels() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;

		// Equip Sawed-Off -> shotup -> shoti3
		state.onWeaponHeld(BloodWeaponType.SAWED_OFF, t);
		assertEquals("shotup", state.getActiveQavName());
		assertFalse(state.isLooping());

		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("shoti3", state.getActiveQavName());
		assertTrue(state.isLooping());

		// Fire 2nd barrel (shotf2) chaining into reload (shotl1)
		state.playOneShot("shotf2", 8.0f, "shotl1", t);
		assertEquals("shotf2", state.getActiveQavName());
		assertEquals("shotl1", state.getQueuedQavName());
		assertFalse(state.isLooping());

		// Halfway through shotf2: still playing shotf2
		t += 200_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("shotf2", state.getActiveQavName());

		// Finish shotf2 -> smoothly chains into shotl1
		t += 400_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("shotl1", state.getActiveQavName());
		assertNull(state.getQueuedQavName());
		assertFalse(state.isLooping());

		// Finish shotl1 -> returns to idle shoti3
		t += 1_000_000_000L;
		state.advanceIfFinished(0.8f, t);
		assertEquals("shoti3", state.getActiveQavName());
		assertTrue(state.isLooping());
	}

	@Test
	void switchingWeaponClearsQueuedReloadAnimation() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;
		state.onWeaponHeld(BloodWeaponType.SAWED_OFF, t);
		state.playOneShot("shotf3", 14.0f, "shotl1", t);
		assertEquals("shotl1", state.getQueuedQavName());

		t += 100_000_000L;
		state.onWeaponHeld(BloodWeaponType.PITCHFORK, t);
		assertEquals("forkup", state.getActiveQavName());
		assertNull(state.getQueuedQavName());
	}

	@Test
	void akimboSwitchesViewmodelQavsAndRevertsOnExpiration() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;

		state.onWeaponHeld(BloodWeaponType.SAWED_OFF, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("shoti3", state.getActiveQavName());

		// Activate Akimbo for 2 ticks -> immediately pulls up 2shotup
		state.setAkimboRemainingTicks(2, t);
		assertTrue(state.isAkimboActive());
		assertEquals("2shotup", state.getActiveQavName());

		// Finish 2shotup -> idles in 2shoti
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("2shoti", state.getActiveQavName());
		assertTrue(state.isLooping());

		// Tick 1: still Akimbo
		state.tickAkimbo(t);
		assertTrue(state.isAkimboActive());
		assertEquals("2shoti", state.getActiveQavName());

		// Tick 2: expires -> transitions back to single-wield shotup -> shoti3
		t += 50_000_000L;
		state.tickAkimbo(t);
		assertFalse(state.isAkimboActive());
		assertEquals("shotup", state.getActiveQavName());

		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("shoti3", state.getActiveQavName());
		assertTrue(state.isLooping());
	}

	@Test
	void akimboDoesNotDisruptNonAkimboWeapons() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;
		state.onWeaponHeld(BloodWeaponType.VOODOO_DOLL, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("vdidle1", state.getActiveQavName());

		state.setAkimboRemainingTicks(600, t);
		assertTrue(state.isAkimboActive());
		assertEquals("vdidle1", state.getActiveQavName());
	}

	// --- Sawed-Off Chamber & Akimbo Transition Logic ---

	@Test
	void sawedOffSingleWieldChainsReloadOnSecondBarrelAndAltFire() {
		UUID playerId = UUID.randomUUID();
		try {
			// 1st barrel -> shotf1, no reload
			var first = BloodWeaponItem.resolveSawedOffShot(playerId, false, false, false);
			assertEquals("shotf1", first.animQav());
			assertEquals("", first.nextQav());
			assertFalse(first.playReloadSound());

			// 2nd barrel -> shotf2 chaining into shotl1
			var second = BloodWeaponItem.resolveSawedOffShot(playerId, false, false, false);
			assertEquals("shotf2", second.animQav());
			assertEquals("shotl1", second.nextQav());
			assertTrue(second.playReloadSound());

			// Alt fire (both barrels) -> shotf3 chaining into shotl1
			var alt = BloodWeaponItem.resolveSawedOffShot(playerId, true, false, false);
			assertEquals("shotf3", alt.animQav());
			assertEquals("shotl1", alt.nextQav());
			assertTrue(alt.playReloadSound());
		} finally {
			BloodWeaponItem.clearPlayerState(playerId);
		}
	}

	@Test
	void sawedOffAkimboResetsChamberOnActivationAndPreservesAkimboQavOnLowAmmoFallback() {
		UUID playerId = UUID.randomUUID();
		try {
			// Fire 1 barrel in single-wield (leaves 1 shell in chamber)
			var singleFirst = BloodWeaponItem.resolveSawedOffShot(playerId, false, false, false);
			assertEquals("shotf1", singleFirst.animQav());

			// Activating Akimbo must grant a fresh 4-shell chamber (not reload immediately!)
			GunsAkimboState.activate(playerId);
			var akimboFirst = BloodWeaponItem.resolveSawedOffShot(playerId, false, true, true);
			assertEquals("2shotfir", akimboFirst.animQav());
			assertEquals("", akimboFirst.nextQav());
			assertFalse(akimboFirst.playReloadSound(), "First Akimbo primary shot should fire 2 of 4 shells without reloading");

			// Second Akimbo primary shot empties remaining 2 shells -> reloads
			var akimboSecond = BloodWeaponItem.resolveSawedOffShot(playerId, false, true, true);
			assertEquals("2shotfir", akimboSecond.animQav());
			assertTrue(akimboSecond.playReloadSound());

			// Low-ammo fallback under Akimbo (akimbo=true, dualShot=false) must keep Akimbo QAV (not flash single-wield shotf1/shotl1)
			var lowAmmoPrimary = BloodWeaponItem.resolveSawedOffShot(playerId, false, true, false);
			assertEquals("2shotfir", lowAmmoPrimary.animQav());
			assertEquals("", lowAmmoPrimary.nextQav());

			var lowAmmoAlt = BloodWeaponItem.resolveSawedOffShot(playerId, true, true, false);
			assertEquals("2shotf2", lowAmmoAlt.animQav());
			assertEquals("", lowAmmoAlt.nextQav());
			assertTrue(lowAmmoAlt.playReloadSound());
		} finally {
			BloodWeaponItem.clearPlayerState(playerId);
		}
	}

	// --- Continuous Auto-Fire QAV Playback (Tommy Gun Alt-Fire, etc.) ---

	@Test
	void continuousAutoFireDoesNotRestartMidCycleAndReturnsToIdleOnRelease() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;
		final float tomspredDuration = 112.0f / 120.0f; // 0.933s

		state.onWeaponHeld(BloodWeaponType.TOMMY_GUN, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("tomidle", state.getActiveQavName());

		// Start Tommy Gun alt-fire (tomspred)
		state.playOneShot("tomspred", 5.0f, null, t);
		assertEquals("tomspred", state.getActiveQavName());
		assertFalse(state.isLooping());

		// Retrigger every 300ms (6 ticks) while holding Right-Click -> must NOT reset elapsedSeconds to 0!
		t += 300_000_000L;
		state.playOneShot("tomspred", 5.0f, null, t);
		assertEquals(0.3f, state.elapsedSeconds(t), 0.001f);
		state.advanceIfFinished(tomspredDuration, t);
		assertEquals("tomspred", state.getActiveQavName());

		t += 300_000_000L;
		state.playOneShot("tomspred", 5.0f, null, t);
		assertEquals(0.6f, state.elapsedSeconds(t), 0.001f);
		state.advanceIfFinished(tomspredDuration, t);
		assertEquals("tomspred", state.getActiveQavName());

		// Cycle finishes at 0.95s -> seamlessly wraps into next tomspred cycle because continueCurrentLoop was set
		t += 350_000_000L;
		state.advanceIfFinished(tomspredDuration, t);
		assertEquals("tomspred", state.getActiveQavName());
		assertFalse(state.isLooping());
		assertEquals(0.0f, state.elapsedSeconds(t), 0.001f);

		// Release Right-Click (no further playOneShot calls) -> finishes cycle and returns to tomidle
		t += 950_000_000L;
		state.advanceIfFinished(tomspredDuration, t);
		assertEquals("tomidle", state.getActiveQavName());
		assertTrue(state.isLooping());
	}

	@Test
	void continuousAutoFireSupportsAkimboTommyAltAndPrimaryFire() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;

		state.setAkimboRemainingTicks(600, t);
		state.onWeaponHeld(BloodWeaponType.TOMMY_GUN, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("2tomidle", state.getActiveQavName());

		// Akimbo Tommy Gun alt-fire (2tomalt)
		state.playOneShot("2tomalt", 5.0f, null, t);
		t += 300_000_000L;
		state.playOneShot("2tomalt", 5.0f, null, t);
		assertEquals(0.3f, state.elapsedSeconds(t), 0.001f);

		// Switching to primary fire (2tomfire) immediately starts 2tomfire from 0
		t += 100_000_000L;
		state.playOneShot("2tomfire", 2.5f, null, t);
		assertEquals("2tomfire", state.getActiveQavName());
		assertEquals(0.0f, state.elapsedSeconds(t), 0.001f);

		// Retriggering 2tomfire every 100ms (2 ticks) does not reset elapsedSeconds
		t += 100_000_000L;
		state.playOneShot("2tomfire", 2.5f, null, t);
		assertEquals(0.1f, state.elapsedSeconds(t), 0.001f);
	}

	@Test
	void releasingFireStopsContinuousAutoFirePromptlyWithoutSilentTrailing() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;

		state.onWeaponHeld(BloodWeaponType.TOMMY_GUN, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		assertEquals("tomidle", state.getActiveQavName());

		// Start alt-fire (tomspred, 0.933s duration) and retrigger at 100ms
		state.playOneShot("tomspred", 5.0f, null, t);
		t += 100_000_000L;
		state.playOneShot("tomspred", 5.0f, null, t);
		state.syncAutoFireHeld(false, true, t);
		assertEquals("tomspred", state.getActiveQavName());

		// Release Right-Click at 150ms -> immediately stops tomspred back to tomidle
		t += 50_000_000L;
		state.syncAutoFireHeld(false, false, t);
		assertEquals("tomidle", state.getActiveQavName());
		assertTrue(state.isLooping());

		// Same for primary fire (tomfire)
		state.playOneShot("tomfire", 2.5f, null, t);
		t += 100_000_000L;
		state.syncAutoFireHeld(true, false, t);
		assertEquals("tomfire", state.getActiveQavName());

		state.syncAutoFireHeld(false, false, t);
		assertEquals("tomidle", state.getActiveQavName());
		assertTrue(state.isLooping());
	}

	@Test
	void outOfAmmoSilenceStopsContinuousAutoFireAndTeslaWindsDown() {
		QavPlaybackState state = new QavPlaybackState();
		long t = 0L;

		state.onWeaponHeld(BloodWeaponType.TOMMY_GUN, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);

		// Holding fire when out of ammo (>250ms without server trigger) stops tomfire
		state.playOneShot("tomfire", 2.5f, null, t);
		t += 300_000_000L;
		state.syncAutoFireHeld(true, false, t);
		assertEquals("tomidle", state.getActiveQavName());
		assertTrue(state.isLooping());

		// Tesla Cannon transitions into wind-down (sgunpost) on release
		state.onWeaponHeld(BloodWeaponType.TESLA_CANNON, t);
		t += 1_000_000_000L;
		state.advanceIfFinished(0.5f, t);
		state.playOneShot("sgunfir1", 2.0f, null, t);
		t += 100_000_000L;
		state.syncAutoFireHeld(false, false, t);
		assertEquals("sgunpost", state.getActiveQavName());
		assertFalse(state.isLooping());
	}

	// --- Vanilla Enchantment Scaling ---

	@Test
	void enchantmentModifiersComputeExpectedMultipliersAndCooldowns() {
		assertEquals(1.0f, BloodEnchantmentHelper.powerDamageMultiplier(0), 1e-6f);
		assertEquals(1.60f, BloodEnchantmentHelper.powerDamageMultiplier(5), 1e-6f);
		assertEquals(20, BloodEnchantmentHelper.quickChargeCooldown(20, 0));
		assertEquals(11, BloodEnchantmentHelper.quickChargeCooldown(20, 3));
		assertEquals(1, BloodEnchantmentHelper.quickChargeCooldown(2, 3));
		assertEquals(3.0f, BloodEnchantmentHelper.sharpnessBonus(5), 1e-6f);
		assertEquals(12.5f, BloodEnchantmentHelper.typeBonus(5), 1e-6f);
		assertEquals(5, BloodEnchantmentHelper.flameIgniteSeconds(1));
		assertEquals(0, BloodEnchantmentHelper.flameIgniteSeconds(0));
		assertEquals(8, BloodEnchantmentHelper.fireAspectSeconds(2));
	}

	@Test
	void teslaAltCooldownCoversChargeAnimationDelay() {
		assertEquals(23, BloodWeaponItem.TESLA_ALT_SINGLE_DELAY_TICKS);
		assertEquals(25, BloodWeaponItem.TESLA_ALT_AKIMBO_DELAY_TICKS);
		assertTrue(
				BloodWeaponType.TESLA_CANNON.getAltCooldownTicks() >= BloodWeaponItem.TESLA_ALT_AKIMBO_DELAY_TICKS + 4,
				"Tesla Cannon alt cooldown must cover full Akimbo charge+fire duration"
		);
	}

	@Test
	void tommyGunAltSweepCoversFortyFiveDegreeCone() {
		Vec3 look = new Vec3(0, 0, 1);
		Vec3 right = new Vec3(1, 0, 0);
		double minSignedDeg = Double.POSITIVE_INFINITY;
		double maxSignedDeg = Double.NEGATIVE_INFINITY;

		for (int step = 0; step < 10; step++) {
			Vec3 dir0 = BloodWeaponItem.computeTommyAltSweepDirection(look, right, step, 0);
			Vec3 dir1 = BloodWeaponItem.computeTommyAltSweepDirection(look, right, step, 1);
			double signedDeg0 = Math.toDegrees(Math.atan2(dir0.dot(right), dir0.dot(look)));
			double signedDeg1 = Math.toDegrees(Math.atan2(dir1.dot(right), dir1.dot(look)));

			assertTrue(Math.abs(signedDeg0) <= BloodWeaponItem.TOMMY_ALT_HALF_CONE_DEGREES + 1e-6);
			assertEquals(-signedDeg0, signedDeg1, 1e-6, "Akimbo second gun should mirror sweep angle");

			minSignedDeg = Math.min(minSignedDeg, signedDeg0);
			maxSignedDeg = Math.max(maxSignedDeg, signedDeg0);
		}
		assertEquals(-22.5, minSignedDeg, 1e-6);
		assertEquals(22.5, maxSignedDeg, 1e-6);
	}
}
