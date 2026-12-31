package com.bloodmc.weapon;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Aggregates rapid-fire and multi-projectile hits per target within the same server tick,
 * applying a single combined {@code hurtServer} call so Minecraft's i-frames and armor
 * attenuation never swallow damage from fast-firing BloodMC weapons.
 */
public final class RapidDamageBatcher {
	private static final class PendingHit {
		final ServerLevel level;
		final LivingEntity target;
		final DamageSource primarySource;
		float totalDamage;
		Vec3 knockback = Vec3.ZERO;
		int igniteSeconds;

		PendingHit(ServerLevel level, LivingEntity target, DamageSource primarySource) {
			this.level = level;
			this.target = target;
			this.primarySource = primarySource;
		}
	}

	private static final Map<LivingEntity, PendingHit> PENDING = new LinkedHashMap<>();

	private RapidDamageBatcher() {}

	public static float accumulate(float existing, float added) {
		return existing + Math.max(0.0f, added);
	}

	public static void queueDamage(
			ServerLevel level,
			LivingEntity target,
			DamageSource source,
			float damage,
			Vec3 knockback,
			int igniteSeconds
	) {
		if (damage <= 0.0f || !target.isAlive()) {
			return;
		}
		PendingHit acc = PENDING.computeIfAbsent(target, k -> new PendingHit(level, target, source));
		acc.totalDamage = accumulate(acc.totalDamage, damage);
		if (knockback != null && knockback.lengthSqr() > 1e-8) {
			acc.knockback = acc.knockback.add(knockback);
		}
		if (igniteSeconds > acc.igniteSeconds) {
			acc.igniteSeconds = igniteSeconds;
		}
	}

	public static void flushServer(MinecraftServer server) {
		if (PENDING.isEmpty()) {
			return;
		}
		for (PendingHit hit : PENDING.values()) {
			LivingEntity target = hit.target;
			if (!target.isAlive() || hit.totalDamage <= 0.0f) {
				continue;
			}
			target.setInvulnerableTime(0);
			target.hurtServer(hit.level, hit.primarySource, hit.totalDamage);
			if (hit.knockback.lengthSqr() > 1e-8) {
				double len = Math.min(hit.knockback.length(), 1.2);
				Vec3 dir = hit.knockback.normalize().scale(len);
				target.push(dir.x, dir.y, dir.z);
			}
			if (hit.igniteSeconds > 0) {
				target.igniteForSeconds(hit.igniteSeconds);
			}
		}
		PENDING.clear();
	}
}
