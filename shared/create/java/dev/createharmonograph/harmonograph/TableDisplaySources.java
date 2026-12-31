package dev.createharmonograph.harmonograph;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.PercentOrProgressBarDisplaySource;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import com.simibubi.create.foundation.utility.CreateLang;

import dev.createharmonograph.ModContent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** What a Display Link can show about the Harmonograph that it is on. */
public final class TableDisplaySources {

	/** Display Links look at the table this often. Create's own 5 seconds would be slow for a pen that is on its way. */
	private static final int REFRESH_TICKS = 20;

	private TableDisplaySources() {}

	/** Tells Create that Display Links can read all of this from a table. */
	public static void register() {
		BlockEntityType<?> table = ModContent.HARMONOGRAPH_BE.get();
		DisplaySource.BY_BLOCK_ENTITY.add(table, ModContent.PROGRESS_SOURCE.get());
		DisplaySource.BY_BLOCK_ENTITY.add(table, ModContent.RATIO_SOURCE.get());
		DisplaySource.BY_BLOCK_ENTITY.add(table, ModContent.PATTERN_SOURCE.get());
	}

	@Nullable
	private static HarmonographBlockEntity getTable(DisplayLinkContext context) {
		return context.getSourceBlockEntity() instanceof HarmonographBlockEntity table ? table : null;
	}

	/** How far the pen is. A finished drawing is at 100%. */
	public static class Progress extends PercentOrProgressBarDisplaySource {

		/** Where the link remembers what the player chose: 0 for a number, and 1 for a bar. */
		private static final String MODE = "Mode";
		private static final int PROGRESS_BAR = 1;

		@Override
		protected Float getProgress(DisplayLinkContext context) {
			HarmonographBlockEntity table = getTable(context);
			if (table == null)
				return null;
			return table.isDone() ? 1 : table.getProgress();
		}

		@Override
		protected boolean progressBarActive(DisplayLinkContext context) {
			return context.sourceConfig()
				.getInt(MODE) == PROGRESS_BAR;
		}

		@Override
		public boolean allowsLabeling(DisplayLinkContext context) {
			return true;
		}

		@Override
		public int getPassiveRefreshTicks() {
			return REFRESH_TICKS;
		}

		/** The player chooses between a number and a bar. */
		@Override
		public void initConfigurationWidgets(DisplayLinkContext context, ModularGuiLineBuilder builder,
			boolean isFirstLine) {
			super.initConfigurationWidgets(context, builder, isFirstLine);
			if (!isFirstLine)
				builder.addSelectionScrollInput(0, 120, (input, label) -> input
					.forOptions(CreateLang.translatedOptions("display_source.fill_level", "percent", "progress_bar"))
					.titled(CreateLang.translateDirect("display_source.fill_level.display")), MODE);
		}
	}

	/** Something that goggles can tell too. It leaves the line empty while the arms don't turn. */
	public static class Text extends SingleLineDisplaySource {

		private final Function<HarmonographBlockEntity, MutableComponent> text;

		public Text(Function<HarmonographBlockEntity, MutableComponent> text) {
			this.text = text;
		}

		@Override
		protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
			HarmonographBlockEntity table = getTable(context);
			MutableComponent line = table == null ? null : text.apply(table);
			return line == null ? EMPTY_LINE : line;
		}

		@Override
		public boolean allowsLabeling(DisplayLinkContext context) {
			return true;
		}

		@Override
		public int getPassiveRefreshTicks() {
			return REFRESH_TICKS;
		}
	}
}
