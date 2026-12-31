package dev.createharmonograph;

import java.util.function.Supplier;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;

import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.harmonograph.HarmonographBlock;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographInfo;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything this mod adds to the game. */
public final class ModContent {

	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateHarmonograph.ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateHarmonograph.ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
		DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateHarmonograph.ID);
	private static final DeferredRegister.DataComponents DATA =
		DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateHarmonograph.ID);
	private static final DeferredRegister<DisplaySource> DISPLAY_SOURCES =
		DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, CreateHarmonograph.ID);

	/** The table with the paper and the pen. */
	public static final DeferredBlock<HarmonographBlock> HARMONOGRAPH =
		BLOCKS.register("harmonograph", () -> new HarmonographBlock(HarmonographBlock.machineProperties()));
	public static final DeferredItem<BlockItem> HARMONOGRAPH_ITEM = ITEMS.registerSimpleBlockItem(HARMONOGRAPH);
	public static final Supplier<BlockEntityType<HarmonographBlockEntity>> HARMONOGRAPH_BE =
		BLOCK_ENTITIES.register("harmonograph",
			() -> BlockEntityType.Builder.of(HarmonographBlockEntity::new, HARMONOGRAPH.get())
				.build(null));

	/** Goes next to the table, twice. */
	public static final DeferredBlock<DrawingArmBlock> DRAWING_ARM =
		BLOCKS.register("drawing_arm", () -> new DrawingArmBlock(HarmonographBlock.machineProperties()));
	public static final DeferredItem<BlockItem> DRAWING_ARM_ITEM = ITEMS.registerSimpleBlockItem(DRAWING_ARM);
	public static final Supplier<BlockEntityType<DrawingArmBlockEntity>> DRAWING_ARM_BE =
		BLOCK_ENTITIES.register("drawing_arm",
			() -> BlockEntityType.Builder.of(DrawingArmBlockEntity::new, DRAWING_ARM.get())
				.build(null));

	/** What comes off the table, also when it hangs on a wall. */
	public static final DeferredBlock<DrawingBlock> DRAWING =
		BLOCKS.register("drawing", () -> new DrawingBlock(DrawingBlock.drawingProperties()));
	public static final DeferredItem<DrawingItem> DRAWING_ITEM =
		ITEMS.register("drawing", () -> new DrawingItem(DRAWING.get(), new Item.Properties()));
	public static final Supplier<BlockEntityType<DrawingBlockEntity>> DRAWING_BE = BLOCK_ENTITIES.register("drawing",
		() -> BlockEntityType.Builder.of(DrawingBlockEntity::new, DRAWING.get())
			.build(null));

	/** What is on the paper, for the item. */
	public static final Supplier<DataComponentType<Drawing>> DRAWING_DATA =
		DATA.registerComponentType("drawing", builder -> builder.persistent(Drawing.CODEC)
			.networkSynchronized(ByteBufCodecs.fromCodec(Drawing.CODEC))
			.cacheEncoding());

	/** What Display Links can show about a table. */
	public static final Supplier<TableDisplaySources.Progress> PROGRESS_SOURCE =
		DISPLAY_SOURCES.register("progress", TableDisplaySources.Progress::new);
	public static final Supplier<TableDisplaySources.Text> RATIO_SOURCE =
		DISPLAY_SOURCES.register("speed_ratio", () -> new TableDisplaySources.Text(HarmonographInfo::ratio));
	public static final Supplier<TableDisplaySources.Text> PATTERN_SOURCE =
		DISPLAY_SOURCES.register("pattern", () -> new TableDisplaySources.Text(HarmonographInfo::pattern));

	private ModContent() {}

	static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		DATA.register(modBus);
		DISPLAY_SOURCES.register(modBus);
	}
}
