package dev.createharmonograph.client;

import java.util.List;

import com.zurrtum.create.client.foundation.item.ItemDescription;
import com.zurrtum.create.client.foundation.item.KineticStats;
import com.zurrtum.create.client.foundation.item.TooltipModifier;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.client.ponder.HarmonographPonderPlugin;
import com.zurrtum.create.client.catnip.lang.FontHelper.Palette;
import com.zurrtum.create.client.ponder.foundation.PonderIndex;
import net.minecraft.world.item.Item;

/** What you see when you hold a key while pointing at an item. */
public final class MachineTooltips {

	private MachineTooltips() {}

	public static void register() {
		// "Hold Shift for Summary". The texts are in the language file, next to the items' names.
		for (Item item : List.of(ModContent.HARMONOGRAPH_ITEM.get(), ModContent.DRAWING_ARM_ITEM.get(),
			ModContent.DRAWING_ITEM.get()))
			TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, Palette.STANDARD_CREATE)
				.andThen(TooltipModifier.mapNull(KineticStats.create(item))));

		// "Hold W to Ponder"
		PonderIndex.addPlugin(new HarmonographPonderPlugin());
	}
}
