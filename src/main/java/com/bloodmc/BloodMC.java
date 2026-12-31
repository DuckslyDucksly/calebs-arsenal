package com.bloodmc;

import com.bloodmc.network.BloodNetworking;
import com.bloodmc.registry.BloodEntities;
import com.bloodmc.registry.BloodGameRules;
import com.bloodmc.registry.BloodItems;
import com.bloodmc.registry.BloodSounds;
import com.bloodmc.weapon.BloodWeaponItem;
import com.bloodmc.weapon.GunsAkimboState;
import com.bloodmc.weapon.RapidDamageBatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BloodMC implements ModInitializer {
	public static final String MOD_ID = "bloodmc";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		BloodSounds.init();
		BloodGameRules.init();
		BloodItems.init();
		BloodEntities.init();
		BloodNetworking.registerPayloads();
		BloodNetworking.registerServerReceivers();
		ServerTickEvents.END_SERVER_TICK.register(GunsAkimboState::tickServer);
		ServerTickEvents.END_SERVER_TICK.register(RapidDamageBatcher::flushServer);
		ServerTickEvents.END_SERVER_TICK.register(BloodWeaponItem::tickServer);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (entity instanceof ServerPlayer deadPlayer) {
				BloodWeaponItem.clearPlayerState(deadPlayer.getUUID());
			}
			Entity attacker = damageSource.getEntity();
			if (attacker instanceof ServerPlayer player && entity != player) {
				BloodNetworking.sendKillVoiceline(player);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			BloodWeaponItem.clearPlayerState(handler.player.getUUID());
			GunsAkimboState.clear(handler.player.getUUID());
		});
		LOGGER.info("Caleb's Arsenal initialized — I live... again!");
	}
}
