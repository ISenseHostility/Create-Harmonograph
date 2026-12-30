package dev.createharmonograph.gametest;

import java.util.Collection;

import com.simibubi.create.foundation.utility.BlockHelper;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hands the tests to the game, instead of the ones that come with Create. Fabric adds those while mods load, in a random
 * order. This runs after all of that. Also does what these versions do differently.
 */
public class RegisteredTests implements DedicatedServerModInitializer {

	@Override
	public void onInitializeServer() {
		Collection<TestFunction> tests = GameTestRegistry.getAllTestFunctions();
		tests.clear();
		tests.addAll(HarmonographTests.all());
	}

	static BlockEntity saveAndLoad(BlockEntity blockEntity) {
		BlockEntity loaded = BlockEntity.loadStatic(blockEntity.getBlockPos(), blockEntity.getBlockState(),
			blockEntity.saveWithFullMetadata());
		loaded.setLevel(blockEntity.getLevel());
		return loaded;
	}

	static CompoundTag copyForSchematic(BlockEntity blockEntity) {
		return BlockHelper.prepareBlockEntityData(blockEntity.getBlockState(), blockEntity);
	}

	static void useBlock(GameTestHelper helper, Player player, BlockPos pos, Direction side) {
		BlockPos absolute = helper.absolutePos(pos);
		helper.getLevel()
			.getBlockState(absolute)
			.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute)
					.relative(side, 0.5), side, absolute, false));
	}
}
