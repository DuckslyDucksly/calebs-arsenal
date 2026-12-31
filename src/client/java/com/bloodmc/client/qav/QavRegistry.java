package com.bloodmc.client.qav;

import com.bloodmc.BloodMC;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class QavRegistry {
	private static final Map<String, QavAnimation> CACHE = new ConcurrentHashMap<>();

	private QavRegistry() {}

	public static void clearCache() {
		CACHE.clear();
	}

	@Nullable
	public static QavAnimation get(String qavName) {
		if (qavName == null || qavName.isEmpty()) {
			return null;
		}
		String key = qavName.toLowerCase();
		QavAnimation cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}

		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getResourceManager() == null) {
			return null;
		}
		Identifier loc = Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "qav/" + key + ".json");
		Optional<Resource> res = mc.getResourceManager().getResource(loc);
		if (res.isEmpty()) {
			BloodMC.LOGGER.warn("Missing QAV animation resource: {}", loc);
			return null;
		}
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
			QavAnimation anim = QavAnimation.fromJson(reader);
			CACHE.put(key, anim);
			return anim;
		} catch (Exception e) {
			BloodMC.LOGGER.error("Failed to load QAV animation {}", loc, e);
			return null;
		}
	}

	public static Identifier tileTexture(int picnum) {
		return Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "textures/qav/tile_" + picnum + ".png");
	}
}
