package com.bloodmc.client.hud;

import com.bloodmc.BloodMC;
import com.bloodmc.client.light.BloodDynamicLights;
import com.bloodmc.client.qav.QavAnimation;
import com.bloodmc.client.qav.QavRegistry;
import com.bloodmc.client.qav.QavViewmodelState;
import com.bloodmc.weapon.AmmoHelper;
import com.bloodmc.weapon.BloodWeaponItem;
import com.bloodmc.weapon.BloodWeaponType;
import com.bloodmc.weapon.GunsAkimboState;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;

/**
 * Renders the authentic 2D animated Blood QAV weapon viewmodel and Blood-style ammo HUD.
 */
public class BloodHudRenderer implements HudElement {
	private static final Identifier AKIMBO_ICON = Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "textures/item/guns_akimbo.png");

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		int screenW = graphics.guiWidth();
		int screenH = graphics.guiHeight();

		Player player = mc.player;
		ItemStack mainHand = player.getMainHandItem();
		boolean holdingBloodWeapon = mainHand.getItem() instanceof BloodWeaponItem;

		// Only draw 2D FPS viewmodel in first-person camera when holding a Blood weapon
		if (holdingBloodWeapon && mc.options.getCameraType().isFirstPerson()) {
			BloodWeaponType weaponType = ((BloodWeaponItem) mainHand.getItem()).getWeaponType();
			float lightFactor = computeViewmodelLightFactor(mc, player);
			renderQavViewmodel(graphics, screenW, screenH, lightFactor);
			renderAmmoHud(graphics, mc, player, weaponType, screenW, screenH);
		}

		if (QavViewmodelState.isAkimboActive()) {
			renderAkimboHud(graphics, mc, screenW, screenH, holdingBloodWeapon && mc.options.getCameraType().isFirstPerson());
		}
	}

	private static float computeViewmodelLightFactor(Minecraft mc, Player player) {
		if (mc.level == null || player.hasEffect(MobEffects.NIGHT_VISION)) {
			return 1.0f;
		}
		BlockPos eyePos = BlockPos.containing(player.getEyePosition());
		int blockLight = Math.max(mc.level.getBrightness(LightLayer.BLOCK, eyePos), BloodDynamicLights.getDynamicLight(eyePos));
		int skyLight = Math.max(0, mc.level.getBrightness(LightLayer.SKY, eyePos) - mc.level.getSkyDarken());
		int combined = Math.clamp(Math.max(blockLight, skyLight), 0, 15);
		return 0.14f + 0.86f * (float) Math.pow(combined / 15.0, 0.85);
	}

	private void renderQavViewmodel(GuiGraphicsExtractor graphics, int screenW, int screenH, float lightFactor) {
		QavAnimation anim = QavViewmodelState.getActiveAnimation();
		if (anim == null || anim.frames().isEmpty()) {
			return;
		}

		int frameIdx = anim.frameIndexAt(QavViewmodelState.elapsedSeconds(), QavViewmodelState.isLooping());
		QavAnimation.QavFrame frame = anim.frames().get(frameIdx);

		// Scale Blood's 320x200 virtual coordinate space cleanly to the Minecraft HUD height
		float scale = screenH / 200.0f;
		float offsetX = (screenW - 320.0f * scale) * 0.5f;
		float bobX = QavViewmodelState.getBobX();
		float bobY = QavViewmodelState.getBobY() + QavViewmodelState.getRecoilOffset();

		for (QavAnimation.QavLayer layer : frame.layers()) {
			Identifier tex = QavRegistry.tileTexture(layer.pic());
			float layerScale = layer.scale();
			float drawW = layer.w() * layerScale;
			float drawH = layer.h() * layerScale;

			float vx = anim.originX() + layer.x() + bobX;
			float vy = anim.originY() + layer.y() + bobY;

			float leftV;
			float topV;
			if (layer.isCornerAnchored()) {
				leftV = vx;
				topV = vy;
			} else {
				float effXc = layer.isFlippedX() ? -layer.xc() : layer.xc();
				float effYc = layer.isFlippedY() ? -layer.yc() : layer.yc();
				leftV = vx - (layer.w() * 0.5f + effXc) * layerScale;
				topV = vy - (layer.h() * 0.5f + effYc) * layerScale;
			}

			int sx = Math.round(offsetX + leftV * scale);
			int sy = Math.round(topV * scale);
			int sw = Math.max(1, Math.round(drawW * scale));
			int sh = Math.max(1, Math.round(drawH * scale));

			float u = layer.isFlippedX() ? layer.w() : 0.0f;
			float v = layer.isFlippedY() ? layer.h() : 0.0f;
			int regionW = layer.isFlippedX() ? -layer.w() : layer.w();
			int regionH = layer.isFlippedY() ? -layer.h() : layer.h();

			int argb = layer.argbColor(lightFactor);
			graphics.blit(
					RenderPipelines.GUI_TEXTURED,
					tex,
					sx, sy,
					u, v,
					sw, sh,
					regionW, regionH,
					layer.w(), layer.h(),
					argb
			);
		}
	}

	private void renderAmmoHud(
			GuiGraphicsExtractor graphics,
			Minecraft mc,
			Player player,
			BloodWeaponType weaponType,
			int screenW,
			int screenH
	) {
		Item ammoItem = weaponType.getAmmoItem();
		String ammoText;
		int ammoColor;
		if (ammoItem == null || player.hasInfiniteMaterials()) {
			ammoText = "∞";
			ammoColor = 0xFFFFD055;
		} else {
			int count = AmmoHelper.countAmmo(player.getInventory(), ammoItem);
			ammoText = String.valueOf(count);
			ammoColor = count > 0 ? 0xFFFF3333 : 0xFF888888;
		}

		String weaponName = weaponType.getDisplayName().toUpperCase();
		int panelW = Math.max(106, mc.font.width(weaponName) + 16);
		int panelH = 30;
		int px = screenW - panelW - 10;
		int py = screenH - panelH - 10;

		// Dark gothic Blood HUD frame
		graphics.fill(px, py, px + panelW, py + panelH, 0xCC1A0505);
		graphics.outline(px, py, panelW, panelH, 0xFF8B1A1A);

		graphics.text(mc.font, weaponName, px + 6, py + 4, 0xFFCC9966, true);
		String label = "AMMO: " + ammoText;
		graphics.text(mc.font, label, px + 6, py + 16, ammoColor, true);
	}

	private void renderAkimboHud(
			GuiGraphicsExtractor graphics,
			Minecraft mc,
			int screenW,
			int screenH,
			boolean ammoPanelVisible
	) {
		int remainingTicks = QavViewmodelState.getAkimboRemainingTicks();
		int seconds = (remainingTicks + 19) / 20;
		String label = "AKIMBO " + seconds + "s";

		int panelW = Math.max(106, mc.font.width(label) + 30);
		int panelH = 24;
		int px = screenW - panelW - 10;
		int py = screenH - panelH - (ammoPanelVisible ? 44 : 10);

		graphics.fill(px, py, px + panelW, py + panelH, 0xCC220606);
		graphics.outline(px, py, panelW, panelH, 0xFFD4AF37);

		// Authentic Blood tile 829 Guns Akimbo icon
		graphics.blit(RenderPipelines.GUI_TEXTURED, AKIMBO_ICON, px + 4, py + 4, 0.0f, 0.0f, 16, 16, 16, 16);

		int textColor = remainingTicks <= 100 ? 0xFFFF5555 : 0xFFFFD055;
		graphics.text(mc.font, label, px + 24, py + 5, textColor, true);

		// Remaining duration bar
		float ratio = Math.min(1.0f, Math.max(0.0f, remainingTicks / (float) GunsAkimboState.DURATION_TICKS));
		int barX = px + 24;
		int barY = py + 16;
		int barW = panelW - 29;
		int fillW = Math.round(barW * ratio);
		graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF3A0A0A);
		if (fillW > 0) {
			graphics.fill(barX, barY, barX + fillW, barY + 3, remainingTicks <= 100 ? 0xFFFF3333 : 0xFFFFC133);
		}
	}
}
