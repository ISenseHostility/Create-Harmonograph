package dev.createharmonograph;

import java.util.function.Supplier;

import com.simibubi.create.api.registry.CreateBuiltInRegistries;

import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographBlock;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographInfo;
import dev.createharmonograph.harmonograph.TableDisplaySources;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Everything this mod adds to the game. */
public final class ModContent {

	/** The table with the paper and the pen. */
	public static final Supplier<HarmonographBlock> HARMONOGRAPH = register(BuiltInRegistries.BLOCK, "harmonograph",
		new HarmonographBlock(HarmonographBlock.machineProperties()));
	public static final Supplier<BlockItem> HARMONOGRAPH_ITEM = register(BuiltInRegistries.ITEM, "harmonograph",
		new BlockItem(HARMONOGRAPH.get(), new Item.Properties()));
	public static final Supplier<BlockEntityType<HarmonographBlockEntity>> HARMONOGRAPH_BE =
		registerBlockEntity("harmonograph", HarmonographBlockEntity::new, HARMONOGRAPH.get());

	/** Goes next to the table, twice. */
	public static final Supplier<DrawingArmBlock> DRAWING_ARM = register(BuiltInRegistries.BLOCK, "drawing_arm",
		new DrawingArmBlock(HarmonographBlock.machineProperties()));
	public static final Supplier<BlockItem> DRAWING_ARM_ITEM = register(BuiltInRegistries.ITEM, "drawing_arm",
		new BlockItem(DRAWING_ARM.get(), new Item.Properties()));
	public static final Supplier<BlockEntityType<DrawingArmBlockEntity>> DRAWING_ARM_BE =
		registerBlockEntity("drawing_arm", DrawingArmBlockEntity::new, DRAWING_ARM.get());

	/** What comes off the table, also when it hangs on a wall. */
	public static final Supplier<DrawingBlock> DRAWING =
		register(BuiltInRegistries.BLOCK, "drawing", new DrawingBlock(DrawingBlock.drawingProperties()));
	public static final Supplier<DrawingItem> DRAWING_ITEM =
		register(BuiltInRegistries.ITEM, "drawing", new DrawingItem(DRAWING.get(), new Item.Properties()));
	public static final Supplier<BlockEntityType<DrawingBlockEntity>> DRAWING_BE =
		registerBlockEntity("drawing", DrawingBlockEntity::new, DRAWING.get());

	/** What Display Links can show about a table. */
	public static final Supplier<TableDisplaySources.Progress> PROGRESS_SOURCE =
		register(CreateBuiltInRegistries.DISPLAY_SOURCE, "progress", new TableDisplaySources.Progress());
	public static final Supplier<TableDisplaySources.Text> RATIO_SOURCE =
		register(CreateBuiltInRegistries.DISPLAY_SOURCE, "speed_ratio", new TableDisplaySources.Text(HarmonographInfo::ratio));
	public static final Supplier<TableDisplaySources.Text> PATTERN_SOURCE =
		register(CreateBuiltInRegistries.DISPLAY_SOURCE, "pattern", new TableDisplaySources.Text(HarmonographInfo::pattern));

	private ModContent() {}

	/** Calling this is enough: it makes the game run everything above. */
	static void register() {}

	private static <V, T extends V> Supplier<T> register(Registry<V> registry, String name, T thing) {
		Registry.register(registry, CreateHarmonograph.id(name), thing);
		return () -> thing;
	}

	private static <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name,
		FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
		return register(BuiltInRegistries.BLOCK_ENTITY_TYPE, name, FabricBlockEntityTypeBuilder.create(factory, block)
			.build());
	}
}
