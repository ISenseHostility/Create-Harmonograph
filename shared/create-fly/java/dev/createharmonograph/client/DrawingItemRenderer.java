package dev.createharmonograph.client;

import java.util.function.Consumer;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;

import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.picture.DrawingItem;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;

/** Shows the drawing itself on the item. */
class DrawingItemRenderer implements SpecialModelRenderer<Drawing> {

	@Override
	public Drawing extractArgument(ItemStack stack) {
		return DrawingItem.getDrawing(stack);
	}

	@Override
	public void submit(@Nullable Drawing drawing, PoseStack ms, SubmitNodeCollector collector, int light, int overlay,
		boolean hasFoil, int outlineColor) {
		SheetRenderer.submitItem(drawing == null ? Drawing.BLANK : drawing, ms, collector, light, overlay);
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		output.accept(new Vector3f(SheetRenderer.ITEM_EDGE, SheetRenderer.ITEM_EDGE, 0.5f));
		output.accept(new Vector3f(1 - SheetRenderer.ITEM_EDGE, 1 - SheetRenderer.ITEM_EDGE, 0.5f));
	}

	/** What "items/drawing.json" asks for. */
	record Unbaked() implements SpecialModelRenderer.Unbaked<Drawing> {

		static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

		@Override
		public SpecialModelRenderer<Drawing> bake(BakingContext context) {
			return new DrawingItemRenderer();
		}

		@Override
		public MapCodec<Unbaked> type() {
			return CODEC;
		}
	}
}
