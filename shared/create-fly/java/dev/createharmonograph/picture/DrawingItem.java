package dev.createharmonograph.picture;

import java.util.function.Consumer;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Stroke;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A finished drawing. You can hang it up, or put it back on a Harmonograph to add more to it. */
public class DrawingItem extends BlockItem {

	public DrawingItem(Block block, Properties properties) {
		super(block, properties);
	}

	public static Drawing getDrawing(ItemStack stack) {
		return stack.getOrDefault(ModContent.DRAWING_DATA.get(), Drawing.BLANK);
	}

	public static ItemStack withDrawing(Drawing drawing) {
		ItemStack stack = new ItemStack(ModContent.DRAWING_ITEM.get());
		if (!drawing.isBlank())
			stack.set(ModContent.DRAWING_DATA.get(), drawing);
		return stack;
	}

	/** The one in the creative inventory. */
	public static ItemStack example() {
		return withDrawing(Drawing.of(Stroke.complete(5, -7, 16, 16, DyeColor.BLUE),
			Stroke.complete(1, -11, 9, 5, DyeColor.ORANGE)));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
		Consumer<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, tooltip, flag);
		DrawingText.describe(getDrawing(stack))
			.forEach(tooltip);
	}
}
