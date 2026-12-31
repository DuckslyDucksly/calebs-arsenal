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
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Blood Remote TNT charge.
 * Sticks to surfaces and waits until the owner triggers Remote Detonator Alt-Fire!
 */
public class RemoteTntEntity extends ThrowableProjectile implements ItemSupplier {
	private static final EntityDataAccessor<Boolean> DATA_LANDED =
			SynchedEntityData.defineId(RemoteTntEntity.class, EntityDataSerializers.BOOLEAN);

	private int lifeTicks = 0;
	private float powerMultiplier = 1.0f;
	private boolean incendiary = false;

	public RemoteTntEntity(EntityType<? extends RemoteTntEntity> type, Level level) {
		super(type, level);
	}

	public RemoteTntEntity(Level level, LivingEntity shooter) {
		super(BloodEntities.REMOTE_TNT, shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(), level);
		this.setOwner(shooter);
	}

	public void setEnchantModifiers(float powerMultiplier, boolean incendiary) {
		this.powerMultiplier = Math.max(0.1f, powerMultiplier);
		this.incendiary = incendiary;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_LANDED, false);
	}

	public boolean isLanded() {
		return this.entityData.get(DATA_LANDED);
	}

	private void setLanded(boolean landed) {
		this.entityData.set(DATA_LANDED, landed);
	}

	@Override
	protected double getDefaultGravity() {
		return isLanded() ? 0.0 : 0.045;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.REMOTE_DETONATOR);
	}

	@Override
	public void tick() {
		if (!isLanded()) {
			super.tick();
			return;
		}
		setDeltaMovement(Vec3.ZERO);
		lifeTicks++;
		if (level().isClientSide() && lifeTicks % 20 == 0) {
			level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.2, getZ(), 0, 0.02, 0);
		}
		if (!level().isClientSide() && lifeTicks > 12000) {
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

	public void detonateNow() {
		if (level() instanceof ServerLevel serverLevel) {
			BloodGameRules.explode(serverLevel, getOwner(), getX(), getY(), getZ(), 4.5f * powerMultiplier, incendiary, BloodSounds.TNT_EXPLODE_LARGE);
		}
		discard();
	}

	/**
	 * Detonates every active RemoteTntEntity owned by {@code ownerId} in {@code level}.
	 * Returns the number of charges detonated.
	 */
	public static int detonateAllFor(ServerLevel level, UUID ownerId) {
		List<RemoteTntEntity> toDetonate = new ArrayList<>();
		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof RemoteTntEntity remote && remote.isAlive()) {
				Entity owner = remote.getOwner();
				if (owner != null && ownerId.equals(owner.getUUID())) {
					toDetonate.add(remote);
				}
			}
		}
		for (RemoteTntEntity remote : toDetonate) {
			remote.detonateNow();
		}
		return toDetonate.size();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putBoolean("Landed", isLanded());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		setLanded(in.getBooleanOr("Landed", false));
	}
}
