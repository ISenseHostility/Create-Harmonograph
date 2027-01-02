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
 * @param weightA whether the first arm had a weight, which makes it swing less and less far
 */
public record Stroke(Ratio ratio, int reachA, int reachB, float startA, float startB, DyeColor color, int steps,
	boolean weightA, boolean weightB) {

	public static final int MAX_REACH = 16;
	/** Lines are made of short straight bits. This is how many of them there are for every turn of the fastest arm. */
	private static final int STEPS_PER_TURN = 64;
	/** With a weight, the arms go around the whole pattern at least twice, and the fastest one turns at least this often. */
	private static final int WEIGHTED_TURNS = 16;
	/** How much of its reach an arm with a weight has lost when the line is done. */
	private static final double WEIGHT_LOSS = 0.9;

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
				.forGetter(Stroke::steps),
			// Older drawings don't have these two.
			Codec.BOOL.optionalFieldOf("weight_a", false)
				.forGetter(Stroke::weightA),
			Codec.BOOL.optionalFieldOf("weight_b", false)
				.forGetter(Stroke::weightB))
		.apply(instance, (turnsA, turnsB, reachA, reachB, startA, startB, color, steps, weightA, weightB) -> new Stroke(
			new Ratio(turnsA, turnsB), reachA, reachB, startA, startB, color, steps, weightA, weightB)));

	public Stroke {
		steps = Math.min(steps, total(ratio, weightA || weightB));
	}

	/** A whole line, from start to finish. */
	public static Stroke complete(int turnsA, int turnsB, int reachA, int reachB, DyeColor color) {
		return new Stroke(new Ratio(turnsA, turnsB), reachA, reachB, 0, 0, color, Integer.MAX_VALUE,
			false, false);
	}

	/** The same line from start to finish, with a weight on one or both of the arms. */
	public Stroke withWeights(boolean weightA, boolean weightB) {
		return new Stroke(ratio, reachA, reachB, startA, startB, color, Integer.MAX_VALUE, weightA, weightB);
	}

	/** How many steps it takes until both arms are back where they started. */
	private static int round(Ratio ratio) {
		return ratio.turns() * STEPS_PER_TURN;
	}

	private static int total(Ratio ratio, boolean weighted) {
		if (!weighted)
			return round(ratio);
		int turns = Math.max(1, ratio.turns());
		return round(ratio) * Math.max(2, (WEIGHTED_TURNS + turns - 1) / turns);
	}

	/** How many steps it takes until the line closes, or until the weights have almost stopped it. */
	public int total() {
		return total(ratio, isWeighted());
	}

	public boolean isWeighted() {
		return weightA || weightB;
	}

	public boolean isComplete() {
		return steps >= total();
	}

	public Stroke withSteps(int steps) {
		return new Stroke(ratio, reachA, reachB, startA, startB, color, steps, weightA, weightB);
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
		return startA + 360f * ratio.a() * step / round(ratio);
	}

	public float angleB(float step) {
		return startB + 360f * ratio.b() * step / round(ratio);
	}

	/** How much of its reach the first arm still has, from 1 at the start of a line. Without a weight, it stays 1. */
	public double swingA(float step) {
		return swing(weightA, step);
	}

	public double swingB(float step) {
		return swing(weightB, step);
	}

	private double swing(boolean weight, float step) {
		return weight ? 1 - WEIGHT_LOSS * step / total() : 1;
	}

	/**
	 * Where the pen is on the sheet, from -1 at the left edge to 1 at the right edge. The arms add up: that is the whole trick.
	 */
	public double penX(float step) {
		return (offsetX(angleA(step), reachA) * swingA(step) + offsetX(angleB(step), reachB) * swingB(step)) / 2;
	}

	/** The same from top to bottom. */
	public double penY(float step) {
		return (offsetY(angleA(step), reachA) * swingA(step) + offsetY(angleB(step), reachB) * swingB(step)) / 2;
	}

	/** How far an arm moves the pen, where 1 is the farthest it can. At 0 degrees it points down, to the south. */
	public static double offsetX(float angle, int reach) {
		return Math.sin(Math.toRadians(angle)) * reach / MAX_REACH;
	}

	public static double offsetY(float angle, int reach) {
		return Math.cos(Math.toRadians(angle)) * reach / MAX_REACH;
	}
}
