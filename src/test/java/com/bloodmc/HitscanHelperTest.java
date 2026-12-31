package com.bloodmc;

import com.bloodmc.weapon.HitscanHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HitscanHelperTest {
	@Test
	void zeroSpreadPreservesUnitDirection() {
		Vec3 dir = new Vec3(1.0, 2.0, -3.0);
		Vec3 out = HitscanHelper.applySpread(dir, 0.0, RandomSource.create(42));
		assertEquals(1.0, out.length(), 1e-6);
		assertEquals(dir.normalize().x, out.x, 1e-6);
		assertEquals(dir.normalize().y, out.y, 1e-6);
		assertEquals(dir.normalize().z, out.z, 1e-6);
	}

	@Test
	void spreadRemainsNormalizedAndCloseToOriginDirection() {
		Vec3 forward = new Vec3(0.0, 0.0, 1.0);
		RandomSource rng = RandomSource.create(12345);
		for (int i = 0; i < 100; i++) {
			Vec3 spread = HitscanHelper.applySpread(forward, 0.1, rng);
			assertEquals(1.0, spread.length(), 1e-6);
			assertTrue(spread.dot(forward) > 0.95, "Spread deviated too far: " + spread);
		}
	}

	@Test
	void volleyDamageAggregatesAllPellets() {
		assertEquals(0.0f, HitscanHelper.computeVolleyDamage(0, 3.0f), 1e-6f);
		assertEquals(24.0f, HitscanHelper.computeVolleyDamage(8, 3.0f), 1e-6f);
		assertEquals(64.0f, HitscanHelper.computeVolleyDamage(16, 4.0f), 1e-6f);
	}
}
