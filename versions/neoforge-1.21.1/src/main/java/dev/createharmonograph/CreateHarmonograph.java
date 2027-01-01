package dev.createharmonograph;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.stress.BlockStressValues;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingItem;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

@Mod(CreateHarmonograph.ID)
public class CreateHarmonograph {

	public static final String ID = "create_harmonograph";

	public CreateHarmonograph(IEventBus modBus) {
		ModContent.register(modBus);
		modBus.addListener(this::commonSetup);
		modBus.addListener(this::addToCreativeTab);
		modBus.addListener(this::addInventory);
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	private void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			BlockStressValues.IMPACTS.register(ModContent.DRAWING_ARM.get(), () -> DrawingArmBlockEntity.STRESS_IMPACT);
			TableDisplaySources.register();
			DrawingBlock.registerMovement();
		});
	}

	/** Machines only find the table's inventory if it is one of these. */
	private void addInventory(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.HARMONOGRAPH_BE.get(),
			(table, side) -> new SidedInvWrapper(table.getInventory(), side));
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
