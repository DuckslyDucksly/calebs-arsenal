package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import com.bloodmc.weapon.RapidDamageBatcher;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Blood Tesla Cannon projectile.
 * Primary: rapid crackling electric bolt dealing lightning/magic damage.
 * Alt-fire (Overcharged): explodes in an electric shockwave + chains lightning to nearby mobs!
 */
public class TeslaBoltEntity extends ThrowableProjectile implements ItemSupplier {
	private static final EntityDataAccessor<Boolean> DATA_OVERCHARGED =
			SynchedEntityData.defineId(TeslaBoltEntity.class, EntityDataSerializers.BOOLEAN);

	private float damageMultiplier = 1.0f;
	private int igniteSeconds = 0;
	private int remainingPierces = 0;
	private final Set<Integer> piercedIds = new HashSet<>();

	public TeslaBoltEntity(EntityType<? extends TeslaBoltEntity> type, Level level) {
		super(type, level);
	}

	public TeslaBoltEntity(Level level, LivingEntity shooter, boolean overcharged) {
		super(BloodEntities.TESLA_BOLT, shooter.getX(), shooter.getEyeY() - 0.12, shooter.getZ(), level);
		this.setOwner(shooter);
		setOvercharged(overcharged);
	}

	public void setEnchantModifiers(float damageMultiplier, int igniteSeconds) {
		this.damageMultiplier = Math.max(0.1f, damageMultiplier);
		this.igniteSeconds = Math.max(0, igniteSeconds);
	}

	public void setPiercing(int piercingLevel) {
		this.remainingPierces = Math.max(0, piercingLevel);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_OVERCHARGED, false);
	}

	public boolean isOvercharged() {
		return this.entityData.get(DATA_OVERCHARGED);
	}

	private void setOvercharged(boolean overcharged) {
		this.entityData.set(DATA_OVERCHARGED, overcharged);
	}

	@Override
	protected double getDefaultGravity() {
		return 0.0;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.PROJ_TESLA);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
			if (isOvercharged()) {
				level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 0, 0.02, 0);
			}
		} else if (tickCount > 80) {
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
			if (isOvercharged()) {
				BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 3.0f, false, BloodSounds.TESLA_ALT);
				serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 50, 2.0, 1.5, 2.0, 0.25);
				// Chain lightning shock to all living entities within 6 blocks
				AABB zone = getBoundingBox().inflate(6.0);
				List<LivingEntity> shocked = serverLevel.getEntitiesOfClass(
						LivingEntity.class, zone, e -> e != getOwner() && e.isAlive()
				);
				for (LivingEntity target : shocked) {
					RapidDamageBatcher.queueDamage(
							serverLevel, target, damageSources().indirectMagic(this, getOwner()), 16.0f * damageMultiplier, net.minecraft.world.phys.Vec3.ZERO, igniteSeconds
					);
					serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getEyeY(), target.getZ(), 12, 0.3, 0.4, 0.3, 0.1);
				}
			} else {
				if (result instanceof EntityHitResult ehr) {
					Entity hit = ehr.getEntity();
					piercedIds.add(hit.getId());
					if (hit instanceof LivingEntity target) {
						RapidDamageBatcher.queueDamage(
								serverLevel, target, damageSources().indirectMagic(this, getOwner()), 8.0f * damageMultiplier, net.minecraft.world.phys.Vec3.ZERO, igniteSeconds
						);
					} else {
						hit.setInvulnerableTime(0);
						hit.hurtServer(serverLevel, damageSources().indirectMagic(this, getOwner()), 8.0f * damageMultiplier);
						if (igniteSeconds > 0) {
							hit.igniteForSeconds(igniteSeconds);
						}
					}
					serverLevel.playSound(null, getX(), getY(), getZ(), BloodSounds.TESLA_HIT, SoundSource.PLAYERS, 0.9f, 1.0f);
					serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.1);
					if (remainingPierces > 0) {
						remainingPierces--;
						return;
					}
				} else {
					serverLevel.playSound(null, getX(), getY(), getZ(), BloodSounds.TESLA_HIT, SoundSource.PLAYERS, 0.9f, 1.0f);
					serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.1);
				}
			}
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("Overcharged", isOvercharged());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		setOvercharged(in.getBooleanOr("Overcharged", false));
	}
}
