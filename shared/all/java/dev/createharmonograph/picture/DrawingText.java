package dev.createharmonograph.picture;

import java.util.ArrayList;
import java.util.List;

import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Ratio;
import dev.createharmonograph.drawing.Stroke;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Describes drawings in words. */
public final class DrawingText {

	/** Longer lists don't fit on the screen. */
	private static final int MAX_LINES = 6;

	private DrawingText() {}

	/** For the tooltip of the item: the settings of every line, so that people can draw it again. */
	public static List<Component> describe(Drawing drawing) {
		List<Component> lines = new ArrayList<>();
		List<Stroke> strokes = drawing.strokes();
		int shown = strokes.size() > MAX_LINES ? MAX_LINES - 1 : strokes.size();
		for (Stroke stroke : strokes.subList(0, shown))
			lines.add(Component.literal("\u25cf ")
				.withStyle(style -> style.withColor(Canvas.inkColor(stroke.color())))
				.append(Component.translatable("create_harmonograph.line" + weights(stroke), ratio(stroke.ratio()),
					pattern(stroke.ratio(), stroke.reachA(), stroke.reachB()))
					.withStyle(ChatFormatting.GRAY)));
		if (shown < strokes.size())
			lines.add(Component.translatable("create_harmonograph.more_lines", strokes.size() - shown)
				.withStyle(ChatFormatting.DARK_GRAY));
		return lines;
	}

	/** The end of the text's name, for lines that an arm with a weight drew. */
	private static String weights(Stroke stroke) {
		return !stroke.isWeighted() ? "" : stroke.weightA() && stroke.weightB() ? "_with_two_weights" : "_with_one_weight";
	}

	/** For example "1 : -2". Turning both arms around draws the same thing, so the first number is never negative. */
	public static MutableComponent ratio(Ratio ratio) {
		int side = Integer.signum(ratio.a());
		return Component.literal(side * ratio.a() + " : " + side * ratio.b());
	}

	/** What a line looks like. The reach of the arms only changes the name of the simplest ones. */
	public static MutableComponent pattern(Ratio ratio, int reachA, int reachB) {
		String name = switch (ratio.points()) {
			case 0 -> "circle";
			case 1 -> ratio.turns() == 2 ? "heart" : "spiral";
			case 2 -> ratio.turns() == 1 ? reachA == reachB ? "line" : "oval" : "points";
			default -> "points";
		};
		return Component.translatable("create_harmonograph.pattern." + name, ratio.points());
	}
}
