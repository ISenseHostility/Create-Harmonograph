package dev.createharmonograph.version;

import com.simibubi.create.content.kinetics.base.KineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The same as {@link VersionedBlock}, for blocks with a shaft. */
public abstract class VersionedKineticBlock extends KineticBlock {

	protected VersionedKineticBlock(Properties properties) {
		super(properties);
	}

	/** Someone right-clicked the block, with or without something in their hand. */
	protected abstract InteractionResult onUse(Level level, BlockPos pos, Player player, InteractionHand hand);

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		return onUse(level, pos, player, hand) == InteractionResult.PASS
			? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
			: ItemInteractionResult.sidedSuccess(level.isClientSide);
	}
}
