package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import com.bloodmc.weapon.RapidDamageBatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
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
import org.jetbrains.annotations.Nullable;

/**
 * Blood Flare Pistol projectile.
 * Primary: sticks to an enemy or block, burns for ~2.5s dealing continuous fire damage, then explodes!
 * Alt-fire (Starburst): bursts on impact into 8 radiating burning flares!
 */
public class FlareProjectileEntity extends ThrowableProjectile implements ItemSupplier {
	private static final EntityDataAccessor<Boolean> DATA_STUCK =
			SynchedEntityData.defineId(FlareProjectileEntity.class, EntityDataSerializers.BOOLEAN);

	private boolean starburst = false;
	private boolean subFlare = false;
	private float damageMultiplier = 1.0f;
	private int stuckTicks = 0;
	private int stuckEntityId = -1;
	private Vec3 stuckOffset = Vec3.ZERO;

	public FlareProjectileEntity(EntityType<? extends FlareProjectileEntity> type, Level level) {
		super(type, level);
	}

	public FlareProjectileEntity(Level level, LivingEntity shooter, boolean starburst) {
		super(BloodEntities.FLARE_PROJECTILE, shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ(), level);
		this.setOwner(shooter);
		this.starburst = starburst;
	}

	public void setDamageMultiplier(float damageMultiplier) {
		this.damageMultiplier = Math.max(0.1f, damageMultiplier);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_STUCK, false);
	}

	public boolean isStuck() {
		return this.entityData.get(DATA_STUCK);
	}

	private void setStuck(boolean stuck) {
		this.entityData.set(DATA_STUCK, stuck);
	}

	@Override
	protected double getDefaultGravity() {
		if (isStuck()) {
			return 0.0;
		}
		return subFlare ? 0.04 : 0.008;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.PROJ_FLARE);
	}

	@Override
	public void tick() {
		if (isStuck()) {
			this.setDeltaMovement(Vec3.ZERO);
			if (!level().isClientSide() && stuckEntityId != -1) {
				Entity target = level().getEntity(stuckEntityId);
				if (target != null && target.isAlive()) {
					this.setPos(target.getX() + stuckOffset.x, target.getY() + target.getBbHeight() * 0.6, target.getZ() + stuckOffset.z);
					target.igniteForSeconds(3.0f);
				} else {
					stuckEntityId = -1;
				}
			}
			stuckTicks++;
			if (level().isClientSide()) {
				level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0.04, 0);
				level().addParticle(ParticleTypes.LAVA, getX(), getY(), getZ(), 0, 0.02, 0);
			} else if (stuckTicks >= 45) {
				detonate();
			}
			return;
		}

		super.tick();
		if (level().isClientSide()) {
			level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0.01, 0);
			level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0.01, 0);
		} else if (tickCount > 120) {
			detonate();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		super.onHitEntity(result);
		if (level().isClientSide()) return;
		Entity hit = result.getEntity();
		if (hit == getOwner()) return;

		if (level() instanceof ServerLevel serverLevel) {
			float dmg = (starburst ? 8.0f : 6.0f) * damageMultiplier;
			if (hit instanceof LivingEntity target) {
				RapidDamageBatcher.queueDamage(
						serverLevel, target, damageSources().indirectMagic(this, getOwner()), dmg, Vec3.ZERO, 5
				);
			} else {
				hit.setInvulnerableTime(0);
				hit.hurtServer(serverLevel, damageSources().indirectMagic(this, getOwner()), dmg);
				hit.igniteForSeconds(5.0f);
			}
		}
		if (starburst) {
			burstStarburst();
		} else {
			setStuck(true);
			stuckEntityId = hit.getId();
			stuckOffset = new Vec3(
					(random.nextDouble() - 0.5) * 0.3,
					0.0,
					(random.nextDouble() - 0.5) * 0.3
			);
			setDeltaMovement(Vec3.ZERO);
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		super.onHitBlock(result);
		if (level().isClientSide()) return;
		if (starburst) {
			burstStarburst();
		} else {
			setStuck(true);
			setDeltaMovement(Vec3.ZERO);
			setPos(result.getLocation());
			if (level() instanceof ServerLevel serverLevel) {
				BlockPos adjacent = result.getBlockPos().relative(result.getDirection());
				BloodGameRules.tryPlaceFire(serverLevel, adjacent);
			}
		}
	}

	private void burstStarburst() {
		if (level() instanceof ServerLevel serverLevel) {
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 2.2f, true, BloodSounds.NAPALM_EXPLODE);
			LivingEntity owner = getOwner() instanceof LivingEntity le ? le : null;
			for (int i = 0; i < 8; i++) {
				double angle = (Math.PI * 2.0 * i) / 8.0;
				FlareProjectileEntity sub = new FlareProjectileEntity(BloodEntities.FLARE_PROJECTILE, serverLevel);
				sub.setPos(getX(), getY() + 0.2, getZ());
				if (owner != null) sub.setOwner(owner);
				sub.subFlare = true;
				sub.shoot(Math.cos(angle), 0.55, Math.sin(angle), 0.55f, 4.0f);
				serverLevel.addFreshEntity(sub);
			}
		}
		discard();
	}

	private void detonate() {
		if (level() instanceof ServerLevel serverLevel) {
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 1.8f, true, BloodSounds.TNT_EXPLODE);
			serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 18, 0.5, 0.5, 0.5, 0.12);
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("Starburst", starburst);
		out.putBoolean("SubFlare", subFlare);
		out.putBoolean("Stuck", isStuck());
		out.putInt("StuckTicks", stuckTicks);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		starburst = in.getBooleanOr("Starburst", false);
		subFlare = in.getBooleanOr("SubFlare", false);
		setStuck(in.getBooleanOr("Stuck", false));
		stuckTicks = in.getIntOr("StuckTicks", 0);
	}
}
