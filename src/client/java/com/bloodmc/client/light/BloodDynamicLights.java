package com.bloodmc.client.light;

import com.bloodmc.client.config.BloodClientConfig;
import com.bloodmc.entity.*;
import com.bloodmc.weapon.BloodWeaponItem;
import com.bloodmc.weapon.BloodWeaponType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * 100% client-side dynamic lighting for BloodMC:
 * - Muzzle flashes when firing light-emitting Blood weapons
 * - Glowing projectiles in flight (Flares, Napalm, Aerosol flames, Tesla bolts, Life Leech orbs & turret, TNT fuses)
 * - Automatic fading impact/explosion flashes when projectiles or explosives detonate
 */
public final class BloodDynamicLights {
	public record LightSource(double x, double y, double z, int level) {}

	private static final class TempFlash {
		final double x;
		final double y;
		final double z;
		final int peakLevel;
		final int maxTicks;
		int remainingTicks;

		TempFlash(double x, double y, double z, int peakLevel, int ticks) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.peakLevel = peakLevel;
			this.maxTicks = Math.max(1, ticks);
			this.remainingTicks = Math.max(1, ticks);
		}

		int currentLevel() {
			return Math.clamp(Math.round(peakLevel * (remainingTicks / (float) maxTicks)), 0, 15);
		}
	}

	private record TrackedEntity(double x, double y, double z, int impactLevel, int impactTicks) {}

	private static volatile List<LightSource> activeLights = List.of();
	private static final List<TempFlash> TEMP_FLASHES = new ArrayList<>();
	private static final Map<Integer, TrackedEntity> TRACKED_ENTITIES = new HashMap<>();
	private static Set<SectionPos> previousSections = new HashSet<>();
	private static long lastStateSignature = 0L;

	private BloodDynamicLights() {}

	public static boolean hasActiveLights() {
		return !activeLights.isEmpty();
	}

	public static void onWeaponFired(@Nullable Player player, String qavName) {
		if (player == null || qavName == null || !BloodClientConfig.isDynamicLightsEnabled()) {
			return;
		}
		int[] spec = muzzleFlashSpec(qavName);
		if (spec == null) {
			return;
		}
		Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(0.9));
		TEMP_FLASHES.add(new TempFlash(pos.x, pos.y, pos.z, spec[0], spec[1]));
	}

	private static int @Nullable [] muzzleFlashSpec(String qavName) {
		return switch (qavName) {
			case "flarfir2", "flar2f", "flar2fir" -> new int[]{14, 4};
			case "shotf1", "shotf2", "2shotfir" -> new int[]{13, 3};
			case "shotf3", "2shotf2" -> new int[]{15, 4};
			case "tomfire", "2tomfire", "tomspred", "2tomalt" -> new int[]{13, 2};
			case "napfire", "2napfire", "2napfir2" -> new int[]{15, 5};
			case "canfire" -> new int[]{13, 3};
			case "sgunfir1", "2sgunfir" -> new int[]{13, 3};
			case "sgunfir4", "2sgunalt" -> new int[]{8, 22};
			case "stafire1", "stafire4" -> new int[]{11, 3};
			default -> null;
		};
	}

	public static void tick(@Nullable ClientLevel level) {
		if (level == null || !BloodClientConfig.isDynamicLightsEnabled()) {
			clear(level);
			return;
		}

		// 1. Advance and prune temporary muzzle / impact flashes
		Iterator<TempFlash> flashIt = TEMP_FLASHES.iterator();
		while (flashIt.hasNext()) {
			TempFlash flash = flashIt.next();
			flash.remainingTicks--;
			if (flash.remainingTicks <= 0) {
				flashIt.remove();
			}
		}

		// 2. Scan active BloodMC entities and detect impacts/detonations from disappeared entities
		List<LightSource> nextLights = new ArrayList<>();
		for (TempFlash flash : TEMP_FLASHES) {
			int lvl = flash.currentLevel();
			if (lvl > 0) {
				nextLights.add(new LightSource(flash.x, flash.y, flash.z, lvl));
			}
		}

		Map<Integer, TrackedEntity> nextTracked = new HashMap<>();
		for (Entity entity : level.entitiesForRendering()) {
			if (!entity.isAlive()) {
				continue;
			}
			if (entity instanceof Player holder && !holder.isSpectator()) {
				int lighterLevel = heldLighterLevel(holder);
				if (lighterLevel > 0) {
					Vec3 pos = holder.getEyePosition().add(holder.getLookAngle().scale(0.45)).add(0.0, -0.25, 0.0);
					nextLights.add(new LightSource(pos.x, pos.y, pos.z, lighterLevel));
				}
				continue;
			}
			int activeLevel = 0;
			int impactLevel = 0;
			int impactTicks = 0;
			if (entity instanceof FlareProjectileEntity) {
				activeLevel = 15;
				impactLevel = 15;
				impactTicks = 6;
			} else if (entity instanceof NapalmProjectileEntity) {
				activeLevel = 15;
				impactLevel = 15;
				impactTicks = 8;
			} else if (entity instanceof SprayFlameEntity) {
				activeLevel = 13;
				impactLevel = 14;
				impactTicks = 5;
			} else if (entity instanceof TeslaBoltEntity tesla) {
				activeLevel = tesla.isOvercharged() ? 15 : 12;
				impactLevel = tesla.isOvercharged() ? 15 : 13;
				impactTicks = 6;
			} else if (entity instanceof LifeLeechOrbEntity) {
				activeLevel = 11;
				impactLevel = 12;
				impactTicks = 3;
			} else if (entity instanceof LifeLeechTurretEntity) {
				activeLevel = 10;
			} else if (entity instanceof TntBundleEntity) {
				activeLevel = 9;
				impactLevel = 15;
				impactTicks = 8;
			} else if (entity instanceof ProximityTntEntity || entity instanceof RemoteTntEntity) {
				activeLevel = 0;
				impactLevel = 15;
				impactTicks = 8;
			} else {
				continue;
			}

			double ex = entity.getX();
			double ey = entity.getY() + entity.getBbHeight() * 0.5;
			double ez = entity.getZ();
			if (activeLevel > 0) {
				nextLights.add(new LightSource(ex, ey, ez, activeLevel));
			}
			if (impactLevel > 0) {
				nextTracked.put(entity.getId(), new TrackedEntity(ex, ey, ez, impactLevel, impactTicks));
			}
		}

		// Spawn impact/explosion flash for any tracked projectile/explosive that disappeared near the player
		Player player = Minecraft.getInstance().player;
		for (Map.Entry<Integer, TrackedEntity> entry : TRACKED_ENTITIES.entrySet()) {
			if (!nextTracked.containsKey(entry.getKey())) {
				TrackedEntity prev = entry.getValue();
				if (player == null || player.distanceToSqr(prev.x, prev.y, prev.z) <= 64.0 * 64.0) {
					TempFlash impact = new TempFlash(prev.x, prev.y, prev.z, prev.impactLevel, prev.impactTicks);
					TEMP_FLASHES.add(impact);
					nextLights.add(new LightSource(prev.x, prev.y, prev.z, prev.impactLevel));
				}
			}
		}
		TRACKED_ENTITIES.clear();
		TRACKED_ENTITIES.putAll(nextTracked);

		// 3. Publish immutable snapshot and dirty affected sections only when light state changes
		activeLights = nextLights.isEmpty() ? List.of() : List.copyOf(nextLights);

		Set<SectionPos> currentSections = new HashSet<>();
		long signature = 17L;
		for (LightSource src : activeLights) {
			signature = signature * 31L + Math.round(src.x * 2.0);
			signature = signature * 31L + Math.round(src.y * 2.0);
			signature = signature * 31L + Math.round(src.z * 2.0);
			signature = signature * 31L + src.level;

			int r = src.level;
			int minX = SectionPos.blockToSectionCoord(Math.floor(src.x - r));
			int maxX = SectionPos.blockToSectionCoord(Math.floor(src.x + r));
			int minY = SectionPos.blockToSectionCoord(Math.floor(src.y - r));
			int maxY = SectionPos.blockToSectionCoord(Math.floor(src.y + r));
			int minZ = SectionPos.blockToSectionCoord(Math.floor(src.z - r));
			int maxZ = SectionPos.blockToSectionCoord(Math.floor(src.z + r));
			for (int sx = minX; sx <= maxX; sx++) {
				for (int sy = minY; sy <= maxY; sy++) {
					for (int sz = minZ; sz <= maxZ; sz++) {
						currentSections.add(SectionPos.of(sx, sy, sz));
					}
				}
			}
		}

		if (signature != lastStateSignature || !currentSections.equals(previousSections)) {
			lastStateSignature = signature;
			Set<SectionPos> toDirty = new HashSet<>(previousSections);
			toDirty.addAll(currentSections);
			for (SectionPos sec : toDirty) {
				level.setSectionDirtyWithNeighbors(sec.x(), sec.y(), sec.z());
			}
			previousSections = currentSections;
		}
	}

	private static int heldLighterLevel(Player player) {
		ItemStack main = player.getMainHandItem();
		if (main.getItem() instanceof BloodWeaponItem weapon) {
			BloodWeaponType type = weapon.getWeaponType();
			if (type == BloodWeaponType.TNT_BUNDLE || type == BloodWeaponType.AEROSOL_CAN) {
				return 10;
			}
		}
		return 0;
	}

	public static void clear(@Nullable ClientLevel level) {
		TEMP_FLASHES.clear();
		TRACKED_ENTITIES.clear();
		activeLights = List.of();
		lastStateSignature = 0L;
		if (level != null && !previousSections.isEmpty()) {
			for (SectionPos sec : previousSections) {
				level.setSectionDirtyWithNeighbors(sec.x(), sec.y(), sec.z());
			}
		}
		previousSections = new HashSet<>();
	}

	public static int getDynamicLight(BlockPos pos) {
		List<LightSource> sources = activeLights;
		if (sources.isEmpty()) {
			return 0;
		}
		return computeLightLevel(pos.getX(), pos.getY(), pos.getZ(), sources);
	}

	public static int computeLightLevel(int px, int py, int pz, List<LightSource> sources) {
		int maxLight = 0;
		double cx = px + 0.5;
		double cy = py + 0.5;
		double cz = pz + 0.5;
		for (int i = 0, n = sources.size(); i < n; i++) {
			LightSource src = sources.get(i);
			double dx = cx - src.x;
			double dy = cy - src.y;
			double dz = cz - src.z;
			double distSq = dx * dx + dy * dy + dz * dz;
			double maxDist = src.level;
			if (distSq >= maxDist * maxDist) {
				continue;
			}
			int lvl = (int) Math.round(src.level - Math.sqrt(distSq));
			if (lvl > maxLight) {
				maxLight = Math.min(15, lvl);
				if (maxLight == 15) {
					return 15;
				}
			}
		}
		return maxLight;
	}
}
