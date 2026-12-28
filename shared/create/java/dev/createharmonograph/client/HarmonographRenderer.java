package dev.createharmonograph.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the paper on the table and the pen above it. */
public class HarmonographRenderer extends SafeBlockEntityRenderer<HarmonographBlockEntity> {

	public HarmonographRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(HarmonographBlockEntity harmonograph, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		Drawing sheet = harmonograph.getVisibleSheet();
		if (sheet != null)
			SheetRenderer.renderOnTable(harmonograph, sheet, ms, buffer, light);

		PenPosition pen = PenPosition.of(harmonograph, partialTicks);
		if (pen == null)
			return;
		float y = harmonograph.isDrawing() ? 0 : MachineParts.PEN_LIFT;
		BlockState state = harmonograph.getBlockState();
		VertexConsumer solid = buffer.getBuffer(RenderType.solid());
		CachedBuffers.partial(MachineParts.PEN, state)
			.translate(pen.x(), y, pen.z())
			.light(light)
			.renderInto(ms, solid);
		if (harmonograph.getInk() != null)
			CachedBuffers.partial(MachineParts.PEN_INK, state)
				.translate(pen.x(), y, pen.z())
				.light(light)
				.color(Canvas.inkColor(harmonograph.getInk()))
				.renderInto(ms, solid);
	}
}
