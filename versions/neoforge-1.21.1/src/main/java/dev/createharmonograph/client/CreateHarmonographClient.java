package dev.createharmonograph.client;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.ModContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Only loaded in the game itself, never on a dedicated server. */
@Mod(value = CreateHarmonograph.ID, dist = Dist.CLIENT)
public class CreateHarmonographClient {

	public CreateHarmonographClient(IEventBus modBus) {
		// The moving parts' models have to be known before the game loads its models.
		MachineParts.init();
		modBus.addListener(this::registerRenderers);
		modBus.addListener(this::registerItemRenderer);
		modBus.addListener(this::setup);
	}

	private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(ModContent.HARMONOGRAPH_BE.get(), HarmonographRenderer::new);
		event.registerBlockEntityRenderer(ModContent.DRAWING_ARM_BE.get(), DrawingArmRenderer::new);
		event.registerBlockEntityRenderer(ModContent.DRAWING_BE.get(), PictureRenderer::new);
	}

	private void registerItemRenderer(RegisterClientExtensionsEvent event) {
		event.registerItem(new DrawingItemRenderer.Extensions(), ModContent.DRAWING_ITEM.get());
	}

	private void setup(FMLClientSetupEvent event) {
		event.enqueueWork(MachineTooltips::register);
	}
}
