package dev.createharmonograph.picture;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllItems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What you need for the frames around drawings. */
public final class FrameItems {

	private FrameItems() {}

	public static Item of(Frame frame) {
		return switch (frame) {
			case WOOD -> Items.STICK;
			case BRASS -> AllItems.BRASS_SHEET.get();
		};
	}

	/** The frame that this makes, or null if it is something else. */
	@Nullable
	public static Frame from(ItemStack stack) {
		for (Frame frame : Frame.values())
			if (stack.is(of(frame)))
				return frame;
		return null;
	}
}
