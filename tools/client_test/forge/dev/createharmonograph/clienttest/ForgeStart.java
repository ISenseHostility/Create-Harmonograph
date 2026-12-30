package dev.createharmonograph.clienttest;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

/** Loaded as a part of Create: Harmonograph itself. */
@Mod.EventBusSubscriber(modid = "create_harmonograph", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ForgeStart {

	@SubscribeEvent
	public static void start(FMLLoadCompleteEvent event) {
		ClientTest.start();
	}
}
