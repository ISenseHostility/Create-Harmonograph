package dev.createharmonograph.client;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.picture.Frame;
import dev.createharmonograph.picture.PictureArea;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;

/** Draws a flat piece of paper. */
final class SheetRenderer {

	/** The space around the item, just like the flat pictures of other items. */
	static final float ITEM_EDGE = 1 / 16f;
	/** The brightest there is, for drawings with glow ink. */
	static final int FULL_LIGHT = 0xF000F0;
	/** Leaves an edge of wall around drawings that hang on it, no matter how large they are. In blocks. */
	private static final float MARGIN = 1 / 16f;
	/** Without this, the front and the back flicker whenever something else tells the game to show both. */
	private static final float THICKNESS = 1 / 256f;

	private SheetRenderer() {}

	/** On top of the Harmonograph, with the top of the drawing to the north. */
	static void submitOnTable(Identifier texture, PoseStack ms, SubmitNodeCollector collector, int light) {
		float low = (1 - MachineParts.SHEET_SIZE) / 2;
		float high = 1 - low;
		float y = MachineParts.SHEET_HEIGHT;
		quad(texture, ms, collector, light, OverlayTexture.NO_OVERLAY, Direction.UP, Direction.UP,
			new Vector3f(low, y, high), new Vector3f(high, y, high), new Vector3f(high, y, low), new Vector3f(low, y, low));
	}

	static void submitPicture(Identifier texture, PictureArea area, PoseStack ms, SubmitNodeCollector collector,
		int light) {
		float low = MARGIN / area.size();
		float high = 1 - low;
		// Like maps, pictures are equally bright on every wall. So they get the light of something that lies flat.
		quad(texture, ms, collector, light, OverlayTexture.NO_OVERLAY, area.front(), Direction.UP,
			corner(area, low, low), corner(area, high, low), corner(area, high, high), corner(area, low, high));
	}

	static void submitFrame(Frame frame, PictureArea area, PoseStack ms, SubmitNodeCollector collector, int light) {
		collector.submitCustomGeometry(ms,
			RenderTypes.entitySolid(CreateHarmonograph.id(MachineParts.frameTexture(frame))), (pose, vertices) -> FrameShape
				.build(area, (pos, u, v) -> add(vertices, pose, pos, u, v, light, OverlayTexture.NO_OVERLAY, Direction.UP)));
	}

	private static Vector3f corner(PictureArea area, float across, float height) {
		return new Vector3f(area.at(Axis.X, across, height), area.at(Axis.Y, across, height),
			area.at(Axis.Z, across, height));
	}

	static void submitItem(Drawing drawing, PoseStack ms, SubmitNodeCollector collector, int light, int overlay) {
		float low = ITEM_EDGE;
		float high = 1 - low;
		quad(SheetTextures.get(drawing), ms, collector, light, overlay, Direction.SOUTH, Direction.SOUTH,
			new Vector3f(low, low, 0.5f), new Vector3f(high, low, 0.5f), new Vector3f(high, high, 0.5f),
			new Vector3f(low, high, 0.5f));
	}

	/**
	 * The corners go from the bottom left of the drawing to the right, and then around.
	 *
	 * @param lit the side that the light on the paper is for
	 */
	private static void quad(Identifier texture, PoseStack ms, SubmitNodeCollector collector, int light, int overlay,
		Direction front, Direction lit, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
		collector.submitCustomGeometry(ms, RenderTypes.entitySolid(texture), (pose, vertices) -> {
			add(vertices, pose, a, 0, 1, light, overlay, lit);
			add(vertices, pose, b, 1, 1, light, overlay, lit);
			add(vertices, pose, c, 1, 0, light, overlay, lit);
			add(vertices, pose, d, 0, 0, light, overlay, lit);

			// The back is empty. The edge of the paper has just one colour, so stretching a bit of that is enough.
			float edge = 0.5f / 128;
			Direction back = lit.getOpposite();
			Vector3f behind = front.step()
				.mul(-THICKNESS);
			add(vertices, pose, new Vector3f(d).add(behind), 0, 0, light, overlay, back);
			add(vertices, pose, new Vector3f(c).add(behind), edge, 0, light, overlay, back);
			add(vertices, pose, new Vector3f(b).add(behind), edge, edge, light, overlay, back);
			add(vertices, pose, new Vector3f(a).add(behind), 0, edge, light, overlay, back);
		});
	}

	private static void add(VertexConsumer vertices, PoseStack.Pose pose, Vector3f pos, float u, float v, int light,
		int overlay, Direction normal) {
		vertices.addVertex(pose, pos)
			.setColor(-1)
			.setUv(u, v)
			.setOverlay(overlay)
			.setLight(light)
			.setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
	}
}
