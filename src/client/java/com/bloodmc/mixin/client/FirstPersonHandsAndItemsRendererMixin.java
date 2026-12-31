package com.bloodmc.mixin.client;

import com.bloodmc.weapon.BloodWeaponItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses Minecraft's 3D first-person held item when holding a BloodMC weapon
 * so the authentic 2D Blood QAV HUD viewmodel renders cleanly in its place.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsAndItemsRendererMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void bloodmc$hide3dHeldWeapon(
			float tickDelta,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			PlayerRenderState playerRenderState,
			FirstPersonHandsAndItemsRenderState handsRenderState,
			CallbackInfo ci
	) {
		if (minecraft.player != null && minecraft.player.getMainHandItem().getItem() instanceof BloodWeaponItem) {
			ci.cancel();
		}
	}
}
