package dev.createharmonograph.client;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the disc, and the rod from there to the pen. */
public class DrawingArmRenderer implements BlockEntityRenderer<DrawingArmBlockEntity, DrawingArmRenderer.RenderState> {

	/** Everything that is needed to draw the arm. The game does that later. */
	public static class RenderState extends BlockEntityRenderState {
		private List<SuperByteBufferRenderState> parts = List.of();
	}

	public DrawingArmRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public RenderState createRenderState() {
		return new RenderState();
	}

	@Override
	public void extractRenderState(DrawingArmBlockEntity arm, RenderState state, float partialTicks, Vec3 camera,
		@Nullable CrumblingOverlay crumbling) {
		Level level = SmartBlockEntityRenderer.extractBase(arm, state, crumbling);
		int light = state.lightCoords;
		BlockState block = arm.getBlockState();
		ArmPosition position = ArmPosition.of(arm, partialTicks);
		List<SuperByteBufferRenderState> parts = new ArrayList<>(List.of(
			CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, block, Direction.DOWN)
				.cardinalLighting(level)
				.rotateCentered(KineticBlockEntityRenderer.getAngleForBe(arm, arm.getBlockPos(), Axis.Y), Direction.UP)
				.light(light)
				.color(KineticBlockEntityRenderer.getTintColor(arm))
				.extractRenderState(),
			CachedBuffers.partial(MachineParts.DISC, block)
				.cardinalLighting(level)
				.rotateCentered(position.discAngle(), Direction.UP)
				.light(light)
				.extractRenderState(),
			CachedBuffers.partial(MachineParts.PIN, block)
				.cardinalLighting(level)
				.translate(position.pinX(), 0, position.pinZ())
				.light(light)
				.extractRenderState(),
			CachedBuffers.partial(MachineParts.ROD, block)
				.cardinalLighting(level)
				.translate(position.pinX(), position.rodY(), position.pinZ())
				.rotateY(position.rodAngle())
				.scale(1, 1, position.rodLength())
				.light(light)
				.extractRenderState()));
		if (arm.isWeighted())
			parts.add(CachedBuffers.partial(MachineParts.WEIGHT, block)
				.cardinalLighting(level)
				.translate(position.pinX(), 0, position.pinZ())
				.light(light)
				.extractRenderState());
		state.parts = parts;
	}

	@Override
	public void submit(RenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		state.parts.forEach(part -> part.submit(ms, collector));
	}
}
