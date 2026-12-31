package com.bloodmc.client.gui;

import com.bloodmc.client.config.BloodClientConfig;
import com.bloodmc.client.light.BloodDynamicLights;
import com.bloodmc.registry.BloodSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/**
 * Client-side BloodMC Settings screen with separate Weapon & Voiceline volume sliders
 * and Caleb kill voicelines toggle.
 */
public class BloodConfigScreen extends Screen {
	@Nullable
	private final Screen parent;
	private VolumeSlider weaponVolumeSlider;
	private VolumeSlider voicelineVolumeSlider;

	public BloodConfigScreen(@Nullable Screen parent) {
		super(Component.literal("Caleb's Arsenal Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int centerY = this.height / 2;

		this.weaponVolumeSlider = new VolumeSlider(
				centerX - 110, centerY - 58, 220, 20,
				"Weapon Volume",
				() -> BloodClientConfig.getWeaponVolume() / 2.0,
				v -> BloodClientConfig.setWeaponVolume((float) (v * 2.0)),
				BloodClientConfig::getWeaponVolumePercent,
				BloodSounds.SHOTGUN_COCK
		);
		this.addRenderableWidget(this.weaponVolumeSlider);

		this.voicelineVolumeSlider = new VolumeSlider(
				centerX - 110, centerY - 32, 220, 20,
				"Voiceline Volume",
				() -> BloodClientConfig.getVoicelineVolume() / 2.0,
				v -> BloodClientConfig.setVoicelineVolume((float) (v * 2.0)),
				BloodClientConfig::getVoicelineVolumePercent,
				BloodSounds.CALEB_KILL_VOICELINE
		);
		this.addRenderableWidget(this.voicelineVolumeSlider);

		this.addRenderableWidget(
				Button.builder(voicelinesLabel(), btn -> {
					boolean next = !BloodClientConfig.isKillVoicelinesEnabled();
					BloodClientConfig.setKillVoicelinesEnabled(next);
					BloodClientConfig.save();
					btn.setMessage(voicelinesLabel());
					if (next) {
						Minecraft.getInstance().getSoundManager().play(
								SimpleSoundInstance.forUI(BloodSounds.CALEB_KILL_VOICELINE, 1.0f)
						);
					}
				}).bounds(centerX - 110, centerY - 6, 220, 20).build()
		);

		this.addRenderableWidget(
				Button.builder(dynamicLightsLabel(), btn -> {
					boolean next = !BloodClientConfig.isDynamicLightsEnabled();
					BloodClientConfig.setDynamicLightsEnabled(next);
					BloodClientConfig.save();
					btn.setMessage(dynamicLightsLabel());
					if (!next) {
						BloodDynamicLights.clear(Minecraft.getInstance().level);
					}
				}).bounds(centerX - 110, centerY + 20, 220, 20).build()
		);

		this.addRenderableWidget(
				Button.builder(Component.literal("Reset (100%)"), btn -> {
					BloodClientConfig.setWeaponVolume(1.0f);
					BloodClientConfig.setVoicelineVolume(1.0f);
					BloodClientConfig.save();
					this.weaponVolumeSlider.syncFromConfig();
					this.voicelineVolumeSlider.syncFromConfig();
					Minecraft.getInstance().getSoundManager().play(
							SimpleSoundInstance.forUI(BloodSounds.SHOTGUN_COCK, 1.0f)
					);
				}).bounds(centerX - 110, centerY + 48, 106, 20).build()
		);

		this.addRenderableWidget(
				Button.builder(Component.literal("Done"), btn -> onClose())
						.bounds(centerX + 4, centerY + 48, 106, 20)
						.build()
		);
	}

	private static Component voicelinesLabel() {
		return Component.literal("Caleb Kill Voicelines: " + (BloodClientConfig.isKillVoicelinesEnabled() ? "ON" : "OFF"));
	}

	private static Component dynamicLightsLabel() {
		return Component.literal("Dynamic Lights: " + (BloodClientConfig.isDynamicLightsEnabled() ? "ON" : "OFF"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, this.height / 2 - 82, 0xFFCC3333);
	}

	@Override
	public void onClose() {
		BloodClientConfig.save();
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}

	private static final class VolumeSlider extends AbstractSliderButton {
		private final String label;
		private final DoubleSupplier getter;
		private final DoubleConsumer setter;
		private final IntSupplier percentGetter;
		private final SoundEvent previewSound;

		VolumeSlider(
				int x,
				int y,
				int width,
				int height,
				String label,
				DoubleSupplier getter,
				DoubleConsumer setter,
				IntSupplier percentGetter,
				SoundEvent previewSound
		) {
			super(x, y, width, height, Component.empty(), getter.getAsDouble());
			this.label = label;
			this.getter = getter;
			this.setter = setter;
			this.percentGetter = percentGetter;
			this.previewSound = previewSound;
			updateMessage();
		}

		void syncFromConfig() {
			this.value = getter.getAsDouble();
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			int pct = percentGetter.getAsInt();
			setMessage(Component.literal(label + ": " + (pct == 0 ? "OFF" : pct + "%")));
		}

		@Override
		protected void applyValue() {
			setter.accept(this.value);
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			super.onRelease(event);
			BloodClientConfig.save();
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(previewSound, 1.0f));
		}
	}
}
