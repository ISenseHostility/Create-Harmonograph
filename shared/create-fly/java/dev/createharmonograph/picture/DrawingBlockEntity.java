package dev.createharmonograph.picture;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.version.VersionDifferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers what is on the paper, and how large it should look. */
public class DrawingBlockEntity extends SmartBlockEntity {

	public static final int MAX_SIZE = 8;

	private Drawing drawing = Drawing.BLANK;
	private boolean glowing;
	@Nullable
	private Frame frame;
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

	/** Whether it is as bright in the dark as in daylight. */
	public boolean isGlowing() {
		return glowing;
	}

	public void setGlowing(boolean glowing) {
		this.glowing = glowing;
		setChanged();
		sendData();
	}

	/** What is around it, or null if it is only paper. */
	@Nullable
	public Frame getFrame() {
		return frame;
	}

	public void setFrame(@Nullable Frame frame) {
		this.frame = frame;
		setChanged();
		sendData();
	}

	/** Someone right-clicked it. */
	InteractionResult use(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		Frame newFrame = FrameItems.from(held);
		return newFrame == null ? useInk(player, held) : useFrame(player, held, newFrame);
	}

	/** Every drawing has one frame at most, so the old one comes back. */
	private InteractionResult useFrame(Player player, ItemStack held, Frame newFrame) {
		if (newFrame == frame || !player.mayBuild())
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		Frame previous = frame;
		setFrame(newFrame);
		level.playSound(null, worldPosition, newFrame == Frame.WOOD ? SoundEvents.WOOD_PLACE : SoundEvents.COPPER_PLACE,
			SoundSource.BLOCKS, 1, 1);
		if (player.getAbilities().instabuild)
			return InteractionResult.SUCCESS;
		held.shrink(1);
		if (previous != null)
			VersionDifferences.giveBack(player, new ItemStack(FrameItems.of(previous)));
		return InteractionResult.SUCCESS;
	}

	/** The two kinds of ink sacs do the same as on a sign. */
	private InteractionResult useInk(Player player, ItemStack held) {
		boolean glow = held.is(Items.GLOW_INK_SAC);
		if (glow == glowing || !glow && !held.is(Items.INK_SAC) || !player.mayBuild())
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		if (!player.getAbilities().instabuild)
			held.shrink(1);
		setGlowing(glow);
		level.playSound(null, worldPosition, glow ? SoundEvents.GLOW_INK_SAC_USE : SoundEvents.INK_SAC_USE,
			SoundSource.BLOCKS, 1, 1);
		return InteractionResult.SUCCESS;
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
		writeData(output);
		super.write(output, clientPacket);
	}

	private void writeData(ValueOutput output) {
		output.store("Drawing", Drawing.CODEC, drawing);
		if (glowing)
			output.putBoolean("Glowing", true);
		output.storeNullable("Frame", Frame.CODEC, frame);
	}

	/** What a schematic may copy. A Schematicannon only hangs up a drawing if it has the same one, so nobody gets it for free. */
	@Override
	public void writeSafe(ValueOutput output) {
		super.writeSafe(output);
		writeData(output);
	}

	@Override
	protected void read(ValueInput input, boolean clientPacket) {
		super.read(input, clientPacket);
		drawing = input.read("Drawing", Drawing.CODEC)
			.orElse(Drawing.BLANK);
		glowing = input.getBooleanOr("Glowing", false);
		frame = input.read("Frame", Frame.CODEC)
			.orElse(null);
	}
}
