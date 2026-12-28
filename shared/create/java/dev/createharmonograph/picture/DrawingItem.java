package dev.createharmonograph.picture;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.version.VersionedDrawingItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A finished drawing. You can hang it up, or put it back on a Harmonograph to add more to it. */
public class DrawingItem extends VersionedDrawingItem {

	public DrawingItem(Block block, Properties properties) {
		super(block, properties);
	}

	public static Drawing getDrawing(ItemStack stack) {
		return readDrawing(stack);
	}

	public static ItemStack withDrawing(Drawing drawing) {
		ItemStack stack = new ItemStack(ModContent.DRAWING_ITEM.get());
		if (!drawing.isBlank())
			writeDrawing(stack, drawing);
		return stack;
	}

	/** The one in the creative inventory. */
	public static ItemStack example() {
		return withDrawing(Drawing.of(Stroke.complete(5, -7, 16, 16, DyeColor.BLUE),
			Stroke.complete(1, -11, 9, 5, DyeColor.ORANGE)));
	}
}
