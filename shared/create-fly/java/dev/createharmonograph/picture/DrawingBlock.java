package dev.createharmonograph.picture;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.zurrtum.create.api.contraption.BlockMovementChecks;
import com.zurrtum.create.api.contraption.BlockMovementChecks.CheckResult;
import com.zurrtum.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.schematics.requirement.ItemRequirement;
import com.zurrtum.create.foundation.block.IBE;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.version.VersionDifferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A drawing that hangs on a wall, or lies on a floor. */
public class DrawingBlock extends Block implements IBE<DrawingBlockEntity>, IWrenchable,
	SpecialBlockItemRequirement {

	/** The side people look at. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	public DrawingBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	public static Properties drawingProperties() {
		return Properties.of()
			.mapColor(MapColor.NONE)
			.instabreak()
			.sound(SoundType.SCAFFOLDING)
			.noCollision()
			.noOcclusion()
			.ignitedByLava()
			.pushReaction(VersionDifferences.BREAKS);
	}

	/** Tells Create that contraptions take a drawing along with the block it hangs on, like they do with ladders and torches. */
	public static void registerMovement() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> state.is(ModContent.DRAWING.get())
			? CheckResult.of(direction == state.getValue(FACING)
				.getOpposite())
			: CheckResult.PASS);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	// Hanging it up and taking it down

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
		return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
		@Nullable ItemStack stack) {
		// A schematic that is placed in creative mode has no item. What it knows about the drawing is there already.
		if (stack == null)
			return;
		super.setPlacedBy(level, pos, state, placer, stack);
		withBlockEntityDo(level, pos, picture -> picture.setDrawing(DrawingItem.getDrawing(stack)));
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction facing = state.getValue(FACING);
		BlockPos behind = pos.relative(facing.getOpposite());
		return level.getBlockState(behind)
			.isFaceSturdy(level, behind, facing);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return direction == state.getValue(FACING)
			.getOpposite() && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	/** Schematics and contraptions can turn. */
	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	/** The item has to remember what is on the paper, which a loot table can't do in the same way in every version. */
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>();
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof DrawingBlockEntity picture) {
			drops.add(DrawingItem.withDrawing(picture.getDrawing()));
			if (picture.getFrame() != null)
				drops.add(new ItemStack(FrameItems.of(picture.getFrame())));
		}
		return drops;
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return getBlockEntityOptional(level, pos).map(picture -> DrawingItem.withDrawing(picture.getDrawing()))
			.orElse(ItemStack.EMPTY);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		InteractionResult result = onBlockEntityUse(level, pos, picture -> picture.use(player, hand));
		return result == InteractionResult.PASS ? InteractionResult.TRY_WITH_EMPTY_HAND : result;
	}

	/** The wrench is for the size of the picture. Turning it would make it fall off the wall. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	/** A Schematicannon needs this very drawing, and new glow ink and a new frame. Any other drawing would lose what is on it. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		DrawingBlockEntity picture = blockEntity instanceof DrawingBlockEntity entity ? entity : null;
		Drawing drawing = picture == null ? Drawing.BLANK : picture.getDrawing();
		ItemRequirement needed = new ItemRequirement(new ItemRequirement.StrictNbtStackRequirement(
			DrawingItem.withDrawing(drawing), ItemRequirement.ItemUseType.CONSUME));
		if (picture != null && picture.isGlowing())
			needed = needed.union(new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, Items.GLOW_INK_SAC));
		if (picture != null && picture.getFrame() != null)
			needed = needed.union(new ItemRequirement(ItemRequirement.ItemUseType.CONSUME,
				FrameItems.of(picture.getFrame())));
		return needed;
	}

	// Shape

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case DOWN -> Block.box(0, 15, 0, 16, 16, 16);
			case UP -> Block.box(0, 0, 0, 16, 1, 16);
			case NORTH -> Block.box(0, 0, 15, 16, 16, 16);
			case SOUTH -> Block.box(0, 0, 0, 16, 16, 1);
			case WEST -> Block.box(15, 0, 0, 16, 16, 16);
			case EAST -> Block.box(0, 0, 0, 1, 16, 16);
		};
	}

	@Override
	public Class<DrawingBlockEntity> getBlockEntityClass() {
		return DrawingBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DrawingBlockEntity> getBlockEntityType() {
		return ModContent.DRAWING_BE.get();
	}
}
