package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Blood Proximity Detonator mine.
 * Sticks to the ground, arms after 30 ticks (1.5s) with the iconic arming beep,
 * then detonates when any living entity approaches within 3 blocks!
 */
public class ProximityTntEntity extends ThrowableProjectile implements ItemSupplier {
	private static final EntityDataAccessor<Boolean> DATA_LANDED =
			SynchedEntityData.defineId(ProximityTntEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_ARMED =
			SynchedEntityData.defineId(ProximityTntEntity.class, EntityDataSerializers.BOOLEAN);

	private int armTimer = 30;
	private int lifeTicks = 0;

	public ProximityTntEntity(EntityType<? extends ProximityTntEntity> type, Level level) {
		super(type, level);
	}

	public ProximityTntEntity(Level level, LivingEntity shooter) {
		super(BloodEntities.PROXIMITY_TNT, shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(), level);
		this.setOwner(shooter);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_LANDED, false);
		builder.define(DATA_ARMED, false);
	}

	public boolean isLanded() {
		return this.entityData.get(DATA_LANDED);
	}

	private void setLanded(boolean landed) {
		this.entityData.set(DATA_LANDED, landed);
	}

	public boolean isArmed() {
		return this.entityData.get(DATA_ARMED);
	}

	private void setArmed(boolean armed) {
		this.entityData.set(DATA_ARMED, armed);
	}

	@Override
	protected double getDefaultGravity() {
		return isLanded() ? 0.0 : 0.045;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.PROXIMITY_DETONATOR);
	}

	@Override
	public void tick() {
		if (!isLanded()) {
			super.tick();
			return;
		}
		setDeltaMovement(Vec3.ZERO);
		lifeTicks++;

		if (level().isClientSide()) {
			if (isArmed() && lifeTicks % 15 == 0) {
				level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.25, getZ(), 0, 0.01, 0);
			}
			return;
		}

		if (!isArmed()) {
			armTimer--;
			if (armTimer <= 0) {
				setArmed(true);
				level().playSound(null, getX(), getY(), getZ(), BloodSounds.PROX_ARM, SoundSource.PLAYERS, 1.0f, 1.0f);
			}
			return;
		}

		// Scan for any living entity within 3.0 blocks
		if (lifeTicks % 4 == 0 && level() instanceof ServerLevel serverLevel) {
			AABB triggerZone = getBoundingBox().inflate(3.0);
			List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
					LivingEntity.class, triggerZone, e -> e.isAlive() && !e.isSpectator()
			);
			if (!nearby.isEmpty()) {
				serverLevel.playSound(null, getX(), getY(), getZ(), BloodSounds.PROX_DET, SoundSource.PLAYERS, 1.2f, 1.0f);
				BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 4.2f, false, BloodSounds.TNT_EXPLODE_LARGE);
				discard();
			}
		}

		// Despawn safety after 5 minutes
		if (lifeTicks > 6000) {
			discard();
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (level().isClientSide()) return;
		setLanded(true);
		setDeltaMovement(Vec3.ZERO);
		setPos(result.getLocation().add(0, 0.08, 0));
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (level().isClientSide() || result.getEntity() == getOwner()) return;
		if (level() instanceof ServerLevel serverLevel) {
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 4.2f, false, BloodSounds.TNT_EXPLODE_LARGE);
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("Landed", isLanded());
		out.putBoolean("Armed", isArmed());
		out.putInt("ArmTimer", armTimer);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		setLanded(in.getBooleanOr("Landed", false));
		setArmed(in.getBooleanOr("Armed", false));
		armTimer = in.getIntOr("ArmTimer", 30);
	}
}
