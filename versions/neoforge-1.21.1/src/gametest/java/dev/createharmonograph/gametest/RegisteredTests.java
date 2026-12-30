package dev.createharmonograph.gametest;

import java.util.Collection;

import com.simibubi.create.foundation.utility.BlockHelper;

import dev.createharmonograph.CreateHarmonograph;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** Hands the tests to the game, and does what these versions do differently. */
@GameTestHolder(CreateHarmonograph.ID)
public class RegisteredTests {

	@GameTestGenerator
	public static Collection<TestFunction> all() {
		return HarmonographTests.all();
	}

	static BlockEntity saveAndLoad(BlockEntity blockEntity) {
		RegistryAccess registries = blockEntity.getLevel()
			.registryAccess();
		BlockEntity loaded = BlockEntity.loadStatic(blockEntity.getBlockPos(), blockEntity.getBlockState(),
			blockEntity.saveWithFullMetadata(registries), registries);
		loaded.setLevel(blockEntity.getLevel());
		return loaded;
	}

	static CompoundTag copyForSchematic(BlockEntity blockEntity) {
		return BlockHelper.prepareBlockEntityData(blockEntity.getLevel(), blockEntity.getBlockState(), blockEntity);
	}

	static void useBlock(GameTestHelper helper, Player player, BlockPos pos, Direction side) {
		BlockPos absolute = helper.absolutePos(pos);
		helper.getLevel()
			.getBlockState(absolute)
			.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute)
					.relative(side, 0.5), side, absolute, false));
	}
}
