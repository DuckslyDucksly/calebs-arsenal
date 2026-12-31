package com.bloodmc.weapon;

import com.bloodmc.entity.*;
import com.bloodmc.network.BloodNetworking;
import com.bloodmc.registry.BloodSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BloodWeaponItem extends Item {
	public static final int TESLA_ALT_SINGLE_DELAY_TICKS = 23;
	public static final int TESLA_ALT_AKIMBO_DELAY_TICKS = 25;

	private static final class PendingTeslaShot {
		int remainingTicks;
		final boolean akimbo;
		final boolean dualShot;
		final float powerMult;
		final int flameSecs;
		final boolean multishot;
		final int piercingLevel;

		PendingTeslaShot(
				int remainingTicks, boolean akimbo, boolean dualShot,
				float powerMult, int flameSecs, boolean multishot, int piercingLevel
		) {
			this.remainingTicks = remainingTicks;
			this.akimbo = akimbo;
			this.dualShot = dualShot;
			this.powerMult = powerMult;
			this.flameSecs = flameSecs;
			this.multishot = multishot;
			this.piercingLevel = piercingLevel;
		}
	}

	private static final Map<UUID, Integer> SAWED_OFF_CHAMBER = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> TOMMY_SWEEP_STEP = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LAST_SPRAY_SOUND_TICK = new ConcurrentHashMap<>();
	private static final Map<UUID, PendingTeslaShot> PENDING_TESLA_SHOTS = new ConcurrentHashMap<>();
	public static final double TOMMY_ALT_HALF_CONE_DEGREES = 22.5;
	private static final double[] SWEEP_ANGLES_DEG = {-22.5, -13.5, -4.5, 4.5, 13.5, 22.5, 13.5, 4.5, -4.5, -13.5};

	private final BloodWeaponType weaponType;

	public BloodWeaponItem(BloodWeaponType weaponType, Properties properties) {
		super(properties);
		this.weaponType = weaponType;
	}

	public BloodWeaponType getWeaponType() {
		return weaponType;
	}

	public record SawedOffShotPlan(String animQav, String nextQav, int cooldownTicks, float recoil, boolean playReloadSound) {}

	public static void clearPlayerState(UUID playerId) {
		SAWED_OFF_CHAMBER.remove(playerId);
		TOMMY_SWEEP_STEP.remove(playerId);
		LAST_SPRAY_SOUND_TICK.remove(playerId);
		PENDING_TESLA_SHOTS.remove(playerId);
	}

	public static void tickServer(MinecraftServer server) {
		if (PENDING_TESLA_SHOTS.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, PendingTeslaShot>> it = PENDING_TESLA_SHOTS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, PendingTeslaShot> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null
					|| !player.isAlive()
					|| player.isSpectator()
					|| !(player.getMainHandItem().getItem() instanceof BloodWeaponItem w)
					|| w.getWeaponType() != BloodWeaponType.TESLA_CANNON) {
				it.remove();
				continue;
			}
			PendingTeslaShot shot = entry.getValue();
			shot.remainingTicks--;
			if (shot.remainingTicks <= 0) {
				it.remove();
				spawnTeslaAltShot(player.level(), player, shot);
			}
		}
	}

	/**
	 * Resolves Sawed-Off Shotgun chamber consumption, reload trigger, cooldown, and QAV animation
	 * for both single-wield (2-shell chamber with {@code shotl1} reload chaining) and Guns Akimbo
	 * (4-shell chamber, preserving dual-wield QAVs even on low-ammo single-shot fallback).
	 */
	public static SawedOffShotPlan resolveSawedOffShot(UUID playerId, boolean isAlt, boolean akimbo, boolean dualShot) {
		BloodWeaponType type = BloodWeaponType.SAWED_OFF;
		if (akimbo) {
			int shellsLeft = SAWED_OFF_CHAMBER.getOrDefault(playerId, 4);
			int shellsUsed = isAlt ? (dualShot ? 4 : 2) : (dualShot ? 2 : 1);
			boolean reload = isAlt || shellsLeft <= shellsUsed;
			SAWED_OFF_CHAMBER.put(playerId, reload ? 4 : shellsLeft - shellsUsed);
			int cooldown = reload ? (isAlt ? 22 : 18) : type.getPrimaryCooldownTicks();
			String animQav = isAlt ? type.getEffectiveAltQav(true) : type.getEffectiveFireQav(true);
			float recoil = isAlt ? (dualShot ? 18.0f : 14.0f) : (dualShot ? 11.0f : 8.0f);
			return new SawedOffShotPlan(animQav, "", cooldown, recoil, reload);
		} else {
			int shellsLeft = Math.min(2, SAWED_OFF_CHAMBER.getOrDefault(playerId, 2));
			if (isAlt || shellsLeft <= 1) {
				SAWED_OFF_CHAMBER.put(playerId, 2);
				String animQav = isAlt ? "shotf3" : "shotf2";
				String nextQav = type.getReloadQav() != null ? type.getReloadQav() : "";
				return new SawedOffShotPlan(animQav, nextQav, 20, isAlt ? 14.0f : 8.0f, true);
			} else {
				SAWED_OFF_CHAMBER.put(playerId, 1);
				return new SawedOffShotPlan("shotf1", "", type.getPrimaryCooldownTicks(), 8.0f, false);
			}
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			tryFire(serverLevel, serverPlayer, player.getItemInHand(hand), true);
		}
		return InteractionResult.CONSUME;
	}

	public boolean tryFire(ServerLevel level, ServerPlayer player, ItemStack stack, boolean isAlt) {
		if (player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}

		boolean akimbo = weaponType.supportsAkimbo() && GunsAkimboState.isActive(player.getUUID());
		int baseCost = isAlt ? weaponType.getAltAmmoCost() : weaponType.getPrimaryAmmoCost();
		Item ammoItem = weaponType.getAmmoItem();

		boolean dualShot = false;
		int cost = baseCost;
		if (akimbo && baseCost > 0 && AmmoHelper.hasAmmo(player, ammoItem, baseCost * 2)) {
			cost = baseCost * 2;
			dualShot = true;
		} else if (akimbo && baseCost == 0) {
			dualShot = true;
		}

		boolean infinity = BloodEnchantmentHelper.hasInfinity(level, stack);
		boolean multishot = BloodEnchantmentHelper.hasMultishot(level, stack);
		int quickChargeLevel = BloodEnchantmentHelper.getLevel(level, stack, Enchantments.QUICK_CHARGE);
		int piercingLevel = BloodEnchantmentHelper.getLevel(level, stack, Enchantments.PIERCING);
		float powerMult = BloodEnchantmentHelper.powerDamageMultiplier(
				BloodEnchantmentHelper.getLevel(level, stack, Enchantments.POWER)
		);
		double punchBonus = BloodEnchantmentHelper.punchKnockbackBonus(
				BloodEnchantmentHelper.getLevel(level, stack, Enchantments.PUNCH)
		);
		int flameSecs = BloodEnchantmentHelper.flameIgniteSeconds(
				BloodEnchantmentHelper.getLevel(level, stack, Enchantments.FLAME)
		);

		int requiredAmmo = (infinity && !weaponType.isSelfConsumingThrowable() && cost > 0) ? 1 : cost;

		// Special case: Life Leech primary drains Caleb's health if out of Trapped Souls!
		boolean lifeLeechHealthDrain = false;
		if (weaponType == BloodWeaponType.LIFE_LEECH && !isAlt && !AmmoHelper.hasAmmo(player, ammoItem, requiredAmmo)) {
			if (player.getHealth() > 2.5f) {
				lifeLeechHealthDrain = true;
			} else {
				return false;
			}
		} else if (!AmmoHelper.hasAmmo(player, ammoItem, requiredAmmo)) {
			playSound(level, player, BloodSounds.SHOTGUN_COCK, 0.6f, 1.3f);
			player.getCooldowns().addCooldown(stack, 8);
			return false;
		}

		// Consume ammo (or self-stack for throwables, or health for Life Leech; Infinity preserves ammo)
		if (lifeLeechHealthDrain) {
			player.hurtServer(level, level.damageSources().magic(), 2.0f);
		} else if (cost > 0 && !(infinity && !weaponType.isSelfConsumingThrowable())) {
			if (weaponType.isSelfConsumingThrowable()) {
				if (!player.hasInfiniteMaterials()) {
					stack.shrink(cost);
				}
			} else {
				if (!AmmoHelper.consumeAmmo(player, ammoItem, cost)) {
					return false;
				}
			}
		}

		int cooldown = isAlt ? weaponType.getAltCooldownTicks() : weaponType.getPrimaryCooldownTicks();
		String animQav = isAlt ? weaponType.getEffectiveAltQav(akimbo) : weaponType.getEffectiveFireQav(akimbo);
		String nextQav = "";
		float recoil = isAlt ? 8.0f : 4.0f;
		int minQueuedCooldown = 0;

		switch (weaponType) {
			case PITCHFORK -> firePitchfork(level, player, stack, isAlt);
			case FLARE_PISTOL -> {
				fireFlarePistol(level, player, isAlt, dualShot, powerMult, multishot);
				if (dualShot) {
					recoil = isAlt ? 10.0f : 6.0f;
				}
			}
			case SAWED_OFF -> {
				fireSawedOff(level, player, isAlt, dualShot, powerMult, punchBonus, flameSecs, multishot, piercingLevel);
				SawedOffShotPlan plan = resolveSawedOffShot(player.getUUID(), isAlt, akimbo, dualShot);
				animQav = plan.animQav();
				nextQav = plan.nextQav();
				cooldown = plan.cooldownTicks();
				recoil = plan.recoil();
				if (plan.playReloadSound()) {
					playSound(level, player, BloodSounds.SHOTGUN_RELOAD, 0.9f, 1.0f);
				}
			}
			case TOMMY_GUN -> {
				fireTommyGun(level, player, isAlt, dualShot, powerMult, punchBonus, flameSecs, multishot, piercingLevel);
				recoil = isAlt ? (dualShot ? 7.0f : 5.0f) : (dualShot ? 4.0f : 2.5f);
			}
			case NAPALM_LAUNCHER -> {
				fireNapalmLauncher(level, player, isAlt, dualShot, powerMult, multishot);
				recoil = isAlt ? (dualShot ? 16.0f : 12.0f) : (dualShot ? 11.0f : 8.0f);
			}
			case TNT_BUNDLE -> fireTntBundle(level, player, isAlt);
			case PROXIMITY_DETONATOR -> fireProximityTnt(level, player, isAlt);
			case REMOTE_DETONATOR -> fireRemoteDetonator(level, player, isAlt, powerMult, flameSecs > 0);
			case AEROSOL_CAN -> {
				fireAerosolCan(level, player, isAlt, powerMult, multishot, piercingLevel);
				recoil = isAlt ? 6.0f : 1.0f;
			}
			case TESLA_CANNON -> {
				if (isAlt && !player.isUnderWater()) {
					int delayTicks = akimbo ? TESLA_ALT_AKIMBO_DELAY_TICKS : TESLA_ALT_SINGLE_DELAY_TICKS;
					PENDING_TESLA_SHOTS.put(player.getUUID(), new PendingTeslaShot(
							delayTicks, akimbo, dualShot, powerMult, flameSecs, multishot, piercingLevel
					));
					playSound(level, player, BloodSounds.TESLA_ALT, dualShot ? 1.25f : 1.1f, 0.95f + level.getRandom().nextFloat() * 0.1f);
					recoil = 1.5f;
					minQueuedCooldown = delayTicks + 4;
				} else {
					fireTeslaCannon(level, player, isAlt, dualShot, powerMult, flameSecs, multishot, piercingLevel);
					recoil = isAlt ? (dualShot ? 15.0f : 12.0f) : (dualShot ? 3.5f : 2.0f);
				}
			}
			case LIFE_LEECH -> {
				fireLifeLeech(level, player, isAlt, powerMult, multishot, piercingLevel);
				recoil = isAlt ? 6.0f : 3.0f;
			}
			case VOODOO_DOLL -> {
				animQav = fireVoodooDoll(level, player, isAlt, powerMult, flameSecs, piercingLevel);
				recoil = isAlt ? 6.0f : 3.0f;
			}
		}

		cooldown = Math.max(minQueuedCooldown, BloodEnchantmentHelper.quickChargeCooldown(cooldown, quickChargeLevel));
		player.getCooldowns().addCooldown(stack.isEmpty() ? new ItemStack(this) : stack, cooldown);
		BloodNetworking.sendAnim(player, animQav, recoil, nextQav);
		BloodNetworking.broadcastWeaponAction(level, player, weaponType.getId(), isAlt, akimbo, recoil);
		return true;
	}

	private void firePitchfork(ServerLevel level, ServerPlayer player, ItemStack stack, boolean isAlt) {
		double reach = isAlt ? 4.4 : 3.8;
		float baseDamage = isAlt ? 11.0f : 7.0f;
		float sharpBonus = BloodEnchantmentHelper.sharpnessBonus(BloodEnchantmentHelper.getLevel(level, stack, Enchantments.SHARPNESS));
		float smiteBonus = BloodEnchantmentHelper.typeBonus(BloodEnchantmentHelper.getLevel(level, stack, Enchantments.SMITE));
		float baneBonus = BloodEnchantmentHelper.typeBonus(BloodEnchantmentHelper.getLevel(level, stack, Enchantments.BANE_OF_ARTHROPODS));
		int kbLevel = BloodEnchantmentHelper.getLevel(level, stack, Enchantments.KNOCKBACK);
		int fireSecs = BloodEnchantmentHelper.fireAspectSeconds(BloodEnchantmentHelper.getLevel(level, stack, Enchantments.FIRE_ASPECT));
		double knockback = (isAlt ? 0.85 : 0.45) + 0.35 * kbLevel;

		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();

		AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(isAlt ? 1.5 : 0.8);
		List<LivingEntity> targets = level.getEntitiesOfClass(
				LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator()
		);

		boolean hitAny = false;
		DamageSource src = level.damageSources().playerAttack(player);
		for (LivingEntity target : targets) {
			Vec3 to = target.getEyePosition().subtract(eye);
			double dist = to.length();
			if (dist <= reach && dist > 0.001 && to.normalize().dot(look) >= (isAlt ? 0.5 : 0.72)) {
				BlockHitResult clip = level.clip(new ClipContext(
						eye, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
				));
				if (clip.getType() != HitResult.Type.MISS) {
					continue;
				}
				float totalDmg = baseDamage + sharpBonus;
				if (target.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) {
					totalDmg += smiteBonus;
				}
				if (target.getType().builtInRegistryHolder().is(EntityTypeTags.ARTHROPOD)) {
					totalDmg += baneBonus;
				}
				target.setInvulnerableTime(0);
				target.hurtServer(level, src, totalDmg);
				if (fireSecs > 0) {
					target.igniteForSeconds(fireSecs);
				}
				target.push(look.x * knockback, 0.25, look.z * knockback);
				level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getEyeY(), target.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
				hitAny = true;
				if (!isAlt) break;
			}
		}
		playSound(level, player, hitAny ? BloodSounds.PITCHFORK_STAB : BloodSounds.PITCHFORK_HIT_STONE, 1.0f, 0.95f + level.getRandom().nextFloat() * 0.1f);
	}

	private void fireFlarePistol(ServerLevel level, ServerPlayer player, boolean isAlt, boolean akimbo, float powerMult, boolean multishot) {
		if (akimbo) {
			Vec3 right = computeRightVector(player, player.getLookAngle().normalize());
			for (int side : new int[]{-1, 1}) {
				FlareProjectileEntity flare = new FlareProjectileEntity(level, player, isAlt);
				flare.setDamageMultiplier(powerMult);
				flare.setPos(
						flare.getX() + right.x * side * 0.28,
						flare.getY(),
						flare.getZ() + right.z * side * 0.28
				);
				flare.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.85f : 2.3f, 1.4f);
				level.addFreshEntity(flare);
			}
			if (multishot) {
				FlareProjectileEntity extra = new FlareProjectileEntity(level, player, isAlt);
				extra.setDamageMultiplier(powerMult);
				extra.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.85f : 2.3f, 2.5f);
				level.addFreshEntity(extra);
			}
			playSound(level, player, BloodSounds.FLARE_FIRE, 1.15f, isAlt ? 0.78f : 0.96f);
		} else {
			int count = multishot ? 2 : 1;
			for (int i = 0; i < count; i++) {
				FlareProjectileEntity flare = new FlareProjectileEntity(level, player, isAlt);
				flare.setDamageMultiplier(powerMult);
				float yawOffset = multishot ? (i == 0 ? -4.0f : 4.0f) : 0.0f;
				flare.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0f, isAlt ? 1.85f : 2.3f, 1.0f);
				level.addFreshEntity(flare);
			}
			playSound(level, player, BloodSounds.FLARE_FIRE, 1.0f, isAlt ? 0.8f : 1.0f);
		}
	}

	private void fireSawedOff(
			ServerLevel level, ServerPlayer player, boolean isAlt, boolean akimbo,
			float powerMult, double punchBonus, int flameSecs, boolean multishot, int piercingLevel
	) {
		int pellets = (isAlt ? 16 : 8) * (akimbo ? 2 : 1) + (multishot ? 4 : 0);
		float damagePerPellet = (isAlt ? 4.0f : 3.0f) * powerMult;
		double spread = isAlt ? (akimbo ? 0.14 : 0.115) : (akimbo ? 0.095 : 0.075);
		Vec3 look = player.getLookAngle().normalize();
		DamageSource src = level.damageSources().playerAttack(player);

		List<Vec3> dirs = new ArrayList<>(pellets);
		for (int i = 0; i < pellets; i++) {
			dirs.add(HitscanHelper.applySpread(look, spread, level.getRandom()));
		}
		HitscanHelper.firePelletVolley(
				level, player, dirs, 36.0, damagePerPellet, (isAlt ? 0.12 : 0.07) + punchBonus * 0.4, src, flameSecs, piercingLevel
		);

		if (isAlt) {
			// Recoil pushback on both-barrels (or 4-barrel Akimbo!) blast
			double pushScale = akimbo ? 0.55 : 0.35;
			player.push(-look.x * pushScale, akimbo ? 0.12 : 0.08, -look.z * pushScale);
			player.needsSync = true;
		}
		playSound(level, player, isAlt ? BloodSounds.SHOTGUN_ALT : BloodSounds.SHOTGUN_FIRE, akimbo ? 1.35f : 1.2f, 0.95f + level.getRandom().nextFloat() * 0.1f);
	}

	private void fireTommyGun(
			ServerLevel level, ServerPlayer player, boolean isAlt, boolean akimbo,
			float powerMult, double punchBonus, int flameSecs, boolean multishot, int piercingLevel
	) {
		Vec3 look = player.getLookAngle().normalize();
		DamageSource src = level.damageSources().playerAttack(player);
		int guns = (akimbo ? 2 : 1) + (multishot ? 1 : 0);
		if (isAlt) {
			// Rapid sweeping horizontal 45-degree cone (-22.5° to +22.5°) synced 1:1 with tomspred/2tomalt
			Vec3 right = computeRightVector(player, look);
			int step = TOMMY_SWEEP_STEP.getOrDefault(player.getUUID(), 0);
			TOMMY_SWEEP_STEP.put(player.getUUID(), step + 1);
			List<Vec3> dirs = new ArrayList<>(guns);
			for (int g = 0; g < guns; g++) {
				Vec3 dir = computeTommyAltSweepDirection(look, right, step, g);
				dirs.add(HitscanHelper.applySpread(dir, akimbo ? 0.045 : 0.035, level.getRandom()));
			}
			HitscanHelper.firePelletVolley(level, player, dirs, 48.0, 5.5f * powerMult, 0.05 + punchBonus * 0.5, src, flameSecs, piercingLevel);
			playSound(level, player, BloodSounds.TOMMY_FIRE, akimbo ? 1.2f : 1.05f, 0.88f + level.getRandom().nextFloat() * 0.08f);
		} else {
			List<Vec3> dirs = new ArrayList<>(guns);
			for (int g = 0; g < guns; g++) {
				dirs.add(HitscanHelper.applySpread(look, akimbo ? 0.06 : 0.045, level.getRandom()));
			}
			HitscanHelper.firePelletVolley(level, player, dirs, 52.0, 5.0f * powerMult, 0.04 + punchBonus * 0.5, src, flameSecs, piercingLevel);
			playSound(level, player, BloodSounds.TOMMY_FIRE, akimbo ? 1.1f : 0.95f, 0.96f + level.getRandom().nextFloat() * 0.08f);
		}
	}

	private void fireNapalmLauncher(ServerLevel level, ServerPlayer player, boolean isAlt, boolean akimbo, float powerMult, boolean multishot) {
		float blastScale = 1.0f + (powerMult - 1.0f) * 0.4f;
		if (akimbo) {
			Vec3 right = computeRightVector(player, player.getLookAngle().normalize());
			for (int side : new int[]{-1, 1}) {
				NapalmProjectileEntity proj = new NapalmProjectileEntity(level, player, isAlt, false);
				proj.setPowerMultiplier(blastScale);
				proj.setPos(
						proj.getX() + right.x * side * 0.32,
						proj.getY(),
						proj.getZ() + right.z * side * 0.32
				);
				proj.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.45f : 1.95f, 1.8f);
				level.addFreshEntity(proj);
			}
			if (multishot) {
				NapalmProjectileEntity extra = new NapalmProjectileEntity(level, player, isAlt, false);
				extra.setPowerMultiplier(blastScale);
				extra.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.45f : 1.95f, 2.5f);
				level.addFreshEntity(extra);
			}
			playSound(level, player, BloodSounds.NAPALM_FIRE, 1.35f, isAlt ? 0.82f : 0.95f);
		} else {
			int count = multishot ? 2 : 1;
			for (int i = 0; i < count; i++) {
				NapalmProjectileEntity proj = new NapalmProjectileEntity(level, player, isAlt, false);
				proj.setPowerMultiplier(blastScale);
				float yawOffset = multishot ? (i == 0 ? -4.5f : 4.5f) : 0.0f;
				proj.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0f, isAlt ? 1.45f : 1.95f, 1.2f);
				level.addFreshEntity(proj);
			}
			playSound(level, player, BloodSounds.NAPALM_FIRE, 1.2f, isAlt ? 0.85f : 1.0f);
		}
	}

	private void fireTntBundle(ServerLevel level, ServerPlayer player, boolean isAlt) {
		TntBundleEntity tnt = new TntBundleEntity(level, player, isAlt ? 60 : 50, isAlt);
		tnt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.15f : 1.05f, 1.5f);
		level.addFreshEntity(tnt);
		playSound(level, player, BloodSounds.TNT_TOSS, 1.0f, 1.0f);
	}

	private void fireProximityTnt(ServerLevel level, ServerPlayer player, boolean isAlt) {
		ProximityTntEntity mine = new ProximityTntEntity(level, player);
		float velocity = isAlt ? 0.15f : 0.95f;
		mine.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, velocity, 1.0f);
		level.addFreshEntity(mine);
		playSound(level, player, BloodSounds.TNT_TOSS, 1.0f, 1.0f);
	}

	private void fireRemoteDetonator(ServerLevel level, ServerPlayer player, boolean isAlt, float powerMult, boolean incendiary) {
		if (isAlt) {
			playSound(level, player, BloodSounds.REMOTE_FIRE, 1.0f, 1.0f);
			RemoteTntEntity.detonateAllFor(level, player.getUUID());
		} else {
			RemoteTntEntity charge = new RemoteTntEntity(level, player);
			charge.setEnchantModifiers(1.0f + (powerMult - 1.0f) * 0.4f, incendiary);
			charge.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.0f, 1.0f);
			level.addFreshEntity(charge);
			playSound(level, player, BloodSounds.TNT_TOSS, 1.0f, 1.0f);
		}
	}

	private void fireAerosolCan(ServerLevel level, ServerPlayer player, boolean isAlt, float powerMult, boolean multishot, int piercingLevel) {
		int count = (!isAlt && multishot) ? 2 : 1;
		for (int i = 0; i < count; i++) {
			SprayFlameEntity flame = new SprayFlameEntity(level, player, isAlt);
			flame.setDamageMultiplier(powerMult);
			flame.setPiercing(piercingLevel);
			float yawOffset = count > 1 ? (i == 0 ? -5.0f : 5.0f) : 0.0f;
			flame.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0f, isAlt ? 1.15f : 1.35f, isAlt ? 1.5f : 5.0f);
			level.addFreshEntity(flame);
		}
		if (isAlt) {
			playSound(level, player, BloodSounds.TNT_TOSS, 0.95f, 0.95f + level.getRandom().nextFloat() * 0.1f);
		} else {
			long nowTick = level.getGameTime();
			long prevTick = LAST_SPRAY_SOUND_TICK.getOrDefault(player.getUUID(), -100L);
			if (nowTick - prevTick >= 10L) {
				LAST_SPRAY_SOUND_TICK.put(player.getUUID(), nowTick);
				playSound(level, player, BloodSounds.SPRAY_FIRE, 0.95f, 1.0f);
			}
		}
	}

	private static void electroshockUnderwater(ServerLevel level, ServerPlayer player, boolean isAlt, boolean dualShot) {
		float shockDamage = (isAlt ? 14.0f : 8.0f) * (dualShot ? 1.5f : 1.0f);
		double radius = isAlt ? 7.0 : 5.0;
		DamageSource shockSrc = level.damageSources().lightningBolt();
		player.hurtServer(level, shockSrc, shockDamage);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getEyeY(), player.getZ(), 24, 0.7, 0.8, 0.7, 0.25);
		level.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getEyeY(), player.getZ(), 20, 0.8, 0.8, 0.8, 0.15);

		AABB box = player.getBoundingBox().inflate(radius);
		List<LivingEntity> submerged = level.getEntitiesOfClass(
				LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator() && e.isInWater()
		);
		for (LivingEntity target : submerged) {
			target.setInvulnerableTime(0);
			target.hurtServer(level, shockSrc, shockDamage);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getEyeY(), target.getZ(), 16, 0.4, 0.6, 0.4, 0.2);
		}
		playSound(level, player, BloodSounds.TESLA_SHOCK, 1.3f, 0.95f + level.getRandom().nextFloat() * 0.1f);
	}

	private static void spawnTeslaAltShot(ServerLevel level, ServerPlayer player, PendingTeslaShot shot) {
		if (player.isUnderWater()) {
			electroshockUnderwater(level, player, true, shot.dualShot);
			return;
		}
		spawnTeslaBolts(level, player, true, shot.dualShot, shot.powerMult, shot.flameSecs, shot.multishot, shot.piercingLevel);
		playSound(level, player, BloodSounds.TESLA_FIRE, shot.dualShot ? 1.3f : 1.15f, 0.95f + level.getRandom().nextFloat() * 0.1f);
		BloodNetworking.broadcastWeaponAction(
				level, player, BloodWeaponType.TESLA_CANNON.getId(), true, shot.akimbo, shot.dualShot ? 15.0f : 12.0f
		);
	}

	private void fireTeslaCannon(ServerLevel level, ServerPlayer player, boolean isAlt, boolean akimbo, float powerMult, int flameSecs, boolean multishot, int piercingLevel) {
		// Authentic Blood mechanic: firing the Tesla Cannon underwater electrocutes Caleb and nearby submerged entities!
		if (player.isUnderWater()) {
			electroshockUnderwater(level, player, isAlt, akimbo);
			return;
		}

		spawnTeslaBolts(level, player, isAlt, akimbo, powerMult, flameSecs, multishot, piercingLevel);
		playSound(level, player, isAlt ? BloodSounds.TESLA_ALT : BloodSounds.TESLA_FIRE, akimbo ? 1.25f : 1.1f, 0.95f + level.getRandom().nextFloat() * 0.1f);
	}

	private static void spawnTeslaBolts(ServerLevel level, ServerPlayer player, boolean isAlt, boolean dualShot, float powerMult, int flameSecs, boolean multishot, int piercingLevel) {
		if (dualShot) {
			Vec3 right = computeRightVector(player, player.getLookAngle().normalize());
			for (int side : new int[]{-1, 1}) {
				TeslaBoltEntity bolt = new TeslaBoltEntity(level, player, isAlt);
				bolt.setEnchantModifiers(powerMult, flameSecs);
				bolt.setPiercing(piercingLevel);
				bolt.setPos(
						bolt.getX() + right.x * side * 0.3,
						bolt.getY(),
						bolt.getZ() + right.z * side * 0.3
				);
				bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.6f : 2.5f, isAlt ? 0.8f : 2.5f);
				level.addFreshEntity(bolt);
			}
			if (multishot) {
				TeslaBoltEntity extra = new TeslaBoltEntity(level, player, isAlt);
				extra.setEnchantModifiers(powerMult, flameSecs);
				extra.setPiercing(piercingLevel);
				extra.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, isAlt ? 1.6f : 2.5f, 3.0f);
				level.addFreshEntity(extra);
			}
		} else {
			int count = multishot ? 2 : 1;
			for (int i = 0; i < count; i++) {
				TeslaBoltEntity bolt = new TeslaBoltEntity(level, player, isAlt);
				bolt.setEnchantModifiers(powerMult, flameSecs);
				bolt.setPiercing(piercingLevel);
				float yawOffset = multishot ? (i == 0 ? -3.5f : 3.5f) : 0.0f;
				bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0f, isAlt ? 1.6f : 2.5f, isAlt ? 0.5f : 2.0f);
				level.addFreshEntity(bolt);
			}
		}
	}

	private void fireLifeLeech(ServerLevel level, ServerPlayer player, boolean isAlt, float powerMult, boolean multishot, int piercingLevel) {
		if (isAlt) {
			Vec3 flat = player.getLookAngle().multiply(1, 0, 1);
			Vec3 forward = flat.lengthSqr() > 1e-6
					? flat.normalize()
					: Vec3.directionFromRotation(0.0f, player.getYRot());
			Vec3 pos = player.position().add(forward.scale(1.6));
			LifeLeechTurretEntity turret = new LifeLeechTurretEntity(level, pos.x, player.getY(), pos.z, player.getUUID());
			level.addFreshEntity(turret);
			playSound(level, player, BloodSounds.LIFE_LEECH_ALT, 1.1f, 1.0f);
		} else {
			int count = multishot ? 2 : 1;
			for (int i = 0; i < count; i++) {
				LifeLeechOrbEntity orb = new LifeLeechOrbEntity(level, player);
				orb.setDamageMultiplier(powerMult);
				orb.setPiercing(piercingLevel);
				float yawOffset = multishot ? (i == 0 ? -4.0f : 4.0f) : 0.0f;
				orb.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0f, 2.2f, 1.5f);
				level.addFreshEntity(orb);
			}
			playSound(level, player, BloodSounds.LIFE_LEECH_FIRE, 1.0f, 0.95f + level.getRandom().nextFloat() * 0.1f);
		}
	}

	private String fireVoodooDoll(ServerLevel level, ServerPlayer player, boolean isAlt, float powerMult, int flameSecs, int piercingLevel) {
		if (isAlt) {
			playSound(level, player, BloodSounds.VOODOO_CHANT, 1.2f, 1.0f);
			Vec3 eye = player.getEyePosition();
			Vec3 look = player.getLookAngle().normalize();
			AABB box = player.getBoundingBox().inflate(18.0);
			List<LivingEntity> victims = level.getEntitiesOfClass(
					LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator()
			);
			DamageSource magic = level.damageSources().indirectMagic(player, player);
			for (LivingEntity victim : victims) {
				Vec3 to = victim.getEyePosition().subtract(eye);
				if (to.lengthSqr() > 1e-6 && to.normalize().dot(look) > 0.35) {
					BlockHitResult clip = level.clip(new ClipContext(
							eye, victim.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
					));
					if (clip.getType() != HitResult.Type.MISS) {
						continue;
					}
					victim.setInvulnerableTime(0);
					victim.hurtServer(level, magic, 14.0f * powerMult);
					victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
					if (flameSecs > 0) {
						victim.igniteForSeconds(flameSecs);
					}
					level.sendParticles(ParticleTypes.WITCH, victim.getX(), victim.getEyeY(), victim.getZ(), 18, 0.4, 0.6, 0.4, 0.1);
				}
			}
			return weaponType.getAltQav();
		} else {
			VoodooStabType stab = VoodooStabType.selectRandom(level.getRandom());
			List<LivingEntity> targets = HitscanHelper.findVoodooTargets(
					level, player, 24.0, 0.65, 1 + Math.max(0, piercingLevel)
			);
			if (!targets.isEmpty()) {
				playSound(level, player, stab.isCritical() ? BloodSounds.VOODOO_LAUGH : BloodSounds.VOODOO_STAB, stab.isCritical() ? 1.15f : 1.0f, 1.0f);
				DamageSource magic = level.damageSources().indirectMagic(player, player);
				for (LivingEntity target : targets) {
					target.setInvulnerableTime(0);
					target.hurtServer(level, magic, stab.getDamage() * powerMult);
					if (flameSecs > 0) {
						target.igniteForSeconds(flameSecs);
					}
					level.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getEyeY(), target.getZ(), stab.isCritical() ? 32 : 20, 0.3, 0.5, 0.3, 0.1);
					if (stab.isCritical()) {
						level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getEyeY(), target.getZ(), 16, 0.3, 0.4, 0.3, 0.15);
					}
				}
			} else {
				// Authentic Blood mechanic: stabbing the Voodoo Doll with no target hurts Caleb!
				player.hurtServer(level, level.damageSources().magic(), 2.0f);
				playSound(level, player, BloodSounds.VOODOO_LAUGH, 0.9f, 1.0f);
			}
			return stab.getQavName();
		}
	}

	public static Vec3 computeTommyAltSweepDirection(Vec3 look, Vec3 right, int step, int gunIndex) {
		double angleDeg = SWEEP_ANGLES_DEG[Math.floorMod(step, SWEEP_ANGLES_DEG.length)];
		if ((gunIndex & 1) == 1) {
			angleDeg = -angleDeg;
		}
		double rad = Math.toRadians(angleDeg);
		return look.scale(Math.cos(rad)).add(right.scale(Math.sin(rad))).normalize();
	}

	private static Vec3 computeRightVector(ServerPlayer player, Vec3 look) {
		Vec3 horiz = look.cross(new Vec3(0, 1, 0));
		return horiz.lengthSqr() > 1e-6
				? horiz.normalize()
				: Vec3.directionFromRotation(0.0f, player.getYRot() + 90.0f);
	}

	private static void playSound(ServerLevel level, ServerPlayer player, SoundEvent sound, float vol, float pitch) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, vol, pitch);
	}
}
