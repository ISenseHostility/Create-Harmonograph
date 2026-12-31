package dev.createharmonograph;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;

import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographBlock;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographInfo;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import dev.createharmonograph.picture.ForgeDrawingItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Everything this mod adds to the game. */
public final class ModContent {

	private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, CreateHarmonograph.ID);
	private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, CreateHarmonograph.ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
		DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateHarmonograph.ID);
	private static final DeferredRegister<DisplaySource> DISPLAY_SOURCES =
		DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, CreateHarmonograph.ID);

	/** The table with the paper and the pen. */
	public static final RegistryObject<HarmonographBlock> HARMONOGRAPH =
		BLOCKS.register("harmonograph", () -> new HarmonographBlock(HarmonographBlock.machineProperties()));
	public static final RegistryObject<BlockItem> HARMONOGRAPH_ITEM =
		ITEMS.register("harmonograph", () -> new BlockItem(HARMONOGRAPH.get(), new Item.Properties()));
	public static final RegistryObject<BlockEntityType<HarmonographBlockEntity>> HARMONOGRAPH_BE =
		BLOCK_ENTITIES.register("harmonograph",
			() -> BlockEntityType.Builder.of(HarmonographBlockEntity::new, HARMONOGRAPH.get())
				.build(null));

	/** Goes next to the table, twice. */
	public static final RegistryObject<DrawingArmBlock> DRAWING_ARM =
		BLOCKS.register("drawing_arm", () -> new DrawingArmBlock(HarmonographBlock.machineProperties()));
	public static final RegistryObject<BlockItem> DRAWING_ARM_ITEM =
		ITEMS.register("drawing_arm", () -> new BlockItem(DRAWING_ARM.get(), new Item.Properties()));
	public static final RegistryObject<BlockEntityType<DrawingArmBlockEntity>> DRAWING_ARM_BE =
		BLOCK_ENTITIES.register("drawing_arm",
			() -> BlockEntityType.Builder.of(DrawingArmBlockEntity::new, DRAWING_ARM.get())
				.build(null));

	/** What comes off the table, also when it hangs on a wall. */
	public static final RegistryObject<DrawingBlock> DRAWING =
		BLOCKS.register("drawing", () -> new DrawingBlock(DrawingBlock.drawingProperties()));
	public static final RegistryObject<DrawingItem> DRAWING_ITEM =
		ITEMS.register("drawing", () -> new ForgeDrawingItem(DRAWING.get(), new Item.Properties()));
	public static final RegistryObject<BlockEntityType<DrawingBlockEntity>> DRAWING_BE =
		BLOCK_ENTITIES.register("drawing", () -> BlockEntityType.Builder.of(DrawingBlockEntity::new, DRAWING.get())
			.build(null));

	/** What Display Links can show about a table. */
	public static final RegistryObject<TableDisplaySources.Progress> PROGRESS_SOURCE =
		DISPLAY_SOURCES.register("progress", TableDisplaySources.Progress::new);
	public static final RegistryObject<TableDisplaySources.Text> RATIO_SOURCE =
		DISPLAY_SOURCES.register("speed_ratio", () -> new TableDisplaySources.Text(HarmonographInfo::ratio));
	public static final RegistryObject<TableDisplaySources.Text> PATTERN_SOURCE =
		DISPLAY_SOURCES.register("pattern", () -> new TableDisplaySources.Text(HarmonographInfo::pattern));

	private ModContent() {}

	static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		DISPLAY_SOURCES.register(modBus);
	}
}
