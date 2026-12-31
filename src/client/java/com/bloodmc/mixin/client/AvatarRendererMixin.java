package com.bloodmc.mixin.client;

import com.bloodmc.client.anim.ThirdPersonWeaponState;
import com.bloodmc.client.qav.QavViewmodelState;
import com.bloodmc.weapon.BloodWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tracks held BloodMC weapons for third-person rendering and sets appropriate base ArmPoses.
 */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void bloodmc$extractWeaponState(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		ItemStack main = avatar.getMainHandItem();
		if (main.getItem() instanceof BloodWeaponItem weaponItem) {
			boolean akimbo = (avatar == Minecraft.getInstance().player) && QavViewmodelState.isAkimboActive();
			ThirdPersonWeaponState.updateHeldWeapon(state.id, weaponItem.getWeaponType(), akimbo);
		} else {
			ThirdPersonWeaponState.updateHeldWeapon(state.id, null, false);
		}
	}

	@Inject(
			method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
			at = @At("HEAD"),
			cancellable = true
	)
	private static void bloodmc$getBloodWeaponArmPose(
			Avatar avatar,
			ItemStack stack,
			InteractionHand hand,
			CallbackInfoReturnable<HumanoidModel.ArmPose> cir
	) {
		if (hand == InteractionHand.MAIN_HAND && stack.getItem() instanceof BloodWeaponItem weaponItem) {
			HumanoidModel.ArmPose pose = switch (weaponItem.getWeaponType()) {
				case SAWED_OFF, TOMMY_GUN, NAPALM_LAUNCHER, TESLA_CANNON -> HumanoidModel.ArmPose.CROSSBOW_HOLD;
				case PITCHFORK -> HumanoidModel.ArmPose.SPEAR;
				default -> HumanoidModel.ArmPose.ITEM;
			};
			cir.setReturnValue(pose);
		}
	}
}
