package com.bloodmc.weapon;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Pure inventory ammo counting and consumption helper.
 * Supports infinite ammo in Creative mode and total inventory ammo counting for the Blood HUD.
 */
public final class AmmoHelper {
	private AmmoHelper() {}

	public static int countAmmo(Container inventory, @Nullable Item ammoItem) {
		if (ammoItem == null) {
			return -1; // Infinite / melee
		}
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.isEmpty() && stack.is(ammoItem)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	public static boolean hasAmmo(Player player, @Nullable Item ammoItem, int required) {
		if (required <= 0 || ammoItem == null || player.hasInfiniteMaterials()) {
			return true;
		}
		return countAmmo(player.getInventory(), ammoItem) >= required;
	}

	public static boolean consumeAmmo(Player player, @Nullable Item ammoItem, int required) {
		if (required <= 0 || ammoItem == null || player.hasInfiniteMaterials()) {
			return true;
		}
		return consumeFromContainer(player.getInventory(), ammoItem, required);
	}

	/**
	 * Atomically checks and removes {@code required} items of {@code ammoItem} from {@code container}.
	 * If fewer than {@code required} exist, removes nothing and returns {@code false}.
	 */
	public static boolean consumeFromContainer(Container container, Item ammoItem, int required) {
		if (required <= 0) {
			return true;
		}
		if (countAmmo(container, ammoItem) < required) {
			return false;
		}
		int remaining = required;
		for (int i = 0; i < container.getContainerSize() && remaining > 0; i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty() && stack.is(ammoItem)) {
				int take = Math.min(remaining, stack.getCount());
				stack.shrink(take);
				if (stack.isEmpty()) {
					container.setItem(i, ItemStack.EMPTY);
				}
				remaining -= take;
			}
		}
		return remaining == 0;
	}
}
