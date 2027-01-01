package dev.createharmonograph.client;

import org.joml.Vector3f;

import dev.createharmonograph.picture.PictureArea;
import net.minecraft.core.Direction.Axis;

/**
 * The corners of the frame around a picture: four bars with slanted ends. Their thickness is the same for every size. The
 * numbers about the texture have to match tools/make_models.py.
 */
final class FrameShape {

	/** From the edge of the picture's area to the outside and the inside of a bar, in blocks. It covers the edge of the paper. */
	private static final float OUTSIDE = 0.25f / 16;
	private static final float INSIDE = 1.5f / 16;
	/** How far it sticks out of the wall. */
	private static final float DEPTH = 1.25f / 16;

	/** Which rows of the texture are for what. The bars that the light doesn't reach have their own ones. */
	private static final float ROW = 1 / 16f;
	private static final int FRONT_ROWS = 3;
	private static final int OUTSIDE_ROW = 3;
	private static final int INSIDE_ROW = 4;
	private static final int DARK_ROWS = 8;

	private FrameShape() {}

	interface Corners {

		/** Gets four of these for every side, counterclockwise for someone who looks at it. */
		void add(Vector3f pos, float u, float v);
	}

	static void build(PictureArea area, Corners corners) {
		// From the bottom, counterclockwise. The light comes from the top left.
		for (int bar = 0; bar < 4; bar++)
			// The texture is one block long, so every block gets its own piece.
			for (int block = 0; block < area.size(); block++)
				buildPiece(new Bar(area, bar, block, corners));
	}

	private static void buildPiece(Bar bar) {
		float front = bar.number < 2 ? DARK_ROWS * ROW : 0;
		float outside = front + OUTSIDE_ROW * ROW;
		float inside = front + INSIDE_ROW * ROW;

		bar.start(OUTSIDE, DEPTH, front);
		bar.end(OUTSIDE, DEPTH, front);
		bar.end(INSIDE, DEPTH, front + FRONT_ROWS * ROW);
		bar.start(INSIDE, DEPTH, front + FRONT_ROWS * ROW);

		bar.start(OUTSIDE, 0, outside + ROW);
		bar.end(OUTSIDE, 0, outside + ROW);
		bar.end(OUTSIDE, DEPTH, outside);
		bar.start(OUTSIDE, DEPTH, outside);

		bar.start(INSIDE, DEPTH, inside);
		bar.end(INSIDE, DEPTH, inside);
		bar.end(INSIDE, 0, inside + ROW);
		bar.start(INSIDE, 0, inside + ROW);
	}

	/** One block of a bar. */
	private record Bar(PictureArea area, int number, int block, Corners corners) {

		/** The bars get shorter to the inside, which makes their ends slanted. */
		void start(float inwards, float depth, float v) {
			add(Math.max(block, inwards), inwards, depth, v);
		}

		void end(float inwards, float depth, float v) {
			add(Math.min(block + 1, area.size() - inwards), inwards, depth, v);
		}

		private void add(float along, float inwards, float depth, float v) {
			float size = area.size();
			float across = switch (number) {
				case 0 -> along;
				case 1 -> size - inwards;
				case 2 -> size - along;
				default -> inwards;
			};
			float height = switch (number) {
				case 0 -> inwards;
				case 1 -> along;
				case 2 -> size - inwards;
				default -> size - along;
			};
			corners.add(new Vector3f(area.at(Axis.X, across / size, height / size, depth),
				area.at(Axis.Y, across / size, height / size, depth), area.at(Axis.Z, across / size, height / size, depth)),
				along - block, v);
		}
	}
}
