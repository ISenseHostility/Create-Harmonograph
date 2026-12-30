package dev.createharmonograph.picture;

import java.util.List;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers what is on the paper, and how large it should look. */
public class DrawingBlockEntity extends SmartBlockEntity {

	public static final int MAX_SIZE = 8;

	private Drawing drawing = Drawing.BLANK;
	private ServerScrollValueBehaviour size;

	public DrawingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public DrawingBlockEntity(BlockPos pos, BlockState state) {
		this(ModContent.DRAWING_BE.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
		size = new ServerScrollValueBehaviour(this).between(1, MAX_SIZE);
		size.setValue(1);
		behaviours.add(size);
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
	protected void write(ValueOutput output, boolean clientPacket) {
		output.store("Drawing", Drawing.CODEC, drawing);
		super.write(output, clientPacket);
	}

	/** What a schematic may copy. A Schematicannon only hangs up a drawing if it has the same one, so nobody gets it for free. */
	@Override
	public void writeSafe(ValueOutput output) {
		super.writeSafe(output);
		output.store("Drawing", Drawing.CODEC, drawing);
	}

	@Override
	protected void read(ValueInput input, boolean clientPacket) {
		super.read(input, clientPacket);
		drawing = input.read("Drawing", Drawing.CODEC)
			.orElse(Drawing.BLANK);
	}
}
