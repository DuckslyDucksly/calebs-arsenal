package com.bloodmc.registry;

import com.bloodmc.BloodMC;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

public final class BloodGameRules {
	public static final GameRule<Boolean> BLOOD_WEAPONS_GRIEFING = GameRuleBuilder.forBoolean(false)
			.category(GameRuleCategory.MISC)
			.buildAndRegister(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "blood_weapons_griefing"));

	public static final ExplosionDamageCalculator BLOOD_EXPLOSION_CALCULATOR = new ExplosionDamageCalculator() {
		@Override
		public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
			if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
				return false;
			}
			return super.shouldDamageEntity(explosion, entity);
		}

		@Override
		public float getKnockbackMultiplier(Entity entity) {
			if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
				return 0.0f;
			}
			return super.getKnockbackMultiplier(entity);
		}
	};

	private BloodGameRules() {}

	public static void init() {
		// Triggers static registration
	}

	public static boolean isGriefingEnabled(ServerLevel level) {
		return Boolean.TRUE.equals(level.getGameRules().get(BLOOD_WEAPONS_GRIEFING));
	}

	/**
	 * Performs an authentic Blood explosion that respects the blood_weapons_griefing gamerule.
	 * When griefing is disabled (default), entities still take full blast damage & knockback,
	 * but terrain blocks are neither broken nor ignited.
	 */
	public static void explode(
			ServerLevel level,
			Entity source,
			double x,
			double y,
			double z,
			float power,
			boolean incendiary,
			SoundEvent sound
	) {
		boolean grief = isGriefingEnabled(level);
		Level.ExplosionInteraction interaction = grief
				? Level.ExplosionInteraction.TNT
				: Level.ExplosionInteraction.NONE;
		level.explode(source, null, BLOOD_EXPLOSION_CALCULATOR, x, y, z, power, incendiary && grief, interaction);
		if (sound != null) {
			level.playSound(null, x, y, z, sound, SoundSource.PLAYERS, 1.6f, 0.92f + level.getRandom().nextFloat() * 0.16f);
		}
	}

	/**
	 * Attempts to place fire at the given position only if blood_weapons_griefing is enabled.
	 */
	public static void tryPlaceFire(ServerLevel level, BlockPos pos) {
		if (!isGriefingEnabled(level)) {
			return;
		}
		if (level.isEmptyBlock(pos) && BaseFireBlock.canBePlacedAt(level, pos, net.minecraft.core.Direction.UP)) {
			level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
		}
	}
}
