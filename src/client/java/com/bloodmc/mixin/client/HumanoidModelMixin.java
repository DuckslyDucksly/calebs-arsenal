package com.bloodmc.mixin.client;

import com.bloodmc.client.anim.ThirdPersonWeaponState;
import com.bloodmc.weapon.BloodWeaponType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies third-person holding, aiming, using, and firing arm animations for all 12 BloodMC weapons
 * (plus Guns Akimbo dual-wield).
 */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin<T extends HumanoidRenderState> {
	@Shadow
	@Final
	public ModelPart head;

	@Shadow
	@Final
	public ModelPart rightArm;

	@Shadow
	@Final
	public ModelPart leftArm;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void bloodmc$animateThirdPersonWeapon(T state, CallbackInfo ci) {
		if (!(state instanceof AvatarRenderState avatarState)) {
			return;
		}
		ThirdPersonWeaponState.PoseSnapshot snap = ThirdPersonWeaponState.getSnapshot(avatarState.id, System.nanoTime());
		if (snap == null || snap.weapon() == null) {
			return;
		}

		BloodWeaponType weapon = snap.weapon();
		float fire = snap.fireProgress();
		float recoilKick = Math.min(0.55f, snap.recoil() * 0.032f);
		boolean rightMain = avatarState.mainArm == HumanoidArm.RIGHT;
		ModelPart mainArm = rightMain ? this.rightArm : this.leftArm;
		ModelPart offArm = rightMain ? this.leftArm : this.rightArm;
		float side = rightMain ? 1.0f : -1.0f;

		// Guns Akimbo dual-wield aiming & firing
		if (snap.akimbo() && weapon.supportsAkimbo()) {
			float sway = (weapon == BloodWeaponType.TOMMY_GUN && snap.isAlt() && fire > 0.0f)
					? (float) Math.sin(snap.sweepPhase()) * 0.22f
					: 0.0f;
			this.rightArm.xRot = -1.52f + this.head.xRot - recoilKick;
			this.rightArm.yRot = this.head.yRot - 0.08f + sway;
			this.leftArm.xRot = -1.52f + this.head.xRot - recoilKick * 0.9f;
			this.leftArm.yRot = this.head.yRot + 0.08f - sway;
			return;
		}

		switch (weapon) {
			case SAWED_OFF, TOMMY_GUN, NAPALM_LAUNCHER, TESLA_CANNON -> {
				float sweep = (weapon == BloodWeaponType.TOMMY_GUN && snap.isAlt() && fire > 0.0f)
						? (float) Math.sin(snap.sweepPhase()) * 0.25f
						: 0.0f;
				mainArm.xRot = -1.50f + this.head.xRot - recoilKick;
				mainArm.yRot = this.head.yRot - side * 0.10f + sweep;
				offArm.xRot = -1.42f + this.head.xRot - recoilKick * 0.85f;
				offArm.yRot = this.head.yRot + side * 0.55f + sweep;
			}
			case FLARE_PISTOL, LIFE_LEECH -> {
				mainArm.xRot = -1.50f + this.head.xRot - recoilKick;
				mainArm.yRot = this.head.yRot - side * 0.08f;
			}
			case AEROSOL_CAN -> {
				if (snap.isAlt() && fire > 0.0f) {
					// Overhand Molotov throw
					mainArm.xRot = -2.10f + (1.0f - fire) * 1.55f + this.head.xRot * 0.4f;
					mainArm.yRot = this.head.yRot - side * 0.05f;
				} else {
					// Holding can forward + offhand raising lighter to nozzle
					mainArm.xRot = -1.35f + this.head.xRot - recoilKick * 0.3f;
					mainArm.yRot = this.head.yRot - side * 0.12f;
					offArm.xRot = -1.25f + this.head.xRot * 0.7f;
					offArm.yRot = this.head.yRot + side * 0.45f;
				}
			}
			case PITCHFORK -> {
				float thrust = (float) Math.sin(fire * Math.PI);
				mainArm.xRot = -0.65f - 1.05f * thrust + this.head.xRot * 0.5f;
				mainArm.yRot = this.head.yRot - side * 0.05f;
				offArm.xRot = -0.55f - 0.55f * thrust + this.head.xRot * 0.3f;
				offArm.yRot = this.head.yRot + side * 0.35f;
			}
			case TNT_BUNDLE, PROXIMITY_DETONATOR, REMOTE_DETONATOR -> {
				if (weapon == BloodWeaponType.REMOTE_DETONATOR && snap.isAlt()) {
					// Raise remote detonator and press trigger
					mainArm.xRot = -1.35f + this.head.xRot * 0.4f - 0.2f * (float) Math.sin(fire * Math.PI);
					mainArm.yRot = this.head.yRot - side * 0.10f;
				} else if (fire > 0.0f && snap.isAlt()) {
					// Drop at feet
					mainArm.xRot = -0.45f + 0.35f * (1.0f - fire);
					mainArm.yRot = this.head.yRot - side * 0.05f;
				} else if (fire > 0.0f) {
					// Overhand throw arc
					mainArm.xRot = -2.10f + (1.0f - fire) * 1.60f + this.head.xRot * 0.4f;
					mainArm.yRot = this.head.yRot - side * 0.05f;
				} else {
					mainArm.xRot = -0.85f + this.head.xRot * 0.3f;
					mainArm.yRot = this.head.yRot - side * 0.10f;
				}
			}
			case VOODOO_DOLL -> {
				if (snap.isAlt() && fire > 0.0f) {
					// Both arms raised chanting
					float chant = (float) Math.sin(fire * Math.PI * 2.0) * 0.15f;
					mainArm.xRot = -2.25f + chant;
					mainArm.yRot = this.head.yRot - side * 0.20f;
					offArm.xRot = -2.25f - chant;
					offArm.yRot = this.head.yRot + side * 0.20f;
				} else {
					// Hold doll in front of chest; offhand jabs needle on primary fire
					mainArm.xRot = -1.05f + this.head.xRot * 0.3f;
					mainArm.yRot = this.head.yRot - side * 0.35f;
					float jab = (float) Math.sin(fire * Math.PI);
					offArm.xRot = -1.20f - 0.15f * jab;
					offArm.yRot = this.head.yRot + side * (0.25f + 0.45f * jab);
				}
			}
		}
	}
}
