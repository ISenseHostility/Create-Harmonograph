package dev.createharmonograph.harmonograph;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.picture.DrawingItem;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The table as hoppers, funnels and belts see it: one place for paper and one for dye, which are the same on every side.
 * <p>
 * They bring dye and paper for one line, and can only take a finished drawing. Dye for another line never goes on top of a
 * finished drawing by itself, or it would depend on luck whether that comes before someone takes it. To add a line, dye goes in
 * first, and the drawing after that.
 */
public class TableInventory implements WorldlyContainer {

	private static final int PAPER = 0;
	private static final int DYE = 1;
	private static final int[] SLOTS = { PAPER, DYE };

	private final HarmonographBlockEntity table;

	TableInventory(HarmonographBlockEntity table) {
		this.table = table;
	}

	// The rules

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		Drawing sheet = table.getSheet();
		if (slot == DYE)
			return HarmonographBlockEntity.getColor(stack) != null && table.getInk() == null
				&& (sheet == null || sheet.isBlank());
		if (sheet != null || !isPaper(stack))
			return false;
		Drawing drawing = DrawingItem.getDrawing(stack);
		return drawing.isBlank() || table.getInk() != null && !drawing.isFull();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == PAPER && table.isDone();
	}

	private static boolean isPaper(ItemStack stack) {
		return stack.is(Items.PAPER) || stack.is(ModContent.DRAWING_ITEM.get());
	}

	// What is on the table

	@Override
	public int[] getSlotsForFace(Direction side) {
		return SLOTS;
	}

	@Override
	public int getContainerSize() {
		return SLOTS.length;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public ItemStack getItem(int slot) {
		if (slot == PAPER)
			return table.getSheet() == null ? ItemStack.EMPTY : HarmonographBlockEntity.toItem(table.getSheet());
		// The dye is used up as soon as the pen starts.
		return table.getInk() == null || table.isDrawing() ? ItemStack.EMPTY : HarmonographBlockEntity.toItem(table.getInk());
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot == PAPER)
			table.replaceSheet(isPaper(stack) ? DrawingItem.getDrawing(stack) : null);
		else if (!table.isDrawing())
			table.replaceInk(HarmonographBlockEntity.getColor(stack));
	}

	@Override
	public boolean isEmpty() {
		return getItem(PAPER).isEmpty() && getItem(DYE).isEmpty();
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		return amount <= 0 ? ItemStack.EMPTY : removeItemNoUpdate(slot);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack stack = getItem(slot);
		if (!stack.isEmpty())
			setItem(slot, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public void clearContent() {
		for (int slot : SLOTS)
			setItem(slot, ItemStack.EMPTY);
	}

	@Override
	public void setChanged() {
		table.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return !table.isRemoved();
	}
}
