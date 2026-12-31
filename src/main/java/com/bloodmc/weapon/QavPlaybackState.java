package com.bloodmc.weapon;

import org.jetbrains.annotations.Nullable;

/**
 * Pure state machine for 2D Blood QAV viewmodel playback, supporting:
 * - Weapon equip / idle / one-shot animations
 * - Follow-up QAV chaining (e.g. Sawed-Off Shotgun shotf2/shotf3 -> shotl1 -> shoti3)
 * - Guns Akimbo dual-wield QAV switching and timer countdown
 */
public final class QavPlaybackState {
	@Nullable
	private BloodWeaponType currentWeapon = null;
	@Nullable
	private String activeQavName = null;
	@Nullable
	private String queuedQavName = null;
	private boolean looping = true;
	private boolean continueCurrentLoop = false;
	private long animStartNanos = 0L;
	private long lastTriggerNanos = 0L;
	private float recoilOffset = 0.0f;
	private int akimboRemainingTicks = 0;

	public void reset(long nowNanos) {
		currentWeapon = null;
		activeQavName = null;
		queuedQavName = null;
		looping = true;
		continueCurrentLoop = false;
		animStartNanos = nowNanos;
		lastTriggerNanos = 0L;
		recoilOffset = 0.0f;
		akimboRemainingTicks = 0;
	}

	public void setAkimboRemainingTicks(int ticks, long nowNanos) {
		boolean wasAkimbo = isAkimboActive();
		akimboRemainingTicks = Math.max(0, ticks);
		boolean nowAkimbo = isAkimboActive();
		if (currentWeapon != null && currentWeapon.supportsAkimbo() && wasAkimbo != nowAkimbo) {
			playOneShot(currentWeapon.getEffectiveUpQav(nowAkimbo), 0.0f, null, nowNanos);
		}
	}

	public void tickAkimbo(long nowNanos) {
		if (akimboRemainingTicks > 0) {
			boolean wasAkimbo = true;
			akimboRemainingTicks--;
			if (wasAkimbo && akimboRemainingTicks == 0 && currentWeapon != null && currentWeapon.supportsAkimbo()) {
				playOneShot(currentWeapon.getEffectiveUpQav(false), 0.0f, null, nowNanos);
			}
		}
	}

	public void onWeaponHeld(@Nullable BloodWeaponType heldWeapon, long nowNanos) {
		if (heldWeapon != currentWeapon) {
			currentWeapon = heldWeapon;
			queuedQavName = null;
			continueCurrentLoop = false;
			recoilOffset = 0.0f;
			if (heldWeapon != null) {
				playOneShot(heldWeapon.getEffectiveUpQav(isAkimboActive()), 0.0f, null, nowNanos);
			} else {
				activeQavName = null;
				looping = true;
			}
		}
	}

	public void decayRecoil() {
		recoilOffset *= 0.72f;
		if (recoilOffset < 0.05f) {
			recoilOffset = 0.0f;
		}
	}

	private static boolean isContinuousFireQav(String qavName) {
		return switch (qavName) {
			case "tomfire", "2tomfire", "tomspred", "2tomalt",
				 "canfire", "sgunfir1", "2sgunfir", "stafire1" -> true;
			default -> false;
		};
	}

	private static boolean isContinuousAltQav(String qavName) {
		return "tomspred".equals(qavName) || "2tomalt".equals(qavName);
	}

	public void playOneShot(String qavName, float recoil, @Nullable String nextQav, long nowNanos) {
		lastTriggerNanos = nowNanos;
		if (!looping
				&& qavName.equals(activeQavName)
				&& isContinuousFireQav(qavName)
				&& (nextQav == null || nextQav.isEmpty())
				&& queuedQavName == null) {
			continueCurrentLoop = true;
			recoilOffset = Math.min(20.0f, recoilOffset + recoil);
			return;
		}
		activeQavName = qavName;
		queuedQavName = (nextQav != null && !nextQav.isEmpty()) ? nextQav : null;
		looping = false;
		continueCurrentLoop = false;
		animStartNanos = nowNanos;
		recoilOffset = Math.min(20.0f, recoilOffset + recoil);
	}

	/**
	 * Immediately stops continuous auto-fire QAV animations when the player releases the fire button
	 * or when the server stops confirming shots (e.g., out of ammo), preventing silent trailing animation.
	 */
	public void syncAutoFireHeld(boolean primaryHeld, boolean altHeld, long nowNanos) {
		if (currentWeapon == null || looping || activeQavName == null || !isContinuousFireQav(activeQavName)) {
			return;
		}
		boolean buttonHeld = isContinuousAltQav(activeQavName) ? altHeld : primaryHeld;
		long silenceNanos = nowNanos - lastTriggerNanos;
		if ((!buttonHeld && elapsedSeconds(nowNanos) >= 0.08f) || silenceNanos > 250_000_000L) {
			if ("sgunfir1".equals(activeQavName)) {
				playOneShot("sgunpost", 0.0f, null, nowNanos);
			} else if ("2sgunfir".equals(activeQavName)) {
				playOneShot("2sgunpst", 0.0f, null, nowNanos);
			} else {
				playIdle(currentWeapon, nowNanos);
			}
		}
	}

	public void playIdle(BloodWeaponType weapon, long nowNanos) {
		activeQavName = weapon.getEffectiveIdleQav(isAkimboActive());
		queuedQavName = null;
		looping = true;
		continueCurrentLoop = false;
		animStartNanos = nowNanos;
	}

	/**
	 * Advances the animation if the current one-shot has finished.
	 * Continues seamlessly if a continuous auto-fire animation was retriggered mid-cycle,
	 * transitions to queuedQavName if present, otherwise returns to the weapon's effective idle QAV.
	 */
	public void advanceIfFinished(float activeDurationSeconds, long nowNanos) {
		if (currentWeapon != null && !looping && activeQavName != null) {
			if (elapsedSeconds(nowNanos) >= activeDurationSeconds) {
				if (continueCurrentLoop) {
					continueCurrentLoop = false;
					animStartNanos = nowNanos;
				} else if (queuedQavName != null) {
					String next = queuedQavName;
					queuedQavName = null;
					activeQavName = next;
					looping = false;
					animStartNanos = nowNanos;
				} else {
					playIdle(currentWeapon, nowNanos);
				}
			}
		}
	}

	public float elapsedSeconds(long nowNanos) {
		return Math.max(0.0f, (nowNanos - animStartNanos) / 1_000_000_000.0f);
	}

	@Nullable
	public BloodWeaponType getCurrentWeapon() {
		return currentWeapon;
	}

	@Nullable
	public String getActiveQavName() {
		return activeQavName;
	}

	@Nullable
	public String getQueuedQavName() {
		return queuedQavName;
	}

	public boolean isLooping() {
		return looping;
	}

	public float getRecoilOffset() {
		return recoilOffset;
	}

	public boolean isAkimboActive() {
		return akimboRemainingTicks > 0;
	}

	public int getAkimboRemainingTicks() {
		return akimboRemainingTicks;
	}
}
