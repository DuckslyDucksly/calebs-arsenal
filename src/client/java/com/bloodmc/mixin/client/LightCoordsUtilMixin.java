package com.bloodmc.mixin.client;

import com.bloodmc.client.light.BloodDynamicLights;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds client-side dynamic block light from BloodMC muzzle flashes, projectiles, and explosions.
 */
@Mixin(LightCoordsUtil.class)
public class LightCoordsUtilMixin {
	@Inject(
			method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
			at = @At("RETURN"),
			cancellable = true
	)
	private static void bloodmc$addDynamicBlockLight(
			LightCoordsUtil.BrightnessGetter brightnessGetter,
			BlockAndLightGetter level,
			BlockState state,
			BlockPos pos,
			CallbackInfoReturnable<Integer> cir
	) {
		if (!BloodDynamicLights.hasActiveLights()) {
			return;
		}
		int dyn = BloodDynamicLights.getDynamicLight(pos);
		int current = cir.getReturnValue();
		if (dyn > LightCoordsUtil.block(current)) {
			cir.setReturnValue(LightCoordsUtil.withBlock(current, dyn));
		}
	}
}
