package dev.createharmonograph.picture;

import java.util.function.Consumer;

import dev.createharmonograph.client.DrawingItemRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Forge wants items to say by themselves how they are rendered. */
public class ForgeDrawingItem extends DrawingItem {

	public ForgeDrawingItem(Block block, Properties properties) {
		super(block, properties);
	}

	/** Forge doesn't call this on a server. */
	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(new DrawingItemRenderer.Extensions());
	}
}
