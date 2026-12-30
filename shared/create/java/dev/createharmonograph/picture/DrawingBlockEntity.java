package dev.createharmonograph.picture;

import java.util.List;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.version.VersionedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Remembers what is on the paper, and how large it should look. */
public class DrawingBlockEntity extends VersionedBlockEntity {

	public static final int MAX_SIZE = 8;

	private Drawing drawing = Drawing.BLANK;
	private ScrollValueBehaviour size;

	public DrawingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public DrawingBlockEntity(BlockPos pos, BlockState state) {
		this(ModContent.DRAWING_BE.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		size = new ScrollValueBehaviour(Component.translatable("create_harmonograph.size"), this, new SizePanel());
		size.between(1, MAX_SIZE)
			.withFormatter(blocks -> blocks + "x" + blocks)
			// Otherwise there would always be a box in front of the picture.
			.requiresWrench()
			.withClientCallback(blocks -> invalidateRenderBoundingBox());
		size.value = 1;
		behaviours.add(size);
	}

	/** Lies on the paper instead of on the outside of the block. */
	private static class SizePanel extends CenteredSideValueBoxTransform {

		SizePanel() {
			super((state, side) -> side == state.getValue(DrawingBlock.FACING));
		}

		@Override
		protected Vec3 getSouthLocation() {
			return new Vec3(0.5, 0.5, 1.5 / 16);
		}
	}

	public Drawing getDrawing() {
		return drawing;
	}

	public void setDrawing(Drawing drawing) {
		this.drawing = drawing;
		setChanged();
		sendData();
	}

	/** How many blocks wide and tall the picture looks. */
	public int getSize() {
		return Math.max(1, size.getValue());
	}

	public void setSize(int blocks) {
		size.setValue(blocks);
	}

	/** To where the picture reaches from this block, as seen by someone who looks at it. Even sizes grow right and up first. */
	public PictureArea getArea() {
		Direction facing = getBlockState().getValue(DrawingBlock.FACING);
		return PictureArea.of(facing, getSize());
	}

	@Override
	protected void writeData(CompoundTag tag) {
		put(tag, "Drawing", Drawing.CODEC, drawing);
	}

	/** What a schematic may copy. A Schematicannon only hangs up a drawing if it has the same one, so nobody gets it for free. */
	@Override
	protected void writeSafeData(CompoundTag tag) {
		writeData(tag);
	}

	@Override
	protected void readData(CompoundTag tag, boolean fromServer) {
		Drawing saved = get(tag, "Drawing", Drawing.CODEC);
		drawing = saved == null ? Drawing.BLANK : saved;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition).inflate(MAX_SIZE);
	}
}
