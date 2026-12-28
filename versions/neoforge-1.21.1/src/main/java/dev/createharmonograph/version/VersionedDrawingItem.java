package dev.createharmonograph.version;

import java.util.List;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.picture.DrawingText;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** How an item remembers its drawing, which is written differently in other versions of Minecraft. */
public abstract class VersionedDrawingItem extends BlockItem {

	protected VersionedDrawingItem(Block block, Properties properties) {
		super(block, properties);
	}

	protected static Drawing readDrawing(ItemStack stack) {
		return stack.getOrDefault(ModContent.DRAWING_DATA.get(), Drawing.BLANK);
	}

	protected static void writeDrawing(ItemStack stack, Drawing drawing) {
		stack.set(ModContent.DRAWING_DATA.get(), drawing);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.addAll(DrawingText.describe(readDrawing(stack)));
	}
}
