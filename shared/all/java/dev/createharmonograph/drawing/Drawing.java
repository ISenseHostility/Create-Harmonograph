package dev.createharmonograph.drawing;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

/** Everything on one sheet of paper, from the first line to the last. Drawings never change: adding a line makes a new one. */
public record Drawing(List<Stroke> strokes) {

	/** How many lines fit on one sheet. */
	public static final int MAX_STROKES = 32;

	public static final Drawing BLANK = new Drawing(List.of());

	public static final Codec<Drawing> CODEC = Stroke.CODEC.listOf()
		.xmap(Drawing::new, Drawing::strokes);

	public Drawing {
		strokes = List.copyOf(strokes.subList(0, Math.min(strokes.size(), MAX_STROKES)));
	}

	public static Drawing of(Stroke... strokes) {
		return new Drawing(List.of(strokes));
	}

	public Drawing with(Stroke stroke) {
		List<Stroke> all = new ArrayList<>(strokes);
		all.add(stroke);
		return new Drawing(all);
	}

	public boolean isBlank() {
		return strokes.isEmpty();
	}

	public boolean isFull() {
		return strokes.size() >= MAX_STROKES;
	}
}
