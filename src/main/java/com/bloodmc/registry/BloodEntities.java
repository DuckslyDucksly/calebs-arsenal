package com.bloodmc.registry;

import com.bloodmc.BloodMC;
import com.bloodmc.entity.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class BloodEntities {
	public static final EntityType<FlareProjectileEntity> FLARE_PROJECTILE = register(
			"flare_projectile",
			EntityType.Builder.<FlareProjectileEntity>of(FlareProjectileEntity::new, MobCategory.MISC)
					.sized(0.25f, 0.25f)
					.clientTrackingRange(6)
					.updateInterval(2)
	);

	public static final EntityType<NapalmProjectileEntity> NAPALM_PROJECTILE = register(
			"napalm_projectile",
			EntityType.Builder.<NapalmProjectileEntity>of(NapalmProjectileEntity::new, MobCategory.MISC)
					.sized(0.35f, 0.35f)
					.clientTrackingRange(6)
					.updateInterval(2)
	);

	public static final EntityType<TntBundleEntity> TNT_BUNDLE = register(
			"tnt_bundle",
			EntityType.Builder.<TntBundleEntity>of(TntBundleEntity::new, MobCategory.MISC)
					.sized(0.35f, 0.35f)
					.clientTrackingRange(6)
					.updateInterval(2)
	);

	public static final EntityType<ProximityTntEntity> PROXIMITY_TNT = register(
			"proximity_tnt",
			EntityType.Builder.<ProximityTntEntity>of(ProximityTntEntity::new, MobCategory.MISC)
					.sized(0.4f, 0.3f)
					.clientTrackingRange(6)
					.updateInterval(4)
	);

	public static final EntityType<RemoteTntEntity> REMOTE_TNT = register(
			"remote_tnt",
			EntityType.Builder.<RemoteTntEntity>of(RemoteTntEntity::new, MobCategory.MISC)
					.sized(0.4f, 0.3f)
					.clientTrackingRange(6)
					.updateInterval(4)
	);

	public static final EntityType<SprayFlameEntity> SPRAY_FLAME = register(
			"spray_flame",
			EntityType.Builder.<SprayFlameEntity>of(SprayFlameEntity::new, MobCategory.MISC)
					.sized(0.35f, 0.35f)
					.clientTrackingRange(5)
					.updateInterval(2)
	);

	public static final EntityType<TeslaBoltEntity> TESLA_BOLT = register(
			"tesla_bolt",
			EntityType.Builder.<TeslaBoltEntity>of(TeslaBoltEntity::new, MobCategory.MISC)
					.sized(0.35f, 0.35f)
					.clientTrackingRange(6)
					.updateInterval(2)
	);

	public static final EntityType<LifeLeechOrbEntity> LIFE_LEECH_ORB = register(
			"life_leech_orb",
			EntityType.Builder.<LifeLeechOrbEntity>of(LifeLeechOrbEntity::new, MobCategory.MISC)
					.sized(0.35f, 0.35f)
					.clientTrackingRange(6)
					.updateInterval(2)
	);

	public static final EntityType<LifeLeechTurretEntity> LIFE_LEECH_TURRET = register(
			"life_leech_turret",
			EntityType.Builder.<LifeLeechTurretEntity>of(LifeLeechTurretEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.3f)
					.clientTrackingRange(8)
					.updateInterval(4)
	);

	private BloodEntities() {}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		Identifier id = Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, name);
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void init() {
		// Triggers static registration
	}
}
