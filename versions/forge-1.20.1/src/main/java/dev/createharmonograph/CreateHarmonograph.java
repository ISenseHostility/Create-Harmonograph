package dev.createharmonograph;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.stress.BlockStressValues;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CreateHarmonograph.ID)
public class CreateHarmonograph {

	public static final String ID = "create_harmonograph";

	/** Newer versions of Forge prefer to get the context as a parameter, but NeoForge and older versions can't do that. */
	@SuppressWarnings("removal")
	public CreateHarmonograph() {
		IEventBus modBus = FMLJavaModLoadingContext.get()
			.getModEventBus();
		ModContent.register(modBus);
		modBus.addListener(this::commonSetup);
		modBus.addListener(this::addToCreativeTab);
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(ID, path);
	}

	private void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> BlockStressValues.IMPACTS.register(ModContent.DRAWING_ARM.get(),
			() -> DrawingArmBlockEntity.STRESS_IMPACT));
	}

	private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (!event.getTabKey()
			.equals(AllCreativeModeTabs.BASE_CREATIVE_TAB.getKey()))
			return;
		event.accept(ModContent.HARMONOGRAPH_ITEM.get());
		event.accept(ModContent.DRAWING_ARM_ITEM.get());
		event.accept(DrawingItem.example());
	}
}
