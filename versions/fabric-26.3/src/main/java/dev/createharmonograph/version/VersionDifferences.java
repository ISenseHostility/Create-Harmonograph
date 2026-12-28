package dev.createharmonograph.version;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.PushReaction;

/** Small things that are written differently in other versions of Minecraft. */
public final class VersionDifferences {

	/** For blocks that break when a piston pushes them. */
	public static final PushReaction BREAKS = PushReaction.POPPED;

	private VersionDifferences() {}

	public static ItemStack dye(DyeColor color) {
		return new ItemStack(Items.DYE.pick(color));
	}

	/** Only on the server. */
	public static void giveBack(Player player, ItemStack stack) {
		player.getInventory()
			.placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
	}
}
