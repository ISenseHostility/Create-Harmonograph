package dev.createharmonograph.client;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;

/** Where the pen is, compared to the corner of the table. */
record PenPosition(float x, float z) {

	/** Null if there aren't two arms to hold the pen. */
	@Nullable
	static PenPosition of(HarmonographBlockEntity harmonograph, float partialTicks) {
		List<DrawingArmBlockEntity> arms = harmonograph.getArms();
		if (arms.size() < 2)
			return null;
		double x = 0;
		double z = 0;
		for (int arm = 0; arm < 2; arm++) {
			float angle = harmonograph.getArmAngle(arm, partialTicks);
			int reach = arms.get(arm)
				.getReach();
			float swing = harmonograph.getArmSwing(arm, partialTicks);
			x += Stroke.offsetX(angle, reach) * swing / 2;
			z += Stroke.offsetY(angle, reach) * swing / 2;
		}
		return new PenPosition((float) (0.5 + x * MachineParts.PEN_RANGE), (float) (0.5 + z * MachineParts.PEN_RANGE));
	}
}
