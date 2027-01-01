package dev.createharmonograph;

import com.zurrtum.create.AllCreativeModeTabs;
import com.zurrtum.create.api.stress.BlockStressValues;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.resources.Identifier;

public class CreateHarmonograph implements ModInitializer {

	public static final String ID = "create_harmonograph";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		ModContent.register();
		BlockStressValues.IMPACTS.register(ModContent.DRAWING_ARM.get(), () -> DrawingArmBlockEntity.STRESS_IMPACT);
		TableDisplaySources.register();
		DrawingBlock.registerMovement();
		CreativeModeTabEvents.modifyOutputEvent(AllCreativeModeTabs.BASE_GROUP)
			.register(tab -> {
				tab.accept(ModContent.HARMONOGRAPH_ITEM.get());
				tab.accept(ModContent.DRAWING_ARM_ITEM.get());
				tab.accept(DrawingItem.example());
			});
	}
}
