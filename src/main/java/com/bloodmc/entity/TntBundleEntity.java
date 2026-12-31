package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Blood TNT Bundle projectile.
 * Primary: bounces off walls/floors and detonates when fuse expires (or on direct mob hit).
 * Alt-fire: detonates immediately on first impact!
 */
public class TntBundleEntity extends ThrowableProjectile implements ItemSupplier {
	private int fuseTicks = 50;
	private boolean impactDetonate = false;

	public TntBundleEntity(EntityType<? extends TntBundleEntity> type, Level level) {
		super(type, level);
	}

	public TntBundleEntity(Level level, LivingEntity shooter, int fuseTicks, boolean impactDetonate) {
		super(BloodEntities.TNT_BUNDLE, shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(), level);
		this.setOwner(shooter);
		this.fuseTicks = fuseTicks;
		this.impactDetonate = impactDetonate;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	protected double getDefaultGravity() {
		return 0.045;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.TNT_BUNDLE);
	}

	@Override
	public void tick() {
		if (!level().isClientSide() && isSubmergedInWater()) {
			fizzleOut();
			return;
		}
		super.tick();
		if (isRemoved()) {
			return;
		}
		if (level().isClientSide()) {
			if (isSubmergedInWater()) {
				level().addParticle(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 0, 0.05, 0);
				level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0.04, 0);
			} else {
				level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0.04, 0);
				level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), 0, 0.02, 0);
			}
		} else {
			if (isSubmergedInWater()) {
				fizzleOut();
				return;
			}
			fuseTicks--;
			if (fuseTicks <= 0) {
				detonate();
			}
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (level().isClientSide()) return;
		if (result.getEntity() == getOwner()) return;
		if (isSubmergedInWater() || result.getEntity().isInWater()) {
			fizzleOut();
			return;
		}
		detonate();
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (level().isClientSide()) return;
		if (isSubmergedInWater() || isWaterAt(BlockPos.containing(result.getLocation())) || isWaterAt(result.getBlockPos().relative(result.getDirection()))) {
			fizzleOut();
			return;
		}
		if (impactDetonate) {
			detonate();
			return;
		}
		// Bounce with damping
		Vec3 vel = getDeltaMovement();
		Direction face = result.getDirection();
		double bx = face.getAxis() == Direction.Axis.X ? -vel.x * 0.45 : vel.x * 0.65;
		double by = face.getAxis() == Direction.Axis.Y ? -vel.y * 0.35 : vel.y * 0.65;
		double bz = face.getAxis() == Direction.Axis.Z ? -vel.z * 0.45 : vel.z * 0.65;
		if (Math.abs(by) < 0.06 && face == Direction.UP) {
			by = 0.0;
			bx *= 0.4;
			bz *= 0.4;
		}
		setDeltaMovement(bx, by, bz);
	}

	private boolean isSubmergedInWater() {
		return isInWater() || isWaterAt(blockPosition());
	}

	private boolean isWaterAt(BlockPos pos) {
		return level().getFluidState(pos).is(FluidTags.WATER);
	}

	private void fizzleOut() {
		if (level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 12, 0.25, 0.25, 0.25, 0.04);
			serverLevel.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 10, 0.3, 0.3, 0.3, 0.08);
			serverLevel.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 4, 0.15, 0.15, 0.15, 0.02);
			serverLevel.playSound(null, getX(), getY(), getZ(), BloodSounds.TNT_FIZZLE, SoundSource.NEUTRAL, 0.9f, 1.0f);
		}
		discard();
	}

	private void detonate() {
		if (isSubmergedInWater()) {
			fizzleOut();
			return;
		}
		if (level() instanceof ServerLevel serverLevel) {
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 4.2f, false, BloodSounds.TNT_EXPLODE_LARGE);
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putInt("FuseTicks", fuseTicks);
		out.putBoolean("ImpactDetonate", impactDetonate);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		fuseTicks = in.getIntOr("FuseTicks", 50);
		impactDetonate = in.getBooleanOr("ImpactDetonate", false);
	}
}
