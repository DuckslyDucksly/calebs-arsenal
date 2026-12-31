package com.bloodmc.client.anim;

import com.bloodmc.weapon.BloodWeaponType;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-player third-person BloodMC weapon holding, aiming, recoil, and firing animation state.
 */
public final class ThirdPersonWeaponState {
	public record PoseSnapshot(
			@Nullable BloodWeaponType weapon,
			float fireProgress,
			float recoil,
			boolean isAlt,
			boolean akimbo,
			float sweepPhase
	) {}

	private static final class Entry {
		@Nullable
		BloodWeaponType heldWeapon;
		@Nullable
		BloodWeaponType actionWeapon;
		boolean isAlt;
		boolean akimbo;
		float recoil;
		long actionStartNanos;
		long actionDurationNanos;
		float sweepPhase;
	}

	private static final Map<Integer, Entry> ENTRIES = new ConcurrentHashMap<>();

	private ThirdPersonWeaponState() {}

	public static void updateHeldWeapon(int entityId, @Nullable BloodWeaponType weapon, boolean akimbo) {
		if (weapon == null) {
			Entry existing = ENTRIES.get(entityId);
			if (existing != null) {
				existing.heldWeapon = null;
				existing.akimbo = false;
				if (existing.actionWeapon == null) {
					ENTRIES.remove(entityId);
				}
			}
			return;
		}
		Entry entry = ENTRIES.computeIfAbsent(entityId, id -> new Entry());
		entry.heldWeapon = weapon;
		if (weapon.supportsAkimbo()) {
			entry.akimbo = akimbo;
		}
	}

	public static void onWeaponAction(
			int entityId,
			String weaponId,
			boolean isAlt,
			boolean akimbo,
			float recoil,
			long nowNanos
	) {
		BloodWeaponType type = findById(weaponId);
		if (type == null) {
			return;
		}
		Entry entry = ENTRIES.computeIfAbsent(entityId, id -> new Entry());
		entry.heldWeapon = type;
		entry.actionWeapon = type;
		entry.isAlt = isAlt;
		entry.akimbo = akimbo;
		entry.recoil = Math.min(18.0f, entry.recoil + recoil);
		entry.actionStartNanos = nowNanos;
		entry.actionDurationNanos = durationFor(type, isAlt);
		entry.sweepPhase += 0.85f;
	}

	@Nullable
	public static PoseSnapshot getSnapshot(int entityId, long nowNanos) {
		Entry entry = ENTRIES.get(entityId);
		if (entry == null) {
			return null;
		}
		BloodWeaponType activeWeapon = entry.heldWeapon != null ? entry.heldWeapon : entry.actionWeapon;
		if (activeWeapon == null) {
			return null;
		}

		float progress = 0.0f;
		float activeRecoil = 0.0f;
		if (entry.actionWeapon == activeWeapon && entry.actionDurationNanos > 0L) {
			long elapsed = Math.max(0L, nowNanos - entry.actionStartNanos);
			if (elapsed < entry.actionDurationNanos) {
				progress = 1.0f - (elapsed / (float) entry.actionDurationNanos);
				activeRecoil = entry.recoil * progress;
			} else {
				entry.actionWeapon = null;
				entry.recoil = 0.0f;
			}
		}

		return new PoseSnapshot(activeWeapon, progress, activeRecoil, entry.isAlt, entry.akimbo, entry.sweepPhase);
	}

	public static void clear() {
		ENTRIES.clear();
	}

	private static long durationFor(BloodWeaponType type, boolean isAlt) {
		return switch (type) {
			case PITCHFORK -> 280_000_000L;
			case SAWED_OFF -> isAlt ? 450_000_000L : 300_000_000L;
			case TOMMY_GUN, AEROSOL_CAN, TESLA_CANNON, LIFE_LEECH -> isAlt && type == BloodWeaponType.TESLA_CANNON
					? 400_000_000L
					: 180_000_000L;
			case TNT_BUNDLE, PROXIMITY_DETONATOR, REMOTE_DETONATOR -> 340_000_000L;
			case VOODOO_DOLL -> isAlt ? 450_000_000L : 260_000_000L;
			default -> 260_000_000L;
		};
	}

	@Nullable
	private static BloodWeaponType findById(String id) {
		for (BloodWeaponType type : BloodWeaponType.values()) {
			if (type.getId().equals(id)) {
				return type;
			}
		}
		return null;
	}
}
