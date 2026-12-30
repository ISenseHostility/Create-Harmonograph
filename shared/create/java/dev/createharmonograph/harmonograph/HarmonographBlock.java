package dev.createharmonograph.harmonograph;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.version.VersionedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The table that holds the paper and the pen. It has no shaft of its own: the arms next to it move the pen. */
public class HarmonographBlock extends VersionedBlock implements IBE<HarmonographBlockEntity>, IWrenchable,
	WorldlyContainerHolder {

	private static final VoxelShape SHAPE =
		Shapes.or(Block.box(1, 0, 1, 15, 10, 15), Block.box(0, 10, 0, 16, 13, 16));

	public HarmonographBlock(Properties properties) {
		super(properties);
	}

	/** For the table and the arms. */
	public static Properties machineProperties() {
		return Properties.of()
			.mapColor(MapColor.PODZOL)
			.strength(2f)
			.sound(SoundType.WOOD)
			.noOcclusion();
	}

	@Override
	protected InteractionResult onUse(Level level, BlockPos pos, Player player, InteractionHand hand) {
		return onBlockEntityUse(level, pos, harmonograph -> harmonograph.use(player, hand));
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

	/** The game and Create ask this when a machine is next to the table. */
	@Override
	public WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(HarmonographBlockEntity::getInventory)
			.orElse(null);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(HarmonographBlockEntity::getComparatorOutput)
			.orElse(0);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public Class<HarmonographBlockEntity> getBlockEntityClass() {
		return HarmonographBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends HarmonographBlockEntity> getBlockEntityType() {
		return ModContent.HARMONOGRAPH_BE.get();
	}
}
