package dev.createharmonograph.picture;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.version.VersionDifferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A drawing that hangs on a wall, or lies on a floor. */
public class DrawingBlock extends Block implements IBE<DrawingBlockEntity>, IWrenchable {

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
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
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

	/** The item has to remember what is on the paper, which a loot table can't do in the same way in every version. */
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof DrawingBlockEntity picture
			? List.of(DrawingItem.withDrawing(picture.getDrawing()))
			: List.of();
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return getBlockEntityOptional(level, pos).map(picture -> DrawingItem.withDrawing(picture.getDrawing()))
			.orElse(ItemStack.EMPTY);
	}

	/** The wrench is for the size of the picture. Turning it would make it fall off the wall. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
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
