package dev.createharmonograph.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.createharmonograph.picture.DrawingBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Draws a drawing that hangs on a wall. */
public class PictureRenderer extends SafeBlockEntityRenderer<DrawingBlockEntity> {

	public PictureRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(DrawingBlockEntity picture, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		SheetRenderer.renderPicture(picture.getDrawing(), picture.getArea(), ms, buffer,
			picture.isGlowing() ? SheetRenderer.FULL_LIGHT : light);
		// Glow ink is only on the paper.
		if (picture.getFrame() != null)
			SheetRenderer.renderFrame(picture.getFrame(), picture.getArea(), ms, buffer, light);
	}
}
