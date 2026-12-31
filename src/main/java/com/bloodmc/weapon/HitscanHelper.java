package com.bloodmc.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Raycast hitscan, spread calculation, melee cone, and Voodoo Doll target selection utilities.
 */
public final class HitscanHelper {
	private HitscanHelper() {}

	/**
	 * Applies random angular spread (in radians) to a normalized direction vector.
	 */
	public static Vec3 applySpread(Vec3 dir, double spreadRadians, RandomSource random) {
		if (spreadRadians <= 0.0) {
			return dir.normalize();
		}
		double dx = (random.nextDouble() - 0.5) * 2.0 * spreadRadians;
		double dy = (random.nextDouble() - 0.5) * 2.0 * spreadRadians;
		double dz = (random.nextDouble() - 0.5) * 2.0 * spreadRadians;
		return dir.add(dx, dy, dz).normalize();
	}

	/**
	 * Fires a single hitscan pellet/bullet ray from the player's eyes up to {@code range} blocks.
	 * Damages the first living entity hit (bypassing i-frames so multi-pellet shotgun blasts deal full damage!).
	 */
	public static boolean fireHitscanRay(
			ServerLevel level,
			ServerPlayer shooter,
			Vec3 direction,
			double range,
			float damage,
			double knockback,
			DamageSource source
	) {
		Vec3 start = shooter.getEyePosition();
		Vec3 end = start.add(direction.scale(range));

		BlockHitResult blockHit = level.clip(new ClipContext(
				start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter
		));
		Vec3 effectiveEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : end;

		AABB searchBox = shooter.getBoundingBox().expandTowards(direction.scale(range)).inflate(1.0);
		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
				shooter, start, effectiveEnd, searchBox,
				e -> !e.isSpectator() && e.isPickable() && e instanceof LivingEntity && e != shooter,
				range * range
		);

		if (entityHit != null && entityHit.getEntity() instanceof LivingEntity target) {
			// Reset invulnerableTime so multiple shotgun pellets in the same tick all register!
			target.setInvulnerableTime(0);
			target.hurtServer(level, source, damage);
			if (knockback > 0.0) {
				target.push(direction.x * knockback, 0.08, direction.z * knockback);
			}
			Vec3 hitPos = entityHit.getLocation();
			level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, hitPos.x, hitPos.y, hitPos.z, 2, 0.1, 0.1, 0.1, 0.05);
			return true;
		} else if (blockHit.getType() != HitResult.Type.MISS) {
			Vec3 hitPos = blockHit.getLocation();
			level.sendParticles(ParticleTypes.SMOKE, hitPos.x, hitPos.y, hitPos.z, 2, 0.05, 0.05, 0.05, 0.02);
		}
		return false;
	}

	private static final class VolleyHit {
		int pelletsHit;
		Vec3 sumDir = Vec3.ZERO;
		Vec3 lastHitPos;
	}

	public static float computeVolleyDamage(int pelletsHit, float damagePerPellet) {
		return pelletsHit <= 0 ? 0.0f : pelletsHit * damagePerPellet;
	}

	public static int firePelletVolley(
			ServerLevel level,
			ServerPlayer shooter,
			List<Vec3> directions,
			double range,
			float damagePerPellet,
			double knockbackPerPellet,
			DamageSource source
	) {
		return firePelletVolley(level, shooter, directions, range, damagePerPellet, knockbackPerPellet, source, 0);
	}

	public static int firePelletVolley(
			ServerLevel level,
			ServerPlayer shooter,
			List<Vec3> directions,
			double range,
			float damagePerPellet,
			double knockbackPerPellet,
			DamageSource source,
			int igniteSeconds
	) {
		return firePelletVolley(level, shooter, directions, range, damagePerPellet, knockbackPerPellet, source, igniteSeconds, 0);
	}

	/**
	 * Traces a multi-pellet hitscan volley first (piercing through up to {@code 1 + piercingLevel}
	 * mobs per ray), then applies a single combined {@code hurtServer} and knockback per target.
	 */
	public static int firePelletVolley(
			ServerLevel level,
			ServerPlayer shooter,
			List<Vec3> directions,
			double range,
			float damagePerPellet,
			double knockbackPerPellet,
			DamageSource source,
			int igniteSeconds,
			int piercingLevel
	) {
		Vec3 start = shooter.getEyePosition();
		Map<LivingEntity, VolleyHit> hits = new LinkedHashMap<>();
		int blockSmokeCount = 0;
		int maxHitsPerRay = 1 + Math.max(0, piercingLevel);

		for (Vec3 direction : directions) {
			Vec3 end = start.add(direction.scale(range));
			BlockHitResult blockHit = level.clip(new ClipContext(
					start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter
			));
			Vec3 effectiveEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : end;

			AABB searchBox = shooter.getBoundingBox().expandTowards(direction.scale(range)).inflate(1.0);
			Set<Entity> rayHit = new HashSet<>();
			for (int p = 0; p < maxHitsPerRay; p++) {
				EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
						shooter, start, effectiveEnd, searchBox,
						e -> !e.isSpectator() && e.isPickable() && e instanceof LivingEntity && e != shooter && !rayHit.contains(e),
						range * range
				);
				if (entityHit != null && entityHit.getEntity() instanceof LivingEntity target) {
					rayHit.add(target);
					VolleyHit acc = hits.computeIfAbsent(target, k -> new VolleyHit());
					acc.pelletsHit++;
					acc.sumDir = acc.sumDir.add(direction);
					acc.lastHitPos = entityHit.getLocation();
				} else {
					if (rayHit.isEmpty() && blockHit.getType() != HitResult.Type.MISS && blockSmokeCount < 8) {
						Vec3 hitPos = blockHit.getLocation();
						level.sendParticles(ParticleTypes.SMOKE, hitPos.x, hitPos.y, hitPos.z, 1, 0.04, 0.04, 0.04, 0.01);
						blockSmokeCount++;
					}
					break;
				}
			}
		}

		int totalHits = 0;
		for (Map.Entry<LivingEntity, VolleyHit> entry : hits.entrySet()) {
			LivingEntity target = entry.getKey();
			VolleyHit acc = entry.getValue();
			totalHits += acc.pelletsHit;

			float combinedDamage = computeVolleyDamage(acc.pelletsHit, damagePerPellet);
			target.setInvulnerableTime(0);
			target.hurtServer(level, source, combinedDamage);
			if (igniteSeconds > 0) {
				target.igniteForSeconds(igniteSeconds);
			}

			if (knockbackPerPellet > 0.0 && acc.sumDir.lengthSqr() > 1e-6) {
				Vec3 avgDir = acc.sumDir.normalize();
				double kb = Math.min(acc.pelletsHit, 10) * knockbackPerPellet;
				target.push(avgDir.x * kb, Math.min(0.32, 0.06 + acc.pelletsHit * 0.015), avgDir.z * kb);
			}

			Vec3 hitPos = acc.lastHitPos;
			level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, hitPos.x, hitPos.y, hitPos.z,
					Math.min(acc.pelletsHit, 8), 0.15, 0.15, 0.15, 0.05);
		}
		return totalHits;
	}

	/**
	 * Finds the best visible living target inside a forward vision cone (used by Voodoo Doll).
	 */
	@Nullable
	public static LivingEntity findVoodooTarget(ServerLevel level, ServerPlayer caster, double range, double minDot) {
		List<LivingEntity> targets = findVoodooTargets(level, caster, range, minDot, 1);
		return targets.isEmpty() ? null : targets.getFirst();
	}

	/**
	 * Finds up to {@code maxTargets} visible living targets inside a forward vision cone, ordered closest first.
	 */
	public static List<LivingEntity> findVoodooTargets(
			ServerLevel level, ServerPlayer caster, double range, double minDot, int maxTargets
	) {
		Vec3 eye = caster.getEyePosition();
		Vec3 look = caster.getLookAngle().normalize();
		AABB box = caster.getBoundingBox().inflate(range);
		List<LivingEntity> candidates = level.getEntitiesOfClass(
				LivingEntity.class,
				box,
				e -> e != caster && e.isAlive() && !e.isSpectator()
		);

		return candidates.stream()
				.filter(e -> {
					Vec3 to = e.getEyePosition().subtract(eye);
					double dist = to.length();
					if (dist > range || dist < 0.001) return false;
					double dot = to.normalize().dot(look);
					if (dot < minDot) return false;
					BlockHitResult clip = level.clip(new ClipContext(
							eye, e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster
					));
					return clip.getType() == HitResult.Type.MISS;
				})
				.sorted(Comparator.comparingDouble(e -> e.distanceToSqr(caster)))
				.limit(Math.max(1, maxTargets))
				.toList();
	}
}
