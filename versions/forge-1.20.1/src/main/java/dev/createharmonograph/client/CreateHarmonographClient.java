package dev.createharmonograph.client;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.ModContent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;

/** Only loaded in the game itself, never on a dedicated server. */
@Mod.EventBusSubscriber(modid = CreateHarmonograph.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CreateHarmonographClient {

	/** The moving parts' models have to be known before the game loads its models. */
	@SubscribeEvent
	public static void construct(FMLConstructModEvent event) {
		event.enqueueWork(MachineParts::init);
	}

	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(ModContent.HARMONOGRAPH_BE.get(), HarmonographRenderer::new);
		event.registerBlockEntityRenderer(ModContent.DRAWING_ARM_BE.get(), DrawingArmRenderer::new);
		event.registerBlockEntityRenderer(ModContent.DRAWING_BE.get(), PictureRenderer::new);
	}

	@SubscribeEvent
	public static void setup(FMLClientSetupEvent event) {
		event.enqueueWork(MachineTooltips::register);
	}
}
