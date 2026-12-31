package com.bloodmc.weapon;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Optional;

/**
 * Reads vanilla enchantment levels on BloodMC weapons and computes gameplay modifiers.
 */
public final class BloodEnchantmentHelper {
	private BloodEnchantmentHelper() {}

	public static int getLevel(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key) {
		if (stack.isEmpty()) {
			return 0;
		}
		Optional<Holder.Reference<Enchantment>> holder = level.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.get(key);
		return holder.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
	}

	public static float powerDamageMultiplier(int powerLevel) {
		return 1.0f + 0.12f * Math.max(0, powerLevel);
	}

	public static int quickChargeCooldown(int baseTicks, int quickChargeLevel) {
		int clamped = Math.min(3, Math.max(0, quickChargeLevel));
		return Math.max(1, Math.round(baseTicks * (1.0f - 0.15f * clamped)));
	}

	public static float sharpnessBonus(int sharpLevel) {
		return sharpLevel > 0 ? 0.5f * sharpLevel + 0.5f : 0.0f;
	}

	public static float typeBonus(int smiteOrBaneLevel) {
		return 2.5f * Math.max(0, smiteOrBaneLevel);
	}

	public static double punchKnockbackBonus(int punchLevel) {
		return 0.12 * Math.max(0, punchLevel);
	}

	public static int flameIgniteSeconds(int flameLevel) {
		return flameLevel > 0 ? 5 : 0;
	}

	public static int fireAspectSeconds(int fireAspectLevel) {
		return 4 * Math.max(0, fireAspectLevel);
	}

	public static boolean hasInfinity(ServerLevel level, ItemStack stack) {
		return getLevel(level, stack, Enchantments.INFINITY) > 0;
	}

	public static boolean hasMultishot(ServerLevel level, ItemStack stack) {
		return getLevel(level, stack, Enchantments.MULTISHOT) > 0;
	}
}
