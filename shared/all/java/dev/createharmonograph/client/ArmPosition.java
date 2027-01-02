package dev.createharmonograph.client;

import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * Where the parts of a Drawing Arm are, compared to the corner of its block. Angles are in radians.
 *
 * @param pinX the pin on the disc, which the rod turns around
 */
record ArmPosition(float discAngle, float pinX, float pinZ, float rodY, float rodAngle, float rodLength) {

	static ArmPosition of(DrawingArmBlockEntity arm, float partialTicks) {
		HarmonographBlockEntity harmonograph = arm.getHarmonograph();
		int number = harmonograph == null ? 0 : harmonograph.getArms()
			.indexOf(arm);
		float angle = harmonograph == null ? 0 : harmonograph.getArmAngle(number, partialTicks);
		float range = MachineParts.PIN_RANGE * (harmonograph == null ? 1 : harmonograph.getArmSwing(number, partialTicks));
		float pinX = 0.5f + (float) Stroke.offsetX(angle, arm.getReach()) * range;
		float pinZ = 0.5f + (float) Stroke.offsetY(angle, arm.getReach()) * range;

		// Without a pen to hold, the rod just points at the table.
		PenPosition pen = harmonograph == null ? null : PenPosition.of(harmonograph, partialTicks);
		Direction facing = arm.getBlockState()
			.getValue(DrawingArmBlock.FACING);
		float x = pen == null ? facing.getStepX() * 0.5f : facing.getStepX() + pen.x() - pinX;
		float z = pen == null ? facing.getStepZ() * 0.5f : facing.getStepZ() + pen.z() - pinZ;
		return new ArmPosition((float) Math.toRadians(angle), pinX, pinZ, number * MachineParts.ROD_HEIGHT,
			(float) Mth.atan2(x, z), Mth.sqrt(x * x + z * z) + MachineParts.ROD_OVERSHOOT);
	}
}
