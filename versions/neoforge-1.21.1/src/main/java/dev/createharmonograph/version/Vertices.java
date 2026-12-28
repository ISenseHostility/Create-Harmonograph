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
		vertices.addVertex(pose, pos)
			.setColor(-1)
			.setUv(u, v)
			.setOverlay(overlay)
			.setLight(light)
			.setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
	}
}
