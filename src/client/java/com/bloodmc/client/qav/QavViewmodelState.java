package com.bloodmc.client.qav;

import com.bloodmc.weapon.BloodWeaponType;
import com.bloodmc.weapon.QavPlaybackState;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks the active 2D Blood QAV weapon viewmodel animation state on the client.
 */
public final class QavViewmodelState {
	private static final QavPlaybackState PLAYBACK = new QavPlaybackState();
	private static float bobPhase = 0.0f;
	private static float bobAmount = 0.0f;

	private QavViewmodelState() {}

	public static void reset() {
		PLAYBACK.reset(System.nanoTime());
		bobPhase = 0.0f;
		bobAmount = 0.0f;
	}

	public static void setAkimboRemainingTicks(int ticks) {
		PLAYBACK.setAkimboRemainingTicks(ticks, System.nanoTime());
	}

	public static boolean isAkimboActive() {
		return PLAYBACK.isAkimboActive();
	}

	public static int getAkimboRemainingTicks() {
		return PLAYBACK.getAkimboRemainingTicks();
	}

	public static void onClientTick(@Nullable BloodWeaponType heldWeapon, double horizontalSpeed, boolean onGround) {
		long now = System.nanoTime();
		PLAYBACK.tickAkimbo(now);
		PLAYBACK.onWeaponHeld(heldWeapon, now);
		PLAYBACK.decayRecoil();

		// Blood-style smooth horizontal + vertical walk bobbing
		float targetBob = (onGround && horizontalSpeed > 0.01) ? (float) Math.min(1.0, horizontalSpeed * 4.5) : 0.0f;
		bobAmount += (targetBob - bobAmount) * 0.25f;
		bobPhase += 0.35f;

		// Transition finished one-shot animations to queued follow-up QAV (e.g. shotl1) or idle
		String activeName = PLAYBACK.getActiveQavName();
		if (PLAYBACK.getCurrentWeapon() != null && !PLAYBACK.isLooping() && activeName != null) {
			QavAnimation anim = QavRegistry.get(activeName);
			if (anim != null) {
				PLAYBACK.advanceIfFinished(anim.durationSeconds(), now);
			}
		}
	}

	public static void syncAutoFireHeld(boolean primaryHeld, boolean altHeld) {
		PLAYBACK.syncAutoFireHeld(primaryHeld, altHeld, System.nanoTime());
	}

	public static void playOneShot(String qavName, float recoil) {
		playOneShot(qavName, recoil, null);
	}

	public static void playOneShot(String qavName, float recoil, @Nullable String nextQav) {
		PLAYBACK.playOneShot(qavName, recoil, nextQav, System.nanoTime());
	}

	public static void playIdle(BloodWeaponType weapon) {
		PLAYBACK.playIdle(weapon, System.nanoTime());
	}

	@Nullable
	public static QavAnimation getActiveAnimation() {
		BloodWeaponType currentWeapon = PLAYBACK.getCurrentWeapon();
		if (currentWeapon == null) {
			return null;
		}
		String activeQavName = PLAYBACK.getActiveQavName();
		if (activeQavName == null) {
			playIdle(currentWeapon);
			activeQavName = PLAYBACK.getActiveQavName();
		}
		QavAnimation anim = QavRegistry.get(activeQavName);
		if (anim == null) {
			anim = QavRegistry.get(currentWeapon.getEffectiveIdleQav(PLAYBACK.isAkimboActive()));
		}
		return anim;
	}

	public static float elapsedSeconds() {
		return PLAYBACK.elapsedSeconds(System.nanoTime());
	}

	public static boolean isLooping() {
		return PLAYBACK.isLooping();
	}

	public static float getRecoilOffset() {
		return PLAYBACK.getRecoilOffset();
	}

	public static float getBobX() {
		return (float) Math.sin(bobPhase) * 6.0f * bobAmount;
	}

	public static float getBobY() {
		return (float) Math.abs(Math.cos(bobPhase)) * 5.0f * bobAmount;
	}
}
