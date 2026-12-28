package dev.createharmonograph.drawing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.DyeColor;

/**
 * One line that the pen drew. It isn't stored as a picture or a list of points, but as the settings of the machine: that is
 * enough to draw it again.
 *
 * @param ratio  how the arms turned
 * @param reachA how far the first arm reaches, from 1 to {@link #MAX_REACH}
 * @param startA the angle the first arm started at, in degrees
 * @param steps  how much of the line has been drawn, up to {@link #total()}
 */
public record Stroke(Ratio ratio, int reachA, int reachB, float startA, float startB, DyeColor color, int steps) {

	public static final int MAX_REACH = 16;
	/** Lines are made of short straight bits. This is how many of them there are for every turn of the fastest arm. */
	private static final int STEPS_PER_TURN = 64;

	private static final Codec<Integer> TURNS = Codec.intRange(-Ratio.MAX, Ratio.MAX);
	private static final Codec<Integer> REACH = Codec.intRange(1, MAX_REACH);

	public static final Codec<Stroke> CODEC = RecordCodecBuilder.create(instance -> instance
		.group(TURNS.fieldOf("turns_a")
			.forGetter(stroke -> stroke.ratio.a()),
			TURNS.fieldOf("turns_b")
				.forGetter(stroke -> stroke.ratio.b()),
			REACH.fieldOf("reach_a")
				.forGetter(Stroke::reachA),
			REACH.fieldOf("reach_b")
				.forGetter(Stroke::reachB),
			Codec.FLOAT.optionalFieldOf("start_a", 0f)
				.forGetter(Stroke::startA),
			Codec.FLOAT.optionalFieldOf("start_b", 0f)
				.forGetter(Stroke::startB),
			DyeColor.CODEC.fieldOf("color")
				.forGetter(Stroke::color),
			Codec.intRange(0, Integer.MAX_VALUE)
				.fieldOf("steps")
				.forGetter(Stroke::steps))
		.apply(instance, (turnsA, turnsB, reachA, reachB, startA, startB, color, steps) -> new Stroke(
			new Ratio(turnsA, turnsB), reachA, reachB, startA, startB, color, steps)));

	public Stroke {
		steps = Math.min(steps, total(ratio));
	}

	/** A whole line, from start to finish. */
	public static Stroke complete(int turnsA, int turnsB, int reachA, int reachB, DyeColor color) {
		return new Stroke(new Ratio(turnsA, turnsB), reachA, reachB, 0, 0, color, Integer.MAX_VALUE);
	}

	private static int total(Ratio ratio) {
		return ratio.turns() * STEPS_PER_TURN;
	}

	/** How many steps it takes until the line closes. */
	public int total() {
		return total(ratio);
	}

	public boolean isComplete() {
		return steps >= total();
	}

	public Stroke withSteps(int steps) {
		return new Stroke(ratio, reachA, reachB, startA, startB, color, steps);
	}

	/** Whether this is the same line, no matter how much of it has been drawn. */
	public boolean isSameLine(Stroke other) {
		return equals(other.withSteps(steps));
	}

	/** How many steps the pen moves if the fastest arm turns this many degrees. */
	public static float stepsFor(float degrees) {
		return Math.abs(degrees) / 360 * STEPS_PER_TURN;
	}

	public float angleA(float step) {
		return startA + 360f * ratio.a() * step / total();
	}

	public float angleB(float step) {
		return startB + 360f * ratio.b() * step / total();
	}

	/**
	 * Where the pen is on the sheet, from -1 at the left edge to 1 at the right edge. The arms add up: that is the whole trick.
	 */
	public double penX(float step) {
		return (offsetX(angleA(step), reachA) + offsetX(angleB(step), reachB)) / 2;
	}

	/** The same from top to bottom. */
	public double penY(float step) {
		return (offsetY(angleA(step), reachA) + offsetY(angleB(step), reachB)) / 2;
	}

	/** How far an arm moves the pen, where 1 is the farthest it can. At 0 degrees it points down, to the south. */
	public static double offsetX(float angle, int reach) {
		return Math.sin(Math.toRadians(angle)) * reach / MAX_REACH;
	}

	public static double offsetY(float angle, int reach) {
		return Math.cos(Math.toRadians(angle)) * reach / MAX_REACH;
	}
}
