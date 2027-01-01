package dev.createharmonograph.picture;

import net.minecraft.core.Direction;

/**
 * Where a picture is, compared to the corner of its block. All pictures line up with the blocks around them. Even sizes can't
 * be exactly in the middle, so they get their extra block at the right and at the top.
 *
 * @param corner the bottom left corner of the picture, as x, y and z
 * @param right  the direction to the bottom right corner, for someone who looks at the picture
 * @param up     the direction to the top left corner
 * @param front  the side people look at
 */
public record PictureArea(float[] corner, Direction right, Direction up, Direction front, int size) {

	/** Just far enough from the wall that they don't flicker. */
	private static final float DISTANCE = 0.5f / 16;

	public static PictureArea of(Direction front, int size) {
		Direction right = switch (front) {
			case UP -> Direction.EAST;
			case DOWN -> Direction.WEST;
			default -> front.getCounterClockWise();
		};
		Direction up = front.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;

		int before = (size - 1) / 2;
		float[] corner = new float[3];
		for (int i = 0; i < 3; i++) {
			Direction.Axis axis = Direction.Axis.values()[i];
			corner[i] = 0.5f - (before + 0.5f) * (along(right, axis) + along(up, axis))
				+ (DISTANCE - 0.5f) * along(front, axis);
		}
		return new PictureArea(corner, right, up, front, size);
	}

	/**
	 * A point on the picture.
	 *
	 * @param across from 0 at the left to 1 at the right
	 * @param height from 0 at the bottom to 1 at the top
	 */
	public float at(Direction.Axis axis, float across, float height) {
		return corner[axis.ordinal()] + size * (across * along(right, axis) + height * along(up, axis));
	}

	/** The same, but this far from the wall instead of on the picture. */
	public float at(Direction.Axis axis, float across, float height, float depth) {
		return at(axis, across, height) + (depth - DISTANCE) * along(front, axis);
	}

	private static int along(Direction direction, Direction.Axis axis) {
		return direction.getAxis() == axis ? direction.getAxisDirection()
			.getStep() : 0;
	}
}
