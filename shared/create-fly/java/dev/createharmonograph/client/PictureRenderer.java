package dev.createharmonograph.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.Frame;
import dev.createharmonograph.picture.PictureArea;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Draws a drawing that hangs on a wall. */
public class PictureRenderer implements BlockEntityRenderer<DrawingBlockEntity, PictureRenderer.RenderState> {

	/** Everything that is needed to draw the picture. The game does that later. */
	public static class RenderState extends BlockEntityRenderState {
		private @Nullable Identifier texture;
		private @Nullable PictureArea area;
		private @Nullable Frame frame;
		private int frameLight;
	}

	public PictureRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public RenderState createRenderState() {
		return new RenderState();
	}

	@Override
	public void extractRenderState(DrawingBlockEntity picture, RenderState state, float partialTicks, Vec3 camera,
		@Nullable CrumblingOverlay crumbling) {
		SmartBlockEntityRenderer.extractBase(picture, state, crumbling);
		state.texture = SheetTextures.get(picture.getDrawing());
		state.area = picture.getArea();
		state.frame = picture.getFrame();
		// Glow ink is only on the paper.
		state.frameLight = state.lightCoords;
		if (picture.isGlowing())
			state.lightCoords = SheetRenderer.FULL_LIGHT;
	}

	@Override
	public void submit(RenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.texture == null || state.area == null)
			return;
		SheetRenderer.submitPicture(state.texture, state.area, ms, collector, state.lightCoords);
		if (state.frame != null)
			SheetRenderer.submitFrame(state.frame, state.area, ms, collector, state.frameLight);
	}

	/** Pictures can be a lot larger than their block, so you can still see them after that is out of sight. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}
}
