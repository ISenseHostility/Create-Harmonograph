package dev.createharmonograph.drawing;

/**
 * The speeds of the two arms, as the smallest whole numbers that have the same ratio. For 32 and -64 RPM that is 1 to -2.
 * <p>
 * This is what decides the pattern: after this many turns, both arms are back where they started and the line closes.
 */
public record Ratio(int a, int b) {

	/** The highest number there can be in a ratio. Speeds that need a higher one are rounded to the closest that doesn't. */
	public static final int MAX = 32;
	/** How far off a simple ratio can be and still count. Create's own speeds are often not exactly round. */
	private static final double CLOSE_ENOUGH = 0.0005;

	/** Neither speed can be 0. */
	public static Ratio of(float speedA, float speedB) {
		boolean aIsFaster = Math.abs(speedA) >= Math.abs(speedB);
		double exact = Math.abs(aIsFaster ? speedB / speedA : speedA / speedB);
		int slow = 1;
		int fast = MAX;
		double smallestError = Double.MAX_VALUE;
		for (int candidate = 1; candidate <= MAX && smallestError > CLOSE_ENOUGH; candidate++) {
			int numerator = Math.max(1, (int) Math.round(exact * candidate));
			double error = Math.abs(exact - (double) numerator / candidate);
			if (error < smallestError) {
				smallestError = error;
				slow = numerator;
				fast = candidate;
			}
		}
		return new Ratio((int) Math.signum(speedA) * (aIsFaster ? fast : slow),
			(int) Math.signum(speedB) * (aIsFaster ? slow : fast));
	}

	/**
	 * How many points or petals the pattern has. Arms that turn the same way take points away from each other, and arms that
	 * turn opposite ways add them up. 0 means that it is a circle.
	 */
	public int points() {
		return Math.abs(a - b);
	}

	/** How often the fastest arm has to go around before the line closes. */
	public int turns() {
		return Math.max(Math.abs(a), Math.abs(b));
	}
}
