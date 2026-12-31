package com.bloodmc.mixin.client;

import com.bloodmc.network.BloodNetworking;
import com.bloodmc.weapon.BloodWeaponItem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts Left-Click (attack) when holding a BloodMC weapon so it fires Primary Fire
 * instead of swinging/mining blocks.
 */
@Mixin(Minecraft.class)
public class MinecraftClientMixin {
	@Shadow
	@Nullable
	public LocalPlayer player;

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void bloodmc$onPrimaryFireStart(CallbackInfoReturnable<Boolean> cir) {
		if (player != null && !player.isSpectator() && player.getMainHandItem().getItem() instanceof BloodWeaponItem) {
			if (!player.getCooldowns().isOnCooldown(player.getMainHandItem())) {
				ClientPlayNetworking.send(new BloodNetworking.WeaponFirePayload(false));
			}
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void bloodmc$onPrimaryFireContinue(boolean leftClick, CallbackInfo ci) {
		if (player != null && !player.isSpectator() && player.getMainHandItem().getItem() instanceof BloodWeaponItem) {
			ci.cancel();
		}
	}
}
