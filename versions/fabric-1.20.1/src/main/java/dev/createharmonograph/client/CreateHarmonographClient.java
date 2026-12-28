package dev.createharmonograph.client;

import dev.createharmonograph.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Only loaded in the game itself, never on a dedicated server. */
public class CreateHarmonographClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		MachineParts.init();
		BlockEntityRenderers.register(ModContent.HARMONOGRAPH_BE.get(), HarmonographRenderer::new);
		BlockEntityRenderers.register(ModContent.DRAWING_ARM_BE.get(), DrawingArmRenderer::new);
		BlockEntityRenderers.register(ModContent.DRAWING_BE.get(), PictureRenderer::new);
		BuiltinItemRendererRegistry.INSTANCE.register(ModContent.DRAWING_ITEM.get(),
			(stack, context, ms, buffer, light, overlay) -> SheetRenderer.renderItem(stack, ms, buffer, light, overlay));
		MachineTooltips.register();
	}
}
