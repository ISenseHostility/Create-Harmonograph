package dev.createharmonograph.version;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.core.Direction;

/** Sending corners to the video card, which is written differently in other versions of Minecraft. */
public final class Vertices {

	private Vertices() {}

	public static void add(VertexConsumer vertices, PoseStack.Pose pose, Vector3f pos, float u, float v, int light,
		int overlay, Direction normal) {
		vertices.vertex(pose.pose(), pos.x, pos.y, pos.z)
			.color(255, 255, 255, 255)
			.uv(u, v)
			.overlayCoords(overlay)
			.uv2(light)
			.normal(pose.normal(), normal.getStepX(), normal.getStepY(), normal.getStepZ())
			.endVertex();
	}
}
