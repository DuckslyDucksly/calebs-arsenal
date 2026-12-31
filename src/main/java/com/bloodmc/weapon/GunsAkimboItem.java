package com.bloodmc.weapon;

import com.bloodmc.registry.BloodSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Craftable Guns Akimbo powerup consumable.
 * Grants 30 seconds of dual-wielding for Flare Pistol, Sawed-Off Shotgun,
 * Tommy Gun, Napalm Launcher, and Tesla Cannon.
 */
public class GunsAkimboItem extends Item {
	public GunsAkimboItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			GunsAkimboState.activateAndSync(serverPlayer);
			serverLevel.playSound(
					null,
					player.getX(), player.getY(), player.getZ(),
					BloodSounds.POWERUP,
					SoundSource.PLAYERS,
					1.0f,
					1.0f
			);
			serverLevel.sendParticles(
					ParticleTypes.FLAME,
					player.getX(), player.getEyeY() - 0.3, player.getZ(),
					16, 0.4, 0.4, 0.4, 0.06
			);
			if (!player.hasInfiniteMaterials()) {
				stack.shrink(1);
			}
			player.getCooldowns().addCooldown(stack.isEmpty() ? new ItemStack(this) : stack, 10);
		}
		return InteractionResult.SUCCESS;
	}
}
