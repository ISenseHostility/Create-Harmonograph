package dev.createharmonograph.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.drawing.Drawing;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Makes textures of drawings while someone looks at them, and cleans them up after that. */
final class SheetTextures {

	private static final int KEEP_MILLISECONDS = 10_000;

	private static final Map<Object, Sheet> SHEETS = new HashMap<>();
	private static long lastCleanup;
	private static int counter;

	private SheetTextures() {}

	/** For drawings that don't change. The same drawing in two places shares one texture. */
	static ResourceLocation get(Drawing drawing) {
		return get(drawing, drawing);
	}

	/** For a drawing that isn't done yet. The owner is what it belongs to, so that it can keep using the same texture. */
	static ResourceLocation get(Object owner, Drawing drawing) {
		long now = Util.getMillis();
		if (now - lastCleanup > KEEP_MILLISECONDS)
			cleanUp(now);
		Sheet sheet = SHEETS.computeIfAbsent(owner, o -> new Sheet());
		sheet.lastUsed = now;
		sheet.show(drawing);
		return sheet.location;
	}

	private static void cleanUp(long now) {
		lastCleanup = now;
		for (Iterator<Sheet> iterator = SHEETS.values()
			.iterator(); iterator.hasNext();) {
			Sheet sheet = iterator.next();
			if (now - sheet.lastUsed <= KEEP_MILLISECONDS)
				continue;
			Minecraft.getInstance()
				.getTextureManager()
				.release(sheet.location);
			iterator.remove();
		}
	}

	private static class Sheet {

		private final Canvas canvas = new Canvas();
		private final DynamicTexture texture = new DynamicTexture(Canvas.SIZE, Canvas.SIZE, false);
		private final ResourceLocation location = CreateHarmonograph.id("sheet/" + counter++);
		private long lastUsed;

		Sheet() {
			Minecraft.getInstance()
				.getTextureManager()
				.register(location, texture);
			upload();
		}

		void show(Drawing drawing) {
			if (canvas.show(drawing))
				upload();
		}

		private void upload() {
			NativeImage image = texture.getPixels();
			for (int y = 0; y < Canvas.SIZE; y++)
				for (int x = 0; x < Canvas.SIZE; x++) {
					int rgb = canvas.getPixel(x, y);
					// The game wants the red and blue the other way around.
					image.setPixelRGBA(x, y, 0xFF000000 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16);
				}
			texture.upload();
		}
	}
}
