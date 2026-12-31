package com.bloodmc.entity;

import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Blood Life Leech Alt-Fire Sentry Turret!
 * Stands on the ground and autonomously fires cursed soul orbs at hostile mobs within 20 blocks for 30 seconds.
 */
public class LifeLeechTurretEntity extends Entity implements ItemSupplier {
	private int remainingTicks = 600; // 30 seconds
	private int fireCooldown = 0;
	private UUID ownerUuid;

	public LifeLeechTurretEntity(EntityType<? extends LifeLeechTurretEntity> type, Level level) {
		super(type, level);
	}

	public LifeLeechTurretEntity(Level level, double x, double y, double z, UUID ownerUuid) {
		super(BloodEntities.LIFE_LEECH_TURRET, level);
		this.setPos(x, y, z);
		this.ownerUuid = ownerUuid;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public ItemStack getItem() {
		return new ItemStack(BloodItems.LIFE_LEECH);
	}

	@Override
	public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			if (tickCount % 6 == 0) {
				level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.15, getZ(), 0, 0.03, 0);
			}
			return;
		}

		remainingTicks--;
		if (remainingTicks <= 0) {
			if (level() instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.8, getZ(), 16, 0.3, 0.5, 0.3, 0.05);
			}
			discard();
			return;
		}

		if (fireCooldown > 0) {
			fireCooldown--;
			return;
		}

		if (level() instanceof ServerLevel serverLevel) {
			Vec3 origin = new Vec3(getX(), getY() + 1.05, getZ());
			AABB scan = getBoundingBox().inflate(20.0);
			List<LivingEntity> hostiles = serverLevel.getEntitiesOfClass(
					LivingEntity.class,
					scan,
					e -> {
						if (!e.isAlive() || !(e instanceof Enemy) || e.isSpectator()) return false;
						BlockHitResult clip = serverLevel.clip(new ClipContext(
								origin, e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this
						));
						return clip.getType() == HitResult.Type.MISS;
					}
			);
			hostiles.stream()
					.min(Comparator.comparingDouble(e -> e.distanceToSqr(this)))
					.ifPresent(target -> {
						Vec3 dir = target.getEyePosition().subtract(origin).normalize();
						Entity owner = ownerUuid != null ? serverLevel.getEntity(ownerUuid) : null;
						LifeLeechOrbEntity orb = new LifeLeechOrbEntity(serverLevel, origin.x, origin.y, origin.z, owner);
						orb.shoot(dir.x, dir.y, dir.z, 1.8f, 2.0f);
						serverLevel.addFreshEntity(orb);
						serverLevel.playSound(null, origin.x, origin.y, origin.z, BloodSounds.LIFE_LEECH_FIRE, SoundSource.PLAYERS, 0.9f, 1.05f);
						fireCooldown = 10;
					});
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		out.putInt("RemainingTicks", remainingTicks);
		if (ownerUuid != null) {
			out.putString("OwnerUuid", ownerUuid.toString());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		remainingTicks = in.getIntOr("RemainingTicks", 600);
		String raw = in.getStringOr("OwnerUuid", "");
		if (!raw.isEmpty()) {
			try {
				ownerUuid = UUID.fromString(raw);
			} catch (IllegalArgumentException ignored) {
				ownerUuid = null;
			}
		}
	}
}
