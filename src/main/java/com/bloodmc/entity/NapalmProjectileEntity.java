package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * Blood Napalm Launcher projectile.
 * Primary: blazing fireball that detonates in a huge incendiary blast.
 * Alt-fire (Cluster): explodes and splits into 4 bouncing napalm sub-munitions!
 */
public class NapalmProjectileEntity extends ThrowableProjectile implements ItemSupplier {
	private boolean cluster = false;
	private boolean subMunition = false;
	private float powerMultiplier = 1.0f;

	public NapalmProjectileEntity(EntityType<? extends NapalmProjectileEntity> type, Level level) {
		super(type, level);
	}

	public NapalmProjectileEntity(Level level, LivingEntity shooter, boolean cluster, boolean subMunition) {
		super(BloodEntities.NAPALM_PROJECTILE, shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(), level);
		this.setOwner(shooter);
		this.cluster = cluster;
		this.subMunition = subMunition;
	}

	public void setPowerMultiplier(float powerMultiplier) {
		this.powerMultiplier = Math.max(0.1f, powerMultiplier);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	protected double getDefaultGravity() {
		return subMunition ? 0.05 : 0.025;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.PROJ_NAPALM);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0.02, 0);
			level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 0, 0.03, 0);
		} else if (tickCount > 100) {
			explodeNapalm();
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level().isClientSide()) return;
		if (result instanceof EntityHitResult ehr && ehr.getEntity() == getOwner()) {
			return;
		}
		explodeNapalm();
	}

	private void explodeNapalm() {
		if (level() instanceof ServerLevel serverLevel) {
			float power = (subMunition ? 2.2f : (cluster ? 3.5f : 3.0f)) * powerMultiplier;
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), power, true, BloodSounds.NAPALM_EXPLODE);
			serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 32, 1.2, 0.8, 1.2, 0.15);

			// Ignite nearby living entities
			AABB area = getBoundingBox().inflate(power + 1.5);
			List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, area);
			for (LivingEntity victim : victims) {
				victim.igniteForSeconds(6.0f);
			}

			// Ignite terrain only if blood_weapons_griefing is true
			if (BloodGameRules.isGriefingEnabled(serverLevel)) {
				BlockPos center = blockPosition();
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (random.nextFloat() < 0.45f) {
							BloodGameRules.tryPlaceFire(serverLevel, center.offset(dx, 0, dz));
						}
					}
				}
			}

			// Cluster alt-fire spawns 4 bouncing napalm sub-munitions
			if (cluster && !subMunition) {
				LivingEntity owner = getOwner() instanceof LivingEntity le ? le : null;
				for (int i = 0; i < 4; i++) {
					double angle = (Math.PI * 0.5 * i) + random.nextDouble() * 0.5;
					NapalmProjectileEntity sub = new NapalmProjectileEntity(BloodEntities.NAPALM_PROJECTILE, serverLevel);
					sub.setPos(getX(), getY() + 0.4, getZ());
					if (owner != null) sub.setOwner(owner);
					sub.subMunition = true;
					sub.shoot(Math.cos(angle), 0.58, Math.sin(angle), 0.58f, 5.0f);
					serverLevel.addFreshEntity(sub);
				}
			}
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("Cluster", cluster);
		out.putBoolean("SubMunition", subMunition);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		cluster = in.getBooleanOr("Cluster", false);
		subMunition = in.getBooleanOr("SubMunition", false);
	}
}
