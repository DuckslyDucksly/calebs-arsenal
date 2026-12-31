package com.bloodmc.mixin.client;

import com.bloodmc.client.light.BloodDynamicLights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Illuminates nearby entities with client-side dynamic light from BloodMC weapons & impacts.
 */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity> {
	@Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
	private void bloodmc$addEntityDynamicLight(T entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		if (!BloodDynamicLights.hasActiveLights()) {
			return;
		}
		int dyn = BloodDynamicLights.getDynamicLight(pos);
		if (dyn > cir.getReturnValue()) {
			cir.setReturnValue(dyn);
		}
	}
}
