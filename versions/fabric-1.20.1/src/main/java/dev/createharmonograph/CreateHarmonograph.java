package dev.createharmonograph;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.stress.BlockStressValues;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.resources.ResourceLocation;

public class CreateHarmonograph implements ModInitializer {

	public static final String ID = "create_harmonograph";

	public static ResourceLocation id(String path) {
		return new ResourceLocation(ID, path);
	}

	@Override
	public void onInitialize() {
		ModContent.register();
		BlockStressValues.IMPACTS.register(ModContent.DRAWING_ARM.get(), () -> DrawingArmBlockEntity.STRESS_IMPACT);
		TableDisplaySources.register();
		DrawingBlock.registerMovement();
		ItemGroupEvents.modifyEntriesEvent(AllCreativeModeTabs.BASE_CREATIVE_TAB.key())
			.register(tab -> {
				tab.accept(ModContent.HARMONOGRAPH_ITEM.get());
				tab.accept(ModContent.DRAWING_ARM_ITEM.get());
				tab.accept(DrawingItem.example());
			});
	}
}
