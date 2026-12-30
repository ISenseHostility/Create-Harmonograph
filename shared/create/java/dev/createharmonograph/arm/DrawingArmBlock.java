package dev.createharmonograph.arm;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import dev.createharmonograph.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A disc with a rod on it, which moves the pen of the Harmonograph it points at. A shaft below it turns the disc. */
public class DrawingArmBlock extends KineticBlock implements IBE<DrawingArmBlockEntity> {

	/** Where the Harmonograph is. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

	public DrawingArmBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	/** Points at a Harmonograph next to it, if there is one. If there are more, it takes the one that was clicked. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction ahead = context.getHorizontalDirection();
		Direction clicked = context.getClickedFace()
			.getOpposite();
		Direction[] preferred = { clicked, ahead, ahead.getClockWise(), ahead.getCounterClockWise(), ahead.getOpposite() };
		for (Direction direction : preferred)
			if (direction.getAxis() != Axis.Y && context.getLevel()
				.getBlockState(context.getClickedPos()
					.relative(direction))
				.is(ModContent.HARMONOGRAPH.get()))
				return defaultBlockState().setValue(FACING, direction);
		return defaultBlockState().setValue(FACING, ahead);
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

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.DOWN;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public Class<DrawingArmBlockEntity> getBlockEntityClass() {
		return DrawingArmBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DrawingArmBlockEntity> getBlockEntityType() {
		return ModContent.DRAWING_ARM_BE.get();
	}
}
