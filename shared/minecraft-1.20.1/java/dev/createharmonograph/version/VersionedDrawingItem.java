package dev.createharmonograph.version;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.picture.DrawingText;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** How an item remembers its drawing, which is written differently in other versions of Minecraft. */
public abstract class VersionedDrawingItem extends BlockItem {

	private static final String TAG = "Drawing";

	protected VersionedDrawingItem(Block block, Properties properties) {
		super(block, properties);
	}

	protected static Drawing readDrawing(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if (tag == null || !tag.contains(TAG))
			return Drawing.BLANK;
		return Drawing.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG))
			.result()
			.orElse(Drawing.BLANK);
	}

	protected static void writeDrawing(ItemStack stack, Drawing drawing) {
		Drawing.CODEC.encodeStart(NbtOps.INSTANCE, drawing)
			.result()
			.ifPresent(encoded -> stack.addTagElement(TAG, encoded));
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		tooltip.addAll(DrawingText.describe(readDrawing(stack)));
	}
}
