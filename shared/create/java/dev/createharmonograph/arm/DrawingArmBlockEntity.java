package dev.createharmonograph.arm;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Knows how fast its shaft turns and how far it reaches. The Harmonograph does the rest. */
public class DrawingArmBlockEntity extends KineticBlockEntity {

	/** Stress per RPM. */
	public static final double STRESS_IMPACT = 1;

	private ScrollValueBehaviour reach;

	public DrawingArmBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public DrawingArmBlockEntity(BlockPos pos, BlockState state) {
		this(ModContent.DRAWING_ARM_BE.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		reach = new ScrollValueBehaviour(Component.translatable("create_harmonograph.reach"), this,
			new CenteredSideValueBoxTransform(DrawingArmBlockEntity::hasReachPanel)) {
			@Override
			public boolean bypassesInput(ItemStack held) {
				return held.is(DrawingArmBlock.WEIGHT);
			}
		};
		reach.between(1, Stroke.MAX_REACH);
		reach.value = Stroke.MAX_REACH;
		behaviours.add(reach);
	}

	/** Every side that isn't against the table. */
	private static boolean hasReachPanel(BlockState state, Direction side) {
		return side.getAxis() != Axis.Y && side != state.getValue(DrawingArmBlock.FACING);
	}

	/** How far this arm moves the pen, from 1 to {@link Stroke#MAX_REACH}. */
	public int getReach() {
		// Before anyone sets it, saved blocks from a schematic can say 0.
		return Math.max(1, reach.getValue());
	}

	/** An arm with a weight swings less and less far. */
	public boolean isWeighted() {
		return getBlockState().getValue(DrawingArmBlock.WEIGHTED);
	}

	public void setReach(int value) {
		reach.setValue(value);
	}

	/** The Harmonograph that uses this arm, if any. It only uses two. */
	@Nullable
	public HarmonographBlockEntity getHarmonograph() {
		BlockPos pos = worldPosition.relative(getBlockState().getValue(DrawingArmBlock.FACING));
		return level.getBlockEntity(pos) instanceof HarmonographBlockEntity harmonograph && harmonograph.getArms()
			.contains(this) ? harmonograph : null;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		// The rod reaches over the table, and a weight sticks out at the top.
		return new AABB(worldPosition).inflate(1, 0, 1)
			.expandTowards(0, 0.25, 0);
	}
}
