package dev.createharmonograph.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the paper on the table and the pen above it. */
public class HarmonographRenderer
	implements BlockEntityRenderer<HarmonographBlockEntity, HarmonographRenderer.RenderState> {

	/** Everything that is needed to draw the paper and the pen. The game does that later. */
	public static class RenderState extends BlockEntityRenderState {
		private @Nullable Identifier sheet;
		private @Nullable SuperByteBufferRenderState pen;
		private @Nullable SuperByteBufferRenderState ink;
	}

	public HarmonographRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public RenderState createRenderState() {
		return new RenderState();
	}

	@Override
	public void extractRenderState(HarmonographBlockEntity harmonograph, RenderState state, float partialTicks,
		Vec3 camera, @Nullable CrumblingOverlay crumbling) {
		Level level = SmartBlockEntityRenderer.extractBase(harmonograph, state, crumbling);
		Drawing sheet = harmonograph.getVisibleSheet();
		state.sheet = sheet == null ? null : SheetTextures.get(harmonograph, sheet);
		state.pen = null;
		state.ink = null;

		PenPosition pen = PenPosition.of(harmonograph, partialTicks);
		if (pen == null)
			return;
		float y = harmonograph.isDrawing() ? 0 : MachineParts.PEN_LIFT;
		BlockState block = harmonograph.getBlockState();
		state.pen = CachedBuffers.partial(MachineParts.PEN, block)
			.cardinalLighting(level)
			.translate(pen.x(), y, pen.z())
			.light(state.lightCoords)
			.extractRenderState();
		if (harmonograph.getInk() != null)
			state.ink = CachedBuffers.partial(MachineParts.PEN_INK, block)
				.cardinalLighting(level)
				.translate(pen.x(), y, pen.z())
				.light(state.lightCoords)
				.color(0xFF000000 | Canvas.inkColor(harmonograph.getInk()))
				.extractRenderState();
	}

	@Override
	public void submit(RenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.sheet != null)
			SheetRenderer.submitOnTable(state.sheet, ms, collector, state.lightCoords);
		if (state.pen != null)
			state.pen.submit(ms, collector);
		if (state.ink != null)
			state.ink.submit(ms, collector);
	}
}
