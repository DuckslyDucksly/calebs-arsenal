package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import com.bloodmc.weapon.RapidDamageBatcher;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Blood Life Leech cursed soul fireball projectile.
 */
public class LifeLeechOrbEntity extends ThrowableProjectile implements ItemSupplier {
	private float damageMultiplier = 1.0f;
	private int remainingPierces = 0;
	private final Set<Integer> piercedIds = new HashSet<>();

	public LifeLeechOrbEntity(EntityType<? extends LifeLeechOrbEntity> type, Level level) {
		super(type, level);
	}

	public LifeLeechOrbEntity(Level level, LivingEntity shooter) {
		super(BloodEntities.LIFE_LEECH_ORB, shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ(), level);
		this.setOwner(shooter);
	}

	public LifeLeechOrbEntity(Level level, double x, double y, double z, Entity owner) {
		super(BloodEntities.LIFE_LEECH_ORB, x, y, z, level);
		this.setOwner(owner);
	}

	public void setDamageMultiplier(float damageMultiplier) {
		this.damageMultiplier = Math.max(0.1f, damageMultiplier);
	}

	public void setPiercing(int piercingLevel) {
		this.remainingPierces = Math.max(0, piercingLevel);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	protected double getDefaultGravity() {
		return 0.0;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.PROJ_SOUL);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 0, 0.01, 0);
			level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
		} else if (tickCount > 90) {
			discard();
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level().isClientSide()) return;
		if (result instanceof EntityHitResult ehr) {
			if (ehr.getEntity() == getOwner() || piercedIds.contains(ehr.getEntity().getId())) {
				return;
			}
		}
		if (level() instanceof ServerLevel serverLevel) {
			if (result instanceof EntityHitResult ehr) {
				Entity hit = ehr.getEntity();
				piercedIds.add(hit.getId());
				if (hit instanceof LivingEntity target) {
					RapidDamageBatcher.queueDamage(
							serverLevel, target, damageSources().indirectMagic(this, getOwner()), 10.0f * damageMultiplier, Vec3.ZERO, 3
					);
				} else {
					hit.setInvulnerableTime(0);
					hit.hurtServer(serverLevel, damageSources().indirectMagic(this, getOwner()), 10.0f * damageMultiplier);
					hit.igniteForSeconds(3.0f);
				}
				serverLevel.playSound(null, getX(), getY(), getZ(), BloodSounds.LIFE_LEECH_HIT, SoundSource.PLAYERS, 0.9f, 1.0f);
				serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 10, 0.25, 0.25, 0.25, 0.08);
				if (remainingPierces > 0) {
					remainingPierces--;
					return;
				}
			} else {
				serverLevel.playSound(null, getX(), getY(), getZ(), BloodSounds.LIFE_LEECH_HIT, SoundSource.PLAYERS, 0.9f, 1.0f);
				serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 10, 0.25, 0.25, 0.25, 0.08);
			}
		}
		discard();
	}
}
