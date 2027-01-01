package dev.createharmonograph;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.stress.BlockStressValues;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingItem;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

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
		MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, this::addInventory);
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(ID, path);
	}

	private void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			BlockStressValues.IMPACTS.register(ModContent.DRAWING_ARM.get(), () -> DrawingArmBlockEntity.STRESS_IMPACT);
			TableDisplaySources.register();
			DrawingBlock.registerMovement();
		});
	}

	/** Machines only find the table's inventory if it is one of these. */
	private void addInventory(AttachCapabilitiesEvent<BlockEntity> event) {
		if (!(event.getObject() instanceof HarmonographBlockEntity table))
			return;
		LazyOptional<IItemHandler> inventory =
			LazyOptional.of(() -> new SidedInvWrapper(table.getInventory(), Direction.UP));
		event.addCapability(id("inventory"), new ICapabilityProvider() {
			@Override
			public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
				return ForgeCapabilities.ITEM_HANDLER.orEmpty(capability, inventory);
			}
		});
		event.addListener(inventory::invalidate);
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
