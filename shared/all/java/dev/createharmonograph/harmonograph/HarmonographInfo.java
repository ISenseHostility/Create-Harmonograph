package dev.createharmonograph.harmonograph;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Ratio;
import dev.createharmonograph.picture.DrawingText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What goggles say about a Harmonograph: what it still needs, or what it is drawing. */
public final class HarmonographInfo {

	private static final String KEY = "create_harmonograph.goggles.";
	/** Create starts every line like this, to leave room for the picture of the goggles. */
	private static final String INDENT = "    ";

	private HarmonographInfo() {}

	public static boolean addTo(List<Component> tooltip, HarmonographBlockEntity harmonograph) {
		add(tooltip, 0, Component.translatable("block.create_harmonograph.harmonograph")
			.append(":"));

		List<DrawingArmBlockEntity> arms = harmonograph.getArms();
		if (arms.size() < 2)
			addNeed(tooltip, "needs_arms");
		if (harmonograph.getSheet() == null)
			addNeed(tooltip, "needs_paper");
		else if (harmonograph.getInk() == null)
			addNeed(tooltip, harmonograph.getSheet()
				.isBlank() ? "needs_ink" : "done");
		else if (harmonograph.isDrawing())
			add(tooltip, 1, Component.translatable(KEY + "progress", percent(harmonograph.getProgress()))
				.withStyle(ChatFormatting.GRAY));
		if (arms.size() < 2)
			return true;

		MutableComponent ratio = ratio(harmonograph);
		MutableComponent pattern = pattern(harmonograph);
		if (ratio == null || pattern == null) {
			addNeed(tooltip, "needs_rotation");
			return true;
		}
		add(tooltip, 1, Component.translatable(KEY + "ratio", ratio.withStyle(ChatFormatting.AQUA))
			.withStyle(ChatFormatting.GRAY));
		add(tooltip, 1, Component.translatable(KEY + "pattern", pattern.withStyle(ChatFormatting.AQUA))
			.withStyle(ChatFormatting.GRAY));
		long weights = arms.stream()
			.filter(DrawingArmBlockEntity::isWeighted)
			.count();
		if (weights > 0)
			add(tooltip, 1, Component.translatable(KEY + "weights", Component.literal(weights + "")
				.withStyle(ChatFormatting.AQUA))
				.withStyle(ChatFormatting.GRAY));
		return true;
	}

	/** The ratio between the speeds of the arms, or null if they don't both turn. */
	@Nullable
	public static MutableComponent ratio(HarmonographBlockEntity harmonograph) {
		Ratio ratio = currentRatio(harmonograph.getArms());
		return ratio == null ? null : DrawingText.ratio(ratio);
	}

	/** What the arms draw at their speeds, or null if they don't both turn. */
	@Nullable
	public static MutableComponent pattern(HarmonographBlockEntity harmonograph) {
		List<DrawingArmBlockEntity> arms = harmonograph.getArms();
		Ratio ratio = currentRatio(arms);
		return ratio == null ? null : DrawingText.pattern(ratio, arms.get(0)
			.getReach(), arms.get(1)
				.getReach());
	}

	@Nullable
	private static Ratio currentRatio(List<DrawingArmBlockEntity> arms) {
		if (arms.size() < 2)
			return null;
		float speedA = arms.get(0)
			.getSpeed();
		float speedB = arms.get(1)
			.getSpeed();
		return speedA == 0 || speedB == 0 ? null : Ratio.of(speedA, speedB);
	}

	private static Component percent(float progress) {
		return Component.literal((int) (progress * 100) + "%")
			.withStyle(ChatFormatting.AQUA);
	}

	private static void addNeed(List<Component> tooltip, String what) {
		add(tooltip, 1, Component.translatable(KEY + what)
			.withStyle(ChatFormatting.GOLD));
	}

	private static void add(List<Component> tooltip, int indent, MutableComponent line) {
		tooltip.add(Component.literal(INDENT + " ".repeat(indent))
			.append(line));
	}
}
