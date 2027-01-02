package dev.createharmonograph.harmonograph;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Ratio;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.picture.DrawingItem;
import dev.createharmonograph.version.VersionedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Draws. With paper on the table, ink in the pen and two arms that turn, it draws one line, until that line closes. Every
 * line needs new ink.
 * <p>
 * The arms only move while the pen draws. They always start in the same place, so lines on the same sheet line up.
 */
public class HarmonographBlockEntity extends VersionedBlockEntity implements IHaveGoggleInformation {

	/** How much slower the arms turn than their shafts. Without this, most drawings would be done in a second. */
	private static final float GEAR_REDUCTION = 8;
	/** How often players get to know how far the pen is. In between, their own game works it out. */
	private static final int SYNC_TICKS = 20;
	/** How far a player's game can be off before the pen jumps to where it should be. */
	private static final float MAX_DIFFERENCE = 32;

	/** The paper on the table, without the line that is being drawn. */
	@Nullable
	private Drawing sheet;
	@Nullable
	private DyeColor ink;
	/** The line that is being drawn. */
	@Nullable
	private Stroke line;
	/** How many steps of that line are done. */
	private float progress;
	private float previousProgress;

	private final TableInventory inventory = new TableInventory(this);
	/** What players know about. Machines change the table without telling them. */
	@Nullable
	private Drawing knownSheet;
	@Nullable
	private DyeColor knownInk;

	private int ticksUntilSync = SYNC_TICKS;
	private int comparatorOutput;

	public HarmonographBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public HarmonographBlockEntity(BlockPos pos, BlockState state) {
		this(ModContent.HARMONOGRAPH_BE.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		// Lets a belt that ends at the table put things on it. It uses the inventory too.
		behaviours.add(new DirectBeltInputBehaviour(this));
	}

	// Drawing

	@Override
	public void tick() {
		super.tick();
		previousProgress = progress;
		if (isInCharge())
			noticeMachines();
		List<DrawingArmBlockEntity> arms = getArms();
		if (canDraw(arms))
			draw(arms.get(0), arms.get(1));
		if (isInCharge())
			updateComparators();
	}

	private boolean canDraw(List<DrawingArmBlockEntity> arms) {
		return sheet != null && ink != null && arms.size() == 2 && arms.get(0)
			.getSpeed() != 0
			&& arms.get(1)
				.getSpeed() != 0;
	}

	private void draw(DrawingArmBlockEntity armA, DrawingArmBlockEntity armB) {
		if (isInCharge())
			followArms(armA, armB);
		if (line == null)
			return;

		float fastest = Math.max(Math.abs(armA.getSpeed()), Math.abs(armB.getSpeed()));
		progress += Stroke.stepsFor(KineticBlockEntity.convertToAngular(fastest) / GEAR_REDUCTION);
		progress = Math.min(progress, line.total());
		if (!isInCharge())
			return;

		if (progress >= line.total())
			finishLine();
		else if (--ticksUntilSync <= 0)
			sync();
	}

	/** Players' games only show what the server does. Ponder has no server, so there it is on its own. */
	private boolean isInCharge() {
		return !level.isClientSide || isVirtual();
	}

	/** Starts a new line, unless the arms are still doing what they did before. */
	private void followArms(DrawingArmBlockEntity armA, DrawingArmBlockEntity armB) {
		Ratio ratio = Ratio.of(armA.getSpeed(), armB.getSpeed());
		if (line == null) {
			startLine(ratio, armA, armB, 0, 0);
			return;
		}
		if (line.ratio()
			.equals(ratio) && line.reachA() == armA.getReach() && line.reachB() == armB.getReach()
			&& line.weightA() == armA.isWeighted() && line.weightB() == armB.isWeighted())
			return;

		// Someone changed the machine while it was drawing. The pen goes on from where it is.
		int steps = (int) progress;
		float angleA = Mth.positiveModulo(line.angleA(steps), 360);
		float angleB = Mth.positiveModulo(line.angleB(steps), 360);
		keepUnfinishedLine();
		if (sheet.isFull())
			finishLine();
		else
			startLine(ratio, armA, armB, angleA, angleB);
	}

	private void startLine(Ratio ratio, DrawingArmBlockEntity armA, DrawingArmBlockEntity armB, float angleA,
		float angleB) {
		line = new Stroke(ratio, armA.getReach(), armB.getReach(), angleA, angleB, ink, 0,
			armA.isWeighted(), armB.isWeighted());
		progress = previousProgress = 0;
		sync();
	}

	private void finishLine() {
		keepUnfinishedLine();
		ink = null;
		playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1);
		sync();
	}

	private void keepUnfinishedLine() {
		if (line != null && (int) progress > 0)
			sheet = sheet.with(line.withSteps((int) progress));
		line = null;
		progress = previousProgress = 0;
	}

	/** The first two arms around the table that point at it. */
	public List<DrawingArmBlockEntity> getArms() {
		List<DrawingArmBlockEntity> arms = new ArrayList<>(2);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos pos = worldPosition.relative(side);
			BlockState state = level.getBlockState(pos);
			if (arms.size() < 2 && state.is(ModContent.DRAWING_ARM.get())
				&& state.getValue(DrawingArmBlock.FACING) == side.getOpposite()
				&& level.getBlockEntity(pos) instanceof DrawingArmBlockEntity arm)
				arms.add(arm);
		}
		return arms;
	}

	// State the rest of the mod asks for

	@Nullable
	public Drawing getSheet() {
		return sheet;
	}

	/** The sheet with the unfinished line on it. */
	@Nullable
	public Drawing getVisibleSheet() {
		return sheet == null || line == null ? sheet : sheet.with(line.withSteps((int) progress));
	}

	@Nullable
	public DyeColor getInk() {
		return ink;
	}

	public boolean isDrawing() {
		return line != null;
	}

	/** @param arm 0 for the first one and 1 for the second one */
	public float getArmAngle(int arm, float partialTicks) {
		if (line == null)
			return 0;
		float step = Mth.lerp(partialTicks, previousProgress, progress);
		return arm == 0 ? line.angleA(step) : line.angleB(step);
	}

	/** How much of its reach an arm still has. This only gets less than 1 while an arm with a weight draws. */
	public float getArmSwing(int arm, float partialTicks) {
		if (line == null)
			return 1;
		float step = Mth.lerp(partialTicks, previousProgress, progress);
		return (float) (arm == 0 ? line.swingA(step) : line.swingB(step));
	}

	/** From 0 to 1. */
	public float getProgress() {
		return line == null ? 0 : progress / line.total();
	}

	boolean isDone() {
		return sheet != null && !sheet.isBlank() && ink == null;
	}

	/** 15 means that there is a finished drawing. While it draws, the signal grows from 1 to 14. */
	public int getComparatorOutput() {
		if (isDone())
			return 15;
		return line == null ? 0 : 1 + Mth.floor(getProgress() * 13.99f);
	}

	private void updateComparators() {
		int output = getComparatorOutput();
		if (output == comparatorOutput)
			return;
		comparatorOutput = output;
		level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		// Display Links look by themselves too, but this makes them show the end of a line right away.
		DisplayLinkBlock.notifyGatherers(level, worldPosition);
	}

	// What players put in and take out

	/** Someone right-clicked the table. */
	public InteractionResult use(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean isDrawing = held.is(ModContent.DRAWING_ITEM.get());
		if (held.is(Items.PAPER) || isDrawing)
			return useSheet(player, held, isDrawing ? DrawingItem.getDrawing(held) : Drawing.BLANK);
		DyeColor dye = getColor(held);
		if (dye != null)
			return useDye(player, held, dye);
		if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && sheet != null) {
			if (!level.isClientSide)
				player.setItemInHand(hand, takeSheet());
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	private InteractionResult useSheet(Player player, ItemStack held, Drawing drawing) {
		// Swapping a blank sheet for another blank one is pointless.
		if (level.isClientSide || drawing.equals(sheet) && !isDrawing())
			return InteractionResult.SUCCESS;
		if (isDrawing())
			return refuse(player, "create_harmonograph.still_drawing");
		// The pen would start right away, and waste its ink.
		if (ink != null && drawing.isFull())
			return refuse(player, "create_harmonograph.sheet_is_full");
		ItemStack previous = takeSheet();
		useUp(player, held);
		setSheet(drawing);
		if (!previous.isEmpty())
			player.getInventory()
				.placeItemBackInInventory(previous);
		return InteractionResult.SUCCESS;
	}

	private InteractionResult useDye(Player player, ItemStack held, DyeColor color) {
		if (level.isClientSide || color == ink)
			return InteractionResult.SUCCESS;
		if (isDrawing())
			return refuse(player, "create_harmonograph.still_drawing");
		if (sheet != null && sheet.isFull())
			return refuse(player, "create_harmonograph.sheet_is_full");
		DyeColor previous = ink;
		useUp(player, held);
		setInk(color);
		if (previous != null && !player.getAbilities().instabuild)
			player.getInventory()
				.placeItemBackInInventory(toItem(previous));
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult refuse(Player player, String reason) {
		player.displayClientMessage(Component.translatable(reason), true);
		return InteractionResult.SUCCESS;
	}

	private static void useUp(Player player, ItemStack stack) {
		if (!player.getAbilities().instabuild)
			stack.shrink(1);
	}

	// What machines put in and take out

	/** For hoppers, funnels and belts. */
	public TableInventory getInventory() {
		return inventory;
	}

	/**
	 * Without a sound, and without telling players. Some machines only try whether something fits, and put it back right away.
	 * {@link #noticeMachines()} does the rest, as soon as it is certain.
	 */
	void replaceSheet(@Nullable Drawing drawing) {
		if (line != null)
			ink = null;
		sheet = drawing;
		line = null;
		progress = previousProgress = 0;
	}

	void replaceInk(@Nullable DyeColor color) {
		ink = color;
	}

	private void noticeMachines() {
		boolean newSheet = !Objects.equals(sheet, knownSheet);
		if (newSheet)
			playSound(SoundEvents.BOOK_PAGE_TURN, sheet == null ? 0.8f : 1);
		boolean newInk = ink != knownInk;
		if (newInk && ink != null)
			playSound(SoundEvents.DYE_USE, 1);
		if (newSheet || newInk)
			sync();
	}

	/** The color of a dye, or null if it is something else. */
	@Nullable
	static DyeColor getColor(ItemStack stack) {
		return stack.getItem() instanceof DyeItem dye ? dye.getDyeColor() : null;
	}

	static ItemStack toItem(DyeColor color) {
		return new ItemStack(DyeItem.byColor(color));
	}

	static ItemStack toItem(Drawing drawing) {
		return drawing.isBlank() ? new ItemStack(Items.PAPER) : DrawingItem.withDrawing(drawing);
	}

	// Changing what is on the table

	public void setSheet(@Nullable Drawing drawing) {
		sheet = drawing;
		line = null;
		progress = previousProgress = 0;
		playSound(SoundEvents.BOOK_PAGE_TURN, 1);
		sync();
	}

	public void setInk(@Nullable DyeColor color) {
		ink = color;
		playSound(SoundEvents.DYE_USE, 1);
		sync();
	}

	/** Takes the paper off the table, even if the pen isn't done yet. Then the ink that is left goes to waste. */
	public ItemStack takeSheet() {
		if (sheet == null)
			return ItemStack.EMPTY;
		if (line != null)
			ink = null;
		keepUnfinishedLine();
		ItemStack stack = toItem(sheet);
		sheet = null;
		playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f);
		sync();
		return stack;
	}

	private void playSound(SoundEvent sound, float pitch) {
		if (!level.isClientSide)
			level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, pitch);
	}

	/** Drops what is on the table when someone breaks it. */
	@Override
	public void destroy() {
		super.destroy();
		DyeColor unused = line == null ? ink : null;
		if (unused != null)
			Block.popResource(level, worldPosition, toItem(unused));
		if (sheet != null)
			Block.popResource(level, worldPosition, takeSheet());
	}

	// Goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		return HarmonographInfo.addTo(tooltip, this);
	}

	// Saving and rendering

	private void sync() {
		ticksUntilSync = SYNC_TICKS;
		knownSheet = sheet;
		knownInk = ink;
		setChanged();
		sendData();
	}

	@Override
	protected void writeData(CompoundTag tag) {
		put(tag, "Sheet", Drawing.CODEC, sheet);
		put(tag, "Ink", DyeColor.CODEC, ink);
		put(tag, "Line", Stroke.CODEC, line);
		tag.putFloat("Progress", progress);
	}

	@Override
	protected void readData(CompoundTag tag, boolean fromServer) {
		Stroke lineBefore = line;
		sheet = get(tag, "Sheet", Drawing.CODEC);
		ink = get(tag, "Ink", DyeColor.CODEC);
		knownSheet = sheet;
		knownInk = ink;
		line = get(tag, "Line", Stroke.CODEC);
		float newProgress = tag.getFloat("Progress");
		// The server is always a little behind. Don't let the pen jump back and forth because of that.
		if (fromServer && line != null && line.equals(lineBefore) && Math.abs(newProgress - progress) < MAX_DIFFERENCE)
			return;
		progress = previousProgress = newProgress;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition).expandTowards(0, 0.25, 0);
	}
}
