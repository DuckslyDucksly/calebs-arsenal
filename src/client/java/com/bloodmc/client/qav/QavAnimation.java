package com.bloodmc.client.qav;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Authentic Blood (1997) QAV 2D weapon viewmodel animation model.
 * Coordinates are in Blood's native 320x200 virtual screen space, and timing is in Blood's 120 Hz clock.
 */
public record QavAnimation(
		String name,
		int nFrames,
		int ticksPerFrame,
		int duration,
		int originX,
		int originY,
		List<QavFrame> frames
) {
	public record QavFrame(int callbackId, int soundId, List<QavLayer> layers) {}

	public record QavLayer(
			int pic,
			int x,
			int y,
			int z,
			int stat,
			int shade,
			int w,
			int h,
			int xc,
			int yc
	) {
		public float scale() {
			return z > 0 ? z / 65536.0f : 1.0f;
		}

		public boolean isCornerAnchored() {
			return (stat & 0x10) != 0;
		}

		public boolean isTranslucent() {
			return (stat & 0x01) != 0;
		}

		public boolean isTranslucentReverse() {
			return (stat & 0x20) != 0;
		}

		public boolean isFlippedY() {
			return (stat & 0x04) != 0;
		}

		public boolean isFlippedX() {
			return (stat & 0x100) != 0;
		}

		public boolean isFullbright() {
			return shade <= -64;
		}

		public int argbColor() {
			if (isTranslucent() && isTranslucentReverse()) {
				return 0x55FFFFFF; // 33% alpha (Blood RS_TRANS1 | RS_TRANS2)
			}
			if (isTranslucent()) {
				return 0xAAFFFFFF; // 66% alpha (Blood RS_TRANS1)
			}
			return 0xFFFFFFFF;
		}

		public int argbColor(float lightFactor) {
			int base = argbColor();
			if (isFullbright()) {
				return base;
			}
			float f = Math.clamp(lightFactor, 0.14f, 1.0f);
			int c = Math.round(255.0f * f);
			return (base & 0xFF000000) | (c << 16) | (c << 8) | c;
		}
	}

	/**
	 * Total animation duration in seconds (Blood's clock is 120 ticks/sec).
	 */
	public float durationSeconds() {
		int totalTicks = Math.max(1, nFrames * Math.max(1, ticksPerFrame));
		return totalTicks / 120.0f;
	}

	/**
	 * Returns the frame index for a given elapsed time in seconds.
	 */
	public int frameIndexAt(float elapsedSeconds, boolean loop) {
		if (frames.isEmpty()) {
			return 0;
		}
		float bloodTicks = elapsedSeconds * 120.0f;
		int tpf = Math.max(1, ticksPerFrame);
		int rawFrame = (int) (bloodTicks / tpf);
		if (loop) {
			return Math.floorMod(rawFrame, frames.size());
		}
		return Math.min(rawFrame, frames.size() - 1);
	}

	public static QavAnimation fromJson(Reader reader) {
		JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
		String name = root.get("name").getAsString();
		int nFrames = root.get("nFrames").getAsInt();
		int tpf = root.get("ticksPerFrame").getAsInt();
		int dur = root.get("duration").getAsInt();
		int ox = root.get("originX").getAsInt();
		int oy = root.get("originY").getAsInt();

		List<QavFrame> frames = new ArrayList<>();
		JsonArray framesArr = root.getAsJsonArray("frames");
		for (JsonElement fe : framesArr) {
			JsonObject fo = fe.getAsJsonObject();
			int cb = fo.get("cb").getAsInt();
			int snd = fo.get("snd").getAsInt();
			List<QavLayer> layers = new ArrayList<>();
			for (JsonElement le : fo.getAsJsonArray("layers")) {
				JsonObject lo = le.getAsJsonObject();
				layers.add(new QavLayer(
						lo.get("pic").getAsInt(),
						lo.get("x").getAsInt(),
						lo.get("y").getAsInt(),
						lo.get("z").getAsInt(),
						lo.get("stat").getAsInt(),
						lo.get("shade").getAsInt(),
						lo.get("w").getAsInt(),
						lo.get("h").getAsInt(),
						lo.get("xc").getAsInt(),
						lo.get("yc").getAsInt()
				));
			}
			frames.add(new QavFrame(cb, snd, layers));
		}
		return new QavAnimation(name, nFrames, tpf, dur, ox, oy, frames);
	}
}
