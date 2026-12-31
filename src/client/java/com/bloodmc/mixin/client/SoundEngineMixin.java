package com.bloodmc.mixin.client;

import com.bloodmc.BloodMC;
import com.bloodmc.client.config.BloodClientConfig;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Scales all BloodMC mod sounds by separate Weapon / Voiceline client volume multipliers,
 * and prevents overlapping volume stacking on continuous/rapid weapons like Aerosol Can.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
	@Shadow
	@Final
	private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

	@Shadow
	public abstract void stop(SoundInstance soundInstance);

	@Shadow
	protected abstract float calculateVolume(float volume, SoundSource source);

	@Inject(
			method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
			at = @At("HEAD"),
			cancellable = true
	)
	private void bloodmc$preventSoundStacking(SoundInstance soundInstance, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		if (soundInstance == null || !BloodMC.MOD_ID.equals(soundInstance.getIdentifier().getNamespace())) {
			return;
		}

		String path = soundInstance.getIdentifier().getPath();
		List<SoundInstance> active = bloodmc$findActiveByPath(path);
		if (active.isEmpty()) {
			return;
		}

		if ("spray_fire".equals(path)) {
			// Continuous hiss: never overlap while already playing
			cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
			return;
		}

		int maxVoices = switch (path) {
			case "life_leech_fire", "tesla_fire", "flare_fire", "voodoo_chant", "caleb_kill_voiceline" -> 1;
			case "tommy_fire", "tesla_hit", "life_leech_hit" -> 2;
			default -> Integer.MAX_VALUE;
		};

		if (maxVoices != Integer.MAX_VALUE && active.size() >= maxVoices) {
			int toStop = active.size() - maxVoices + 1;
			for (int i = 0; i < toStop; i++) {
				this.stop(active.get(i));
			}
		}
	}

	@Redirect(
			method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F")
	)
	private float bloodmc$scalePlayedVolume(SoundEngine instance, float volume, SoundSource source, SoundInstance soundInstance) {
		float base = this.calculateVolume(volume, source);
		if (soundInstance != null && BloodMC.MOD_ID.equals(soundInstance.getIdentifier().getNamespace())) {
			float mult = BloodClientConfig.getVolumeForSound(soundInstance.getIdentifier());
			return Math.clamp(base * mult, 0.0f, 2.0f);
		}
		return base;
	}

	@Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
	private void bloodmc$scaleModVolume(SoundInstance soundInstance, CallbackInfoReturnable<Float> cir) {
		if (soundInstance != null && BloodMC.MOD_ID.equals(soundInstance.getIdentifier().getNamespace())) {
			float mult = BloodClientConfig.getVolumeForSound(soundInstance.getIdentifier());
			float scaled = Math.clamp(cir.getReturnValue() * mult, 0.0f, 2.0f);
			cir.setReturnValue(scaled);
		}
	}

	@Unique
	private List<SoundInstance> bloodmc$findActiveByPath(String path) {
		List<SoundInstance> matches = new ArrayList<>();
		for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> entry : this.instanceToChannel.entrySet()) {
			SoundInstance existing = entry.getKey();
			ChannelAccess.ChannelHandle handle = entry.getValue();
			if (existing != null
					&& handle != null
					&& !handle.isStopped()
					&& BloodMC.MOD_ID.equals(existing.getIdentifier().getNamespace())
					&& path.equals(existing.getIdentifier().getPath())) {
				matches.add(existing);
			}
		}
		return matches;
	}
}
