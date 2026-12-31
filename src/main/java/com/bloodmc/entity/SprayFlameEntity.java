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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Blood Aerosol Can projectile.
 * Primary: short-range flaming aerosol burst that ignites enemies (and blocks if griefing enabled).
 * Alt-fire (thrown lit aerosol can): explodes in an incendiary ring of fire!
 */
public class SprayFlameEntity extends ThrowableProjectile implements ItemSupplier {
	private static final EntityDataAccessor<Boolean> DATA_THROWN_CAN =
			SynchedEntityData.defineId(SprayFlameEntity.class, EntityDataSerializers.BOOLEAN);

	private float damageMultiplier = 1.0f;
	private int remainingPierces = 0;
	private final Set<Integer> piercedIds = new HashSet<>();

	public SprayFlameEntity(EntityType<? extends SprayFlameEntity> type, Level level) {
		super(type, level);
	}

	public SprayFlameEntity(Level level, LivingEntity shooter, boolean thrownCan) {
		super(BloodEntities.SPRAY_FLAME, shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(), level);
		this.setOwner(shooter);
		setThrownCan(thrownCan);
	}

	public void setDamageMultiplier(float damageMultiplier) {
		this.damageMultiplier = Math.max(0.1f, damageMultiplier);
	}

	public void setPiercing(int piercingLevel) {
		this.remainingPierces = Math.max(0, piercingLevel);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_THROWN_CAN, false);
	}

	public boolean isThrownCan() {
		return this.entityData.get(DATA_THROWN_CAN);
	}

	private void setThrownCan(boolean thrownCan) {
		this.entityData.set(DATA_THROWN_CAN, thrownCan);
	}

	@Override
	protected double getDefaultGravity() {
		return isThrownCan() ? 0.045 : 0.004;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(isThrownCan() ? BloodItems.AEROSOL_CAN : BloodItems.PROJ_NAPALM);
	}

	@Override
	public void tick() {
		super.tick();
		boolean thrownCan = isThrownCan();
		if (level().isClientSide()) {
			level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(),
					(random.nextDouble() - 0.5) * 0.08, 0.03, (random.nextDouble() - 0.5) * 0.08);
			if (thrownCan) {
				level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.15, getZ(), 0, 0.04, 0);
			}
		} else {
			int maxTicks = thrownCan ? 60 : 12;
			if (tickCount >= maxTicks) {
				if (thrownCan) {
					explodeCan();
				} else {
					discard();
				}
			}
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (level().isClientSide()) return;
		Entity hit = result.getEntity();
		if (hit == getOwner() || piercedIds.contains(hit.getId())) return;

		if (isThrownCan()) {
			explodeCan();
		} else if (level() instanceof ServerLevel serverLevel) {
			piercedIds.add(hit.getId());
			if (hit instanceof LivingEntity target) {
				DamageSource src = getOwner() instanceof Player p
						? damageSources().playerAttack(p)
						: damageSources().onFire();
				RapidDamageBatcher.queueDamage(serverLevel, target, src, 4.5f * damageMultiplier, Vec3.ZERO, 4);
			} else {
				hit.igniteForSeconds(4.0f);
			}
			if (remainingPierces > 0) {
				remainingPierces--;
				return;
			}
			discard();
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (level().isClientSide()) return;
		if (isThrownCan()) {
			explodeCan();
		} else {
			if (level() instanceof ServerLevel serverLevel) {
				BlockPos adj = result.getBlockPos().relative(result.getDirection());
				BloodGameRules.tryPlaceFire(serverLevel, adj);
			}
			discard();
		}
	}

	private void explodeCan() {
		if (level() instanceof ServerLevel serverLevel) {
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 3.2f, true, BloodSounds.NAPALM_EXPLODE);
			serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), 40, 1.5, 0.6, 1.5, 0.12);
			AABB area = getBoundingBox().inflate(4.0);
			List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, area);
			for (LivingEntity le : targets) {
				le.igniteForSeconds(7.0f);
			}
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("ThrownCan", isThrownCan());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		setThrownCan(in.getBooleanOr("ThrownCan", false));
	}
}
