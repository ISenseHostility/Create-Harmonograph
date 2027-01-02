package dev.createharmonograph.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the disc, and the rod from there to the pen. */
public class DrawingArmRenderer extends SafeBlockEntityRenderer<DrawingArmBlockEntity> {

	public DrawingArmRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(DrawingArmBlockEntity arm, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		BlockState state = arm.getBlockState();
		VertexConsumer solid = buffer.getBuffer(RenderType.solid());
		KineticBlockEntityRenderer
			.standardKineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN),
				arm, light)
			.renderInto(ms, solid);

		ArmPosition position = ArmPosition.of(arm, partialTicks);
		CachedBuffers.partial(MachineParts.DISC, state)
			.rotateCentered(position.discAngle(), Direction.UP)
			.light(light)
			.renderInto(ms, solid);
		CachedBuffers.partial(MachineParts.PIN, state)
			.translate(position.pinX(), 0, position.pinZ())
			.light(light)
			.renderInto(ms, solid);
		if (arm.isWeighted())
			CachedBuffers.partial(MachineParts.WEIGHT, state)
				.translate(position.pinX(), 0, position.pinZ())
				.light(light)
				.renderInto(ms, solid);
		CachedBuffers.partial(MachineParts.ROD, state)
			.translate(position.pinX(), position.rodY(), position.pinZ())
			.rotateY(position.rodAngle())
			.scale(1, 1, position.rodLength())
			.light(light)
			.renderInto(ms, solid);
	}
}
