package dev.createharmonograph.client;

import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.client.content.redstone.displayLink.source.SingleLineDisplaySourceRender;
import com.zurrtum.create.client.foundation.gui.ModularGuiLineBuilder;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkContext;

import dev.createharmonograph.harmonograph.TableDisplaySources;

/** On the screen of a Display Link that shows the progress, the player chooses between a number and a bar. */
class ProgressWidgets extends SingleLineDisplaySourceRender {

	@Override
	public void initConfigurationWidgets(DisplaySource source, DisplayLinkContext context, ModularGuiLineBuilder builder,
		boolean isFirstLine) {
		super.initConfigurationWidgets(source, context, builder, isFirstLine);
		if (!isFirstLine)
			builder.addSelectionScrollInput(0, 120, (input, label) -> input
				.forOptions(CreateLang.translatedOptions("display_source.fill_level", "percent", "progress_bar"))
				.titled(CreateLang.translateDirect("display_source.fill_level.display")),
				TableDisplaySources.Progress.MODE);
	}
}
