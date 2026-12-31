package com.bloodmc.client;

import com.bloodmc.BloodMC;
import com.bloodmc.client.anim.ThirdPersonWeaponState;
import com.bloodmc.client.config.BloodClientConfig;
import com.bloodmc.client.gui.BloodConfigScreen;
import com.bloodmc.client.hud.BloodHudRenderer;
import com.bloodmc.client.light.BloodDynamicLights;
import com.bloodmc.client.qav.QavViewmodelState;
import com.bloodmc.network.BloodNetworking;
import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodSounds;
import com.bloodmc.weapon.BloodWeaponItem;
import com.bloodmc.weapon.BloodWeaponType;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class BloodMCClient implements ClientModInitializer {
	private static KeyMapping settingsKey;
	private static long lastKillVoicelineNanos = 0L;
	private static boolean wasSpraying = false;

	@Override
	public void onInitializeClient() {
		BloodClientConfig.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "bloodmc"));
		settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.bloodmc.settings",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_B,
				category
		));

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			for (String rootCmd : new String[]{"calebsarsenal", "bloodmc"}) {
				dispatcher.register(ClientCommands.literal(rootCmd)
						.then(ClientCommands.literal("settings")
								.executes(ctx -> {
									ctx.getSource().getClient().execute(() ->
											ctx.getSource().getClient().gui.setScreen(new BloodConfigScreen(null))
									);
									return 1;
								}))
						.then(ClientCommands.literal("volume")
								.executes(ctx -> {
									ctx.getSource().sendFeedback(Component.literal(
											"Caleb's Arsenal Weapon Volume: " + BloodClientConfig.getWeaponVolumePercent()
													+ "% | Voiceline Volume: " + BloodClientConfig.getVoicelineVolumePercent() + "%"
									));
									return 1;
								})
								.then(ClientCommands.argument("percent", IntegerArgumentType.integer(0, 200))
										.executes(ctx -> {
											int pct = IntegerArgumentType.getInteger(ctx, "percent");
											BloodClientConfig.setWeaponVolumePercent(pct);
											BloodClientConfig.save();
											ctx.getSource().sendFeedback(Component.literal(
													"Caleb's Arsenal Weapon Volume set to " + BloodClientConfig.getWeaponVolumePercent() + "%"
											));
											return 1;
										})))
						.then(ClientCommands.literal("weapon_volume")
								.executes(ctx -> {
									ctx.getSource().sendFeedback(Component.literal(
											"Caleb's Arsenal Weapon Volume: " + BloodClientConfig.getWeaponVolumePercent() + "%"
									));
									return 1;
								})
								.then(ClientCommands.argument("percent", IntegerArgumentType.integer(0, 200))
										.executes(ctx -> {
											int pct = IntegerArgumentType.getInteger(ctx, "percent");
											BloodClientConfig.setWeaponVolumePercent(pct);
											BloodClientConfig.save();
											ctx.getSource().sendFeedback(Component.literal(
													"Caleb's Arsenal Weapon Volume set to " + BloodClientConfig.getWeaponVolumePercent() + "%"
											));
											return 1;
										})))
						.then(ClientCommands.literal("voiceline_volume")
								.executes(ctx -> {
									ctx.getSource().sendFeedback(Component.literal(
											"Caleb's Arsenal Voiceline Volume: " + BloodClientConfig.getVoicelineVolumePercent() + "%"
									));
									return 1;
								})
								.then(ClientCommands.argument("percent", IntegerArgumentType.integer(0, 200))
										.executes(ctx -> {
											int pct = IntegerArgumentType.getInteger(ctx, "percent");
											BloodClientConfig.setVoicelineVolumePercent(pct);
											BloodClientConfig.save();
											ctx.getSource().sendFeedback(Component.literal(
													"Caleb's Arsenal Voiceline Volume set to " + BloodClientConfig.getVoicelineVolumePercent() + "%"
											));
											return 1;
										})))
						.then(ClientCommands.literal("voicelines")
								.executes(ctx -> {
									ctx.getSource().sendFeedback(Component.literal(
											"Caleb Kill Voicelines: " + (BloodClientConfig.isKillVoicelinesEnabled() ? "ON" : "OFF")
									));
									return 1;
								})
								.then(ClientCommands.literal("on")
										.executes(ctx -> {
											BloodClientConfig.setKillVoicelinesEnabled(true);
											BloodClientConfig.save();
											ctx.getSource().sendFeedback(Component.literal("Caleb Kill Voicelines: ON"));
											return 1;
										}))
								.then(ClientCommands.literal("off")
										.executes(ctx -> {
											BloodClientConfig.setKillVoicelinesEnabled(false);
											BloodClientConfig.save();
											ctx.getSource().sendFeedback(Component.literal("Caleb Kill Voicelines: OFF"));
											return 1;
										})))
						.then(ClientCommands.literal("dynamic_lights")
								.executes(ctx -> {
									ctx.getSource().sendFeedback(Component.literal(
											"Caleb's Arsenal Dynamic Lights: " + (BloodClientConfig.isDynamicLightsEnabled() ? "ON" : "OFF")
									));
									return 1;
								})
								.then(ClientCommands.literal("on")
										.executes(ctx -> {
											BloodClientConfig.setDynamicLightsEnabled(true);
											BloodClientConfig.save();
											ctx.getSource().sendFeedback(Component.literal("Caleb's Arsenal Dynamic Lights: ON"));
											return 1;
										}))
								.then(ClientCommands.literal("off")
										.executes(ctx -> {
											BloodClientConfig.setDynamicLightsEnabled(false);
											BloodClientConfig.save();
											BloodDynamicLights.clear(ctx.getSource().getClient().level);
											ctx.getSource().sendFeedback(Component.literal("Caleb's Arsenal Dynamic Lights: OFF"));
											return 1;
										})))
				);
			}
		});
		// Register authentic Blood sprite renderers for all projectiles & turret
		EntityRenderers.register(BloodEntities.FLARE_PROJECTILE, ctx -> new ThrownItemRenderer<>(ctx, 1.0f, true));
		EntityRenderers.register(BloodEntities.NAPALM_PROJECTILE, ctx -> new ThrownItemRenderer<>(ctx, 1.3f, true));
		EntityRenderers.register(BloodEntities.TNT_BUNDLE, ctx -> new ThrownItemRenderer<>(ctx, 1.1f, false));
		EntityRenderers.register(BloodEntities.PROXIMITY_TNT, ctx -> new ThrownItemRenderer<>(ctx, 1.0f, false));
		EntityRenderers.register(BloodEntities.REMOTE_TNT, ctx -> new ThrownItemRenderer<>(ctx, 1.0f, false));
		EntityRenderers.register(BloodEntities.SPRAY_FLAME, ctx -> new ThrownItemRenderer<>(ctx, 1.2f, true));
		EntityRenderers.register(BloodEntities.TESLA_BOLT, ctx -> new ThrownItemRenderer<>(ctx, 1.2f, true));
		EntityRenderers.register(BloodEntities.LIFE_LEECH_ORB, ctx -> new ThrownItemRenderer<>(ctx, 1.2f, true));
		EntityRenderers.register(BloodEntities.LIFE_LEECH_TURRET, ctx -> new ThrownItemRenderer<>(ctx, 2.2f, true));

		// Register 2D Blood QAV Viewmodel + Ammo/Akimbo HUD element
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.HOTBAR,
				Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "qav_viewmodel"),
				new BloodHudRenderer()
		);

		// Receive server-confirmed weapon animation triggers (with optional chained follow-up QAV)
		ClientPlayNetworking.registerGlobalReceiver(BloodNetworking.WeaponAnimPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					QavViewmodelState.playOneShot(payload.qavName(), payload.recoil(), payload.nextQav());
					BloodDynamicLights.onWeaponFired(context.client().player, payload.qavName());
				})
		);

		// Receive server-synced Guns Akimbo remaining timer
		ClientPlayNetworking.registerGlobalReceiver(BloodNetworking.AkimboSyncPayload.TYPE, (payload, context) ->
				context.client().execute(() -> QavViewmodelState.setAkimboRemainingTicks(payload.remainingTicks()))
		);

		// Receive third-person weapon action broadcasts (for F5 & multiplayer players)
		ClientPlayNetworking.registerGlobalReceiver(BloodNetworking.PlayerWeaponActionPayload.TYPE, (payload, context) ->
				context.client().execute(() -> ThirdPersonWeaponState.onWeaponAction(
						payload.entityId(), payload.weaponId(), payload.isAlt(), payload.akimbo(), payload.recoil(), System.nanoTime()
				))
		);

		// Receive server-confirmed kill notification and play random Caleb voiceline if enabled
		ClientPlayNetworking.registerGlobalReceiver(BloodNetworking.KillVoicelinePayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					long now = System.nanoTime();
					if (BloodClientConfig.shouldPlayKillVoiceline(
							BloodClientConfig.isKillVoicelinesEnabled(), lastKillVoicelineNanos, now)) {
						lastKillVoicelineNanos = now;
						context.client().getSoundManager().play(
								SimpleSoundInstance.forUI(BloodSounds.CALEB_KILL_VOICELINE, 1.0f)
						);
					}
				})
		);

		// Client tick: QAV animation stepping + full-auto hold firing + settings keybind
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (settingsKey.consumeClick()) {
				if (client.gui.screen() == null) {
					client.gui.setScreen(new BloodConfigScreen(null));
				}
			}
			if (client.player == null || client.level == null) {
				QavViewmodelState.reset();
				BloodDynamicLights.clear(null);
				ThirdPersonWeaponState.clear();
				lastKillVoicelineNanos = 0L;
				wasSpraying = false;
				return;
			}
			if (client.isPaused()) {
				return;
			}
			BloodDynamicLights.tick(client.level);
			ItemStack main = client.player.getMainHandItem();
			BloodWeaponType heldType = (main.getItem() instanceof BloodWeaponItem w) ? w.getWeaponType() : null;
			Vec3 vel = client.player.getDeltaMovement();
			double horizSpeed = client.mouseHandler.isMouseGrabbed() ? Math.hypot(vel.x, vel.z) : 0.0;
			QavViewmodelState.onClientTick(heldType, horizSpeed, client.player.onGround());

			boolean primaryHeld = client.mouseHandler.isMouseGrabbed()
					&& !client.player.isSpectator()
					&& client.options.keyAttack.isDown();
			boolean altHeld = client.mouseHandler.isMouseGrabbed()
					&& !client.player.isSpectator()
					&& client.options.keyUse.isDown();
			QavViewmodelState.syncAutoFireHeld(primaryHeld, altHeld);

			boolean isSpraying = heldType == BloodWeaponType.AEROSOL_CAN && primaryHeld;
			if (wasSpraying && !isSpraying) {
				client.getSoundManager().stop(
						Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "spray_fire"),
						SoundSource.PLAYERS
				);
			}
			wasSpraying = isSpraying;

			if (heldType != null
					&& !client.player.getCooldowns().isOnCooldown(main)) {
				if (heldType.isPrimaryAuto() && primaryHeld) {
					ClientPlayNetworking.send(new BloodNetworking.WeaponFirePayload(false));
				} else if (heldType.isAltAuto() && altHeld) {
					ClientPlayNetworking.send(new BloodNetworking.WeaponFirePayload(true));
				}
			}
		});
	}
}
