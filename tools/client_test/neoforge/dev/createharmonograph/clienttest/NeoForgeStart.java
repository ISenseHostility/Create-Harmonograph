package dev.createharmonograph.clienttest;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;

/** Loaded as a part of Create: Harmonograph itself. */
@EventBusSubscriber(modid = "create_harmonograph", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class NeoForgeStart {

	@SubscribeEvent
	public static void start(FMLLoadCompleteEvent event) {
		ClientTest.start();
	}
}
