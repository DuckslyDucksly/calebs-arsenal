package com.bloodmc.weapon;

import com.bloodmc.network.BloodNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks the server-side timed Guns Akimbo dual-wield state per player (30 seconds = 600 ticks).
 */
public final class GunsAkimboState {
	public static final int DURATION_TICKS = 600;

	private static final Map<UUID, Integer> REMAINING_TICKS = new ConcurrentHashMap<>();

	private GunsAkimboState() {}

	public static int activate(UUID playerId) {
		return activate(playerId, DURATION_TICKS);
	}

	public static int activate(UUID playerId, int durationTicks) {
		int clamped = Math.max(0, durationTicks);
		if (clamped == 0) {
			REMAINING_TICKS.remove(playerId);
		} else {
			boolean wasActive = REMAINING_TICKS.getOrDefault(playerId, 0) > 0;
			REMAINING_TICKS.put(playerId, clamped);
			if (!wasActive) {
				// Entering Guns Akimbo loads fresh dual chambers (e.g., 4-shell Sawed-Off)
				BloodWeaponItem.clearPlayerState(playerId);
			}
		}
		return clamped;
	}

	public static void activateAndSync(ServerPlayer player) {
		int ticks = activate(player.getUUID());
		BloodNetworking.sendAkimboSync(player, ticks);
	}

	public static boolean isActive(UUID playerId) {
		return getRemainingTicks(playerId) > 0;
	}

	public static int getRemainingTicks(UUID playerId) {
		return REMAINING_TICKS.getOrDefault(playerId, 0);
	}

	public static void clear(UUID playerId) {
		REMAINING_TICKS.remove(playerId);
	}

	public static void clearAll() {
		REMAINING_TICKS.clear();
	}

	/**
	 * Advances all active Akimbo timers by 1 tick.
	 * Returns true if the specified player's timer expired on this tick.
	 */
	public static boolean tickPlayer(UUID playerId) {
		Integer current = REMAINING_TICKS.get(playerId);
		if (current == null) {
			return false;
		}
		int next = current - 1;
		if (next <= 0) {
			REMAINING_TICKS.remove(playerId);
			return true;
		}
		REMAINING_TICKS.put(playerId, next);
		return false;
	}

	public static void tickServer(MinecraftServer server) {
		if (REMAINING_TICKS.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, Integer>> it = REMAINING_TICKS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Integer> entry = it.next();
			UUID playerId = entry.getKey();
			ServerPlayer player = server.getPlayerList().getPlayer(playerId);
			if (player == null) {
				it.remove();
				continue;
			}
			if (player.isDeadOrDying()) {
				it.remove();
				BloodNetworking.sendAkimboSync(player, 0);
				continue;
			}
			int next = entry.getValue() - 1;
			if (next <= 0) {
				it.remove();
				BloodNetworking.sendAkimboSync(player, 0);
			} else {
				entry.setValue(next);
				// Periodic resync every 2 seconds to keep client HUD exact
				if (next % 40 == 0) {
					BloodNetworking.sendAkimboSync(player, next);
				}
			}
		}
	}
}
