package dev.createharmonograph;

import java.util.function.Function;
import java.util.function.Supplier;

import com.zurrtum.create.api.registry.CreateRegistries;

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
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Everything this mod adds to the game. */
public final class ModContent {

	/** The table with the paper and the pen. */
	public static final Supplier<HarmonographBlock> HARMONOGRAPH =
		block("harmonograph", HarmonographBlock::new, HarmonographBlock.machineProperties());
	public static final Supplier<BlockItem> HARMONOGRAPH_ITEM =
		item("harmonograph", properties -> new BlockItem(HARMONOGRAPH.get(), properties));
	public static final Supplier<BlockEntityType<HarmonographBlockEntity>> HARMONOGRAPH_BE =
		blockEntity("harmonograph", HarmonographBlockEntity::new, HARMONOGRAPH.get());

	/** Goes next to the table, twice. */
	public static final Supplier<DrawingArmBlock> DRAWING_ARM =
		block("drawing_arm", DrawingArmBlock::new, HarmonographBlock.machineProperties());
	public static final Supplier<BlockItem> DRAWING_ARM_ITEM =
		item("drawing_arm", properties -> new BlockItem(DRAWING_ARM.get(), properties));
	public static final Supplier<BlockEntityType<DrawingArmBlockEntity>> DRAWING_ARM_BE =
		blockEntity("drawing_arm", DrawingArmBlockEntity::new, DRAWING_ARM.get());

	/** What comes off the table, also when it hangs on a wall. */
	public static final Supplier<DrawingBlock> DRAWING =
		block("drawing", DrawingBlock::new, DrawingBlock.drawingProperties());
	public static final Supplier<DrawingItem> DRAWING_ITEM =
		item("drawing", properties -> new DrawingItem(DRAWING.get(), properties));
	public static final Supplier<BlockEntityType<DrawingBlockEntity>> DRAWING_BE =
		blockEntity("drawing", DrawingBlockEntity::new, DRAWING.get());

	/** What is on the paper, for the item. */
	public static final Supplier<DataComponentType<Drawing>> DRAWING_DATA =
		register(BuiltInRegistries.DATA_COMPONENT_TYPE, "drawing", DataComponentType.<Drawing>builder()
			.persistent(Drawing.CODEC)
			.networkSynchronized(ByteBufCodecs.fromCodec(Drawing.CODEC))
			.cacheEncoding()
			.build());

	/** What Display Links can show about a table. */
	public static final Supplier<TableDisplaySources.Progress> PROGRESS_SOURCE =
		register(CreateRegistries.DISPLAY_SOURCE, "progress", new TableDisplaySources.Progress());
	public static final Supplier<TableDisplaySources.Text> RATIO_SOURCE =
		register(CreateRegistries.DISPLAY_SOURCE, "speed_ratio", new TableDisplaySources.Text(HarmonographInfo::ratio));
	public static final Supplier<TableDisplaySources.Text> PATTERN_SOURCE =
		register(CreateRegistries.DISPLAY_SOURCE, "pattern", new TableDisplaySources.Text(HarmonographInfo::pattern));

	private ModContent() {}

	/** Calling this is enough: it makes the game run everything above. */
	static void register() {}

	private static <T extends Block> Supplier<T> block(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties) {
		return register(BuiltInRegistries.BLOCK, name,
			factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, CreateHarmonograph.id(name)))));
	}

	private static <T extends Item> Supplier<T> item(String name, Function<Item.Properties, T> factory) {
		return register(BuiltInRegistries.ITEM, name,
			factory.apply(new Item.Properties().useBlockDescriptionPrefix()
				.setId(ResourceKey.create(Registries.ITEM, CreateHarmonograph.id(name)))));
	}

	private static <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(String name,
		FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
		return register(BuiltInRegistries.BLOCK_ENTITY_TYPE, name, FabricBlockEntityTypeBuilder.<T>create(factory, block)
			.build());
	}

	private static <V, T extends V> Supplier<T> register(Registry<V> registry, String name, T thing) {
		Registry.register(registry, CreateHarmonograph.id(name), thing);
		return () -> thing;
	}
}
