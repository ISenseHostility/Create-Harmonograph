package dev.createharmonograph.drawing;

import java.util.Arrays;

import net.minecraft.world.item.DyeColor;

/**
 * Turns a {@link Drawing} into pixels. It remembers what it has drawn already, so a line that gets longer every tick only
 * costs the new bit.
 */
public class Canvas {

	/** The same as a map. */
	public static final int SIZE = 128;
	/** How far from the middle the pen can get, in pixels. The rest is the edge of the paper. */
	public static final float RADIUS = 58;

	private static final int PAPER = 0xF2E7CD;
	private static final int PAPER_EDGE = 0xDBC9A6;

	/** The colour of the ink for every dye. Darker than the dyes themselves, or some would be hard to see on paper. */
	private static final int[] INKS = { 0xFFFDF6, 0xD6681E, 0xB23A96, 0x348EC4, 0xDEA81C, 0x68A824, 0xE06E92, 0x5C5860,
		0x969292, 0x188088, 0x6C3096, 0x2C3A96, 0x6C4228, 0x426422, 0xAA2626, 0x221E26 };

	private final int[] pixels = new int[SIZE * SIZE];
	/** What was there before the last line, and how much ink that line left on every pixel. */
	private final int[] below = new int[SIZE * SIZE];
	private final float[] ink = new float[SIZE * SIZE];

	private Drawing drawn = Drawing.BLANK;

	public Canvas() {
		clear();
	}

	public static int inkColor(DyeColor color) {
		return INKS[color.getId() % INKS.length];
	}

	/** The colour of a pixel, as 0xRRGGBB. */
	public int getPixel(int x, int y) {
		return pixels[y * SIZE + x];
	}

	/** @return whether anything changed */
	public boolean show(Drawing drawing) {
		if (drawing.equals(drawn))
			return false;
		if (!continues(drawing))
			clear();
		int done = drawn.strokes()
			.size();
		for (int i = Math.max(0, done - 1); i < drawing.strokes()
			.size(); i++) {
			Stroke stroke = drawing.strokes()
				.get(i);
			int from = 0;
			if (i < done)
				from = drawn.strokes()
					.get(i)
					.steps();
			else
				startLine();
			for (int step = from; step < stroke.steps(); step++)
				line(stroke, step);
		}
		drawn = drawing;
		return true;
	}

	/** Whether the new drawing has everything on it that is on this canvas already. */
	private boolean continues(Drawing drawing) {
		int done = drawn.strokes()
			.size();
		if (done == 0)
			return true;
		if (drawing.strokes()
			.size() < done)
			return false;
		Stroke last = drawn.strokes()
			.get(done - 1);
		Stroke same = drawing.strokes()
			.get(done - 1);
		return last.isSameLine(same) && last.steps() <= same.steps() && drawing.strokes()
			.subList(0, done - 1)
			.equals(drawn.strokes()
				.subList(0, done - 1));
	}

	private void clear() {
		drawn = Drawing.BLANK;
		for (int y = 0; y < SIZE; y++)
			for (int x = 0; x < SIZE; x++) {
				boolean edge = x < 2 || y < 2 || x >= SIZE - 2 || y >= SIZE - 2;
				pixels[y * SIZE + x] = edge ? PAPER_EDGE : grain(x / 4, y / 4);
			}
		startLine();
	}

	/** Paper isn't one even colour. */
	private static int grain(int x, int y) {
		int random = (x * 73856093 ^ y * 19349663) >>> 7;
		int lighter = random % 5 - 2;
		return PAPER + lighter * 0x010101;
	}

	private void startLine() {
		System.arraycopy(pixels, 0, below, 0, pixels.length);
		Arrays.fill(ink, 0);
	}

	private void line(Stroke stroke, int step) {
		double x = SIZE / 2.0 + stroke.penX(step) * RADIUS;
		double y = SIZE / 2.0 + stroke.penY(step) * RADIUS;
		double dx = SIZE / 2.0 + stroke.penX(step + 1) * RADIUS - x;
		double dy = SIZE / 2.0 + stroke.penY(step + 1) * RADIUS - y;
		int color = inkColor(stroke.color());
		int dots = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) * 2));
		for (int i = 0; i < dots; i++)
			dot(x + dx * i / dots, y + dy * i / dots, color);
	}

	/** Spreads the ink over the 4 pixels around a point, which makes the lines smooth. */
	private void dot(double x, double y, int color) {
		int left = (int) Math.floor(x - 0.5);
		int top = (int) Math.floor(y - 0.5);
		float right = (float) (x - 0.5 - left);
		float down = (float) (y - 0.5 - top);
		wet(left, top, (1 - right) * (1 - down), color);
		wet(left + 1, top, right * (1 - down), color);
		wet(left, top + 1, (1 - right) * down, color);
		wet(left + 1, top + 1, right * down, color);
	}

	private void wet(int x, int y, float amount, int color) {
		if (x < 0 || y < 0 || x >= SIZE || y >= SIZE)
			return;
		int i = y * SIZE + x;
		amount = Math.min(1, amount * 1.6f);
		if (amount <= ink[i])
			return;
		ink[i] = amount;
		pixels[i] = mix(below[i], color, amount);
	}

	private static int mix(int from, int to, float amount) {
		int result = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int a = from >> shift & 0xFF;
			int b = to >> shift & 0xFF;
			result |= Math.round(a + (b - a) * amount) << shift;
		}
		return result;
	}
}
