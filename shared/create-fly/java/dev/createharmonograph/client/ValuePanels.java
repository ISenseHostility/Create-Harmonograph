package dev.createharmonograph.client;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;

import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The places on blocks where you can change a number. */
final class ValuePanels {

	private ValuePanels() {}

	static BlockEntityBehaviour<?> reach(DrawingArmBlockEntity arm) {
		return new ScrollValueBehaviour<>(Component.translatable("create_harmonograph.reach"), arm,
			new CenteredSideValueBoxTransform(DrawingArmBlockEntity::hasReachPanel)) {
			@Override
			public boolean bypassesInput(ItemStack held) {
				return held.is(DrawingArmBlock.WEIGHT);
			}
		};
	}

	static BlockEntityBehaviour<?> size(DrawingBlockEntity picture) {
		return new SizePanel(picture).withFormatter(blocks -> blocks + "x" + blocks);
	}

	private static class SizePanel extends ScrollValueBehaviour<DrawingBlockEntity, ServerScrollValueBehaviour> {

		SizePanel(DrawingBlockEntity picture) {
			super(Component.translatable("create_harmonograph.size"), picture, new OnThePaper());
			// Otherwise there would always be a box in front of the picture.
			needsWrench = true;
		}
	}

	/** Lies on the paper instead of on the outside of the block. */
	private static class OnThePaper extends CenteredSideValueBoxTransform {

		OnThePaper() {
			super((state, side) -> side == state.getValue(DrawingBlock.FACING));
		}

		@Override
		protected Vec3 getSouthLocation() {
			return new Vec3(0.5, 0.5, 1.5 / 16);
		}
	}
}
