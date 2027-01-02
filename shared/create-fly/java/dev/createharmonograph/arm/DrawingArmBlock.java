package dev.createharmonograph.arm;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.zurrtum.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.zurrtum.create.content.kinetics.base.KineticBlock;
import com.zurrtum.create.content.schematics.requirement.ItemRequirement;
import com.zurrtum.create.foundation.block.IBE;

import dev.createharmonograph.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A disc with a rod on it, which moves the pen of the Harmonograph it points at. A shaft below it turns the disc. */
public class DrawingArmBlock extends KineticBlock implements IBE<DrawingArmBlockEntity>,
	SpecialBlockItemRequirement {

	/** Where the Harmonograph is. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Whether there is a weight on the pin. Blocks from before there were weights don't have one. */
	public static final BooleanProperty WEIGHTED = BooleanProperty.create("weighted");

	public static final Item WEIGHT = Items.IRON_INGOT;

	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

	public DrawingArmBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
			.setValue(WEIGHTED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, WEIGHTED));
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

	// The weight

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		InteractionResult result = onUse(level, pos, player, hand);
		return result == InteractionResult.PASS ? InteractionResult.TRY_WITH_EMPTY_HAND : result;
	}

	private InteractionResult onUse(Level level, BlockPos pos, Player player, InteractionHand hand) {
		BlockState state = level.getBlockState(pos);
		ItemStack held = player.getItemInHand(hand);
		boolean weighted = state.getValue(WEIGHTED);
		boolean add = !weighted && held.is(WEIGHT);
		boolean remove = weighted && held.isEmpty() && hand == InteractionHand.MAIN_HAND;
		if (!add && !remove || !player.mayBuild())
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		level.setBlockAndUpdate(pos, state.setValue(WEIGHTED, add));
		level.playSound(null, pos, add ? SoundEvents.METAL_PLACE : SoundEvents.METAL_HIT, SoundSource.BLOCKS, 1, 1);
		if (player.getAbilities().instabuild)
			return InteractionResult.SUCCESS;
		if (add)
			held.shrink(1);
		else
			player.setItemInHand(hand, new ItemStack(WEIGHT));
		return InteractionResult.SUCCESS;
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
		if (state.getValue(WEIGHTED))
			drops.add(new ItemStack(WEIGHT));
		return drops;
	}

	/** A Schematicannon needs the weight too. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		ItemRequirement needed = new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, asItem());
		return state.getValue(WEIGHTED)
			? needed.union(new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, WEIGHT)) : needed;
	}

	// Rotation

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
