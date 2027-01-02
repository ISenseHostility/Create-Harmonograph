package dev.createharmonograph.gametest;

import java.util.List;
import java.util.Objects;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlock;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlock;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.funnel.FunnelBlock;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkBlock;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.zurrtum.create.content.schematics.requirement.ItemRequirement;
import com.zurrtum.create.content.trains.display.FlapDisplayBlockEntity;
import com.zurrtum.create.content.trains.display.FlapDisplaySection;
import com.zurrtum.create.foundation.utility.BlockHelper;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.ModContent;
import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Ratio;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographInfo;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import dev.createharmonograph.picture.Frame;
import dev.createharmonograph.picture.FrameItems;
import dev.createharmonograph.version.VersionDifferences;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Run these with {@code gradlew runGameTests}, or in game with {@code /test runall}. */
public class HarmonographTests {

	private static final String EMPTY_ROOM = CreateHarmonograph.ID + ":empty";
	private static final BlockPos TABLE = new BlockPos(5, 3, 5);
	private static final BlockPos WEST_ARM = TABLE.west();
	private static final BlockPos EAST_ARM = TABLE.east();

	// The maths

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void speedsBecomeTheSimplestRatio(GameTestHelper helper) {
		assertEquals(Ratio.of(32, -64), new Ratio(1, -2), "ratio of 32 to -64");
		assertEquals(Ratio.of(-48, -32), new Ratio(-3, -2), "ratio of -48 to -32");
		assertEquals(Ratio.of(16, 16), new Ratio(1, 1), "ratio of 16 to 16");
		assertEquals(Ratio.of(21.333334f, 64), new Ratio(1, 3), "ratio of a third");
		assertEquals(Ratio.of(1, 256), new Ratio(1, 32), "ratio of 1 to 256");
		assertEquals(new Ratio(1, -2).points(), 3, "points of 1 to -2");
		assertEquals(new Ratio(1, -4).points(), 5, "points of 1 to -4");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void everyLineEndsWhereItStarted(GameTestHelper helper) {
		for (int a = 1; a <= Ratio.MAX; a++)
			for (int b = -Ratio.MAX; b <= Ratio.MAX; b++) {
				if (b == 0)
					continue;
				Stroke line = Stroke.complete(a, b, 16, 7, DyeColor.BLACK);
				assertClose(line.penX(line.total()), line.penX(0), "end of " + line);
				assertClose(line.penY(line.total()), line.penY(0), "end of " + line);
			}
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void drawingBitByBitLooksTheSame(GameTestHelper helper) {
		Drawing finished = DrawingItem.getDrawing(DrawingItem.example());
		Canvas atOnce = new Canvas();
		atOnce.show(finished);

		Canvas slowly = new Canvas();
		Drawing done = Drawing.BLANK;
		for (Stroke stroke : finished.strokes()) {
			for (int steps = 0; steps < stroke.total(); steps += 7)
				slowly.show(done.with(stroke.withSteps(steps)));
			done = done.with(stroke);
		}
		slowly.show(done);
		for (int y = 0; y < Canvas.SIZE; y++)
			for (int x = 0; x < Canvas.SIZE; x++)
				assertEquals(slowly.getPixel(x, y), atOnce.getPixel(x, y), "pixel " + x + ", " + y);
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void weightsMakeALineSpiralInwards(GameTestHelper helper) {
		Stroke plain = Stroke.complete(1, -2, 16, 8, DyeColor.BLACK);
		for (int weights = 1; weights <= 3; weights++) {
			Stroke line = plain.withWeights((weights & 1) != 0, (weights & 2) != 0);
			assertEquals(line.total(), 8 * plain.total(), "steps of " + line);
			assertClose(line.penY(0), plain.penY(0), "start of " + line);
			assertClose(line.swingA(line.total()), line.weightA() ? 0.1 : 1, "swing of the first arm after " + line);
			assertClose(line.swingB(line.total()), line.weightB() ? 0.1 : 1, "swing of the second arm after " + line);
			assertClose(line.penY(line.total()), ((line.weightA() ? 0.1 : 1) + (line.weightB() ? 0.05 : 0.5)) / 2,
				"end of " + line);
			assertEquals(Stroke.CODEC.parse(NbtOps.INSTANCE, Stroke.CODEC.encodeStart(NbtOps.INSTANCE, line)
				.result()
				.orElseThrow())
				.result()
				.orElseThrow(), line, "line after saving and loading");
		}
		assertEquals(Stroke.complete(32, -31, 16, 16, DyeColor.BLACK)
			.withWeights(true, true)
			.total(), 2 * 32 * 64, "steps of the longest line");
		// Lines without weights are saved like they were before there were any.
		assertEquals(Stroke.CODEC.encodeStart(NbtOps.INSTANCE, plain)
			.result()
			.orElseThrow()
			.toString()
			.contains("weight"), false, "weights in a line without them");
		helper.succeed();
	}

	// Drawing

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void drawsOneLineAndStops(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(30, () -> {
				assertEquals(table.isDrawing(), true, "drawing after 30 ticks");
				int signal = table.getComparatorOutput();
				if (signal < 2 || signal > 13)
					throw failure("The comparator gives " + signal + " halfway");
			})
			.thenExecuteAfter(55, () -> {
				// The first arm is the one at the east side.
				assertEquals(table.getSheet(), Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.RED)), "drawing");
				assertEquals(table.getInk(), null, "ink after the line");
				assertEquals(table.isDrawing(), false, "drawing after the line");
				assertEquals(table.getComparatorOutput(), 15, "comparator after the line");
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 200)
	public void onlyTheRatioMatters(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 64, 128);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(120, () -> assertEquals(table.isDrawing(), true, "drawing at half the speed"))
			.thenExecuteAfter(40,
				() -> assertEquals(table.getSheet(), Drawing.of(Stroke.complete(2, 1, 16, 16, DyeColor.RED)), "drawing"))
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void waitsUntilEverythingIsThere(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, 0);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(10, () -> {
				assertEquals(table.isDrawing(), false, "drawing with one arm that stands still");
				setMotor(helper, EAST_ARM, 128);
				table.setInk(null);
			})
			.thenExecuteAfter(10, () -> {
				assertEquals(table.isDrawing(), false, "drawing without ink");
				table.setInk(DyeColor.RED);
				table.takeSheet();
			})
			.thenExecuteAfter(10, () -> {
				assertEquals(table.isDrawing(), false, "drawing without paper");
				table.setSheet(Drawing.BLANK);
			})
			.thenExecuteAfter(10, () -> assertEquals(table.isDrawing(), true, "drawing with everything"))
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void goesOnAfterTheArmsStopped(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		float[] progress = new float[1];
		helper.startSequence()
			.thenExecuteAfter(30, () -> setMotor(helper, WEST_ARM, 0))
			.thenExecuteAfter(5, () -> progress[0] = table.getProgress())
			.thenExecuteAfter(10, () -> {
				assertEquals(table.getProgress(), progress[0], "progress while one arm stands still");
				setMotor(helper, WEST_ARM, 128);
			})
			.thenExecuteAfter(50,
				() -> assertEquals(table.getSheet(), Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.RED)), "drawing"))
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 200)
	public void changingTheMachineBendsTheLine(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(30, () -> arm(helper, EAST_ARM).setReach(5))
			.thenExecuteAfter(100, () -> {
				List<Stroke> strokes = table.getSheet()
					.strokes();
				assertEquals(strokes.size(), 2, "lines");
				Stroke before = strokes.get(0);
				Stroke after = strokes.get(1);
				assertEquals(before.isComplete(), false, "first line is complete");
				assertEquals(after.isComplete(), true, "second line is complete");
				assertEquals(after.reachA(), 5, "new reach");
				float turned = before.angleA(before.steps()) - after.angleA(0);
				assertClose(turned - Math.round(turned / 360) * 360, 0, "jump in the angle of the first arm");
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 250)
	public void moreDyeAddsALine(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(90, () -> {
				setMotor(helper, WEST_ARM, -128);
				table.setInk(DyeColor.BLUE);
			})
			.thenExecuteAfter(90,
				() -> assertEquals(table.getSheet(), Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.RED),
					Stroke.complete(-2, -1, 16, 16, DyeColor.BLUE)), "drawing"))
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void usesTheTwoArmsThatPointAtIt(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 0, 0);
		placeArm(helper, TABLE.north(), Direction.NORTH);
		assertEquals(table.getArms(), List.of(arm(helper, EAST_ARM), arm(helper, WEST_ARM)), "arms");
		assertEquals(arm(helper, WEST_ARM).getHarmonograph(), table, "table of the west arm");
		assertEquals(arm(helper, TABLE.north()).getHarmonograph(), null, "table of an arm that points away");

		placeArm(helper, TABLE.south(), Direction.NORTH);
		assertEquals(table.getArms()
			.size(), 2, "arms if there are three");
		assertEquals(arm(helper, WEST_ARM).getHarmonograph(), null, "table of the arm that is too much");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void savesTheUnfinishedLine(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(30, () -> {
				HarmonographBlockEntity loaded = (HarmonographBlockEntity) saveAndLoad(table);
				assertEquals(loaded.getVisibleSheet(), table.getVisibleSheet(), "drawing after loading");
				assertEquals(loaded.getInk(), DyeColor.RED, "ink after loading");
				assertEquals(loaded.getProgress(), table.getProgress(), "progress after loading");
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 200)
	public void oneShaftIsEnoughWithTwoCogwheels(GameTestHelper helper) {
		BlockPos northArm = TABLE.north();
		helper.setBlock(TABLE, ModContent.HARMONOGRAPH.get());
		placeArm(helper, WEST_ARM, Direction.EAST);
		placeArm(helper, northArm, Direction.SOUTH);
		helper.setBlock(WEST_ARM.below(), AllBlocks.COGWHEEL.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		helper.setBlock(northArm.below(), AllBlocks.LARGE_COGWHEEL.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		placeMotor(helper, northArm.below(2), Direction.UP, 64);
		HarmonographBlockEntity table = blockEntity(helper, TABLE, HarmonographBlockEntity.class);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(180, () -> {
				assertEquals(table.getComparatorOutput(), 15, "comparator");
				assertEquals(table.getSheet()
					.strokes()
					.get(0)
					.ratio()
					.points(), 3, "points");
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 1000)
	public void armsWithAWeightDrawASpiral(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		helper.setBlock(WEST_ARM, helper.getBlockState(WEST_ARM)
			.setValue(DrawingArmBlock.WEIGHTED, true));
		load(table, DyeColor.RED);
		// The arm at the east is the first one.
		Stroke expected = Stroke.complete(-2, 1, 16, 16, DyeColor.RED)
			.withWeights(false, true);
		helper.startSequence()
			.thenWaitUntil(() -> assertEquals(table.getProgress() > 0.5f, true, "drawing halfway"))
			.thenExecute(() -> {
				assertClose(table.getArmSwing(0, 1), 1, "swing of the arm without a weight");
				assertEquals(table.getArmSwing(1, 1) < 0.6f, true, "swing of the arm with a weight gets less");
				HarmonographBlockEntity loaded = (HarmonographBlockEntity) saveAndLoad(table);
				assertEquals(loaded.getVisibleSheet(), table.getVisibleSheet(), "drawing after loading");
				assertEquals(loaded.getProgress(), table.getProgress(), "progress after loading");
			})
			.thenWaitUntil(() -> assertEquals(table.getComparatorOutput(), 15, "comparator"))
			.thenExecute(() -> {
				assertEquals(table.getSheet(), Drawing.of(expected), "drawing");
				assertEquals(table.getInk(), null, "ink after the line");
				assertClose(table.getArmSwing(1, 1), 1, "swing after the line");
			})
			.thenSucceed();
	}

	// Putting things in and taking them out

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void takesPaperAndDye(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 0, 0);
		Player player = makePlayer(helper);

		ItemStack paper = hold(player, new ItemStack(Items.PAPER, 3));
		use(helper, player, TABLE);
		use(helper, player, TABLE);
		assertEquals(paper.getCount(), 2, "paper left after putting it on the table twice");
		assertEquals(table.getSheet(), Drawing.BLANK, "sheet");

		ItemStack red = hold(player, VersionDifferences.dye(DyeColor.RED)
			.copyWithCount(2));
		use(helper, player, TABLE);
		use(helper, player, TABLE);
		assertEquals(red.getCount(), 1, "dye left after using it twice");
		assertEquals(table.getInk(), DyeColor.RED, "ink");

		hold(player, VersionDifferences.dye(DyeColor.BLUE)
			.copyWithCount(2));
		use(helper, player, TABLE);
		assertEquals(table.getInk(), DyeColor.BLUE, "ink after changing it");
		assertEquals(player.getInventory()
			.countItem(VersionDifferences.dye(DyeColor.RED)
				.getItem()), 1, "red dye that came back");

		hold(player, ItemStack.EMPTY);
		use(helper, player, TABLE);
		assertEquals(player.getMainHandItem()
			.getItem(), Items.PAPER, "item from the table");
		assertEquals(table.getSheet(), null, "sheet after taking it");
		assertEquals(table.getInk(), DyeColor.BLUE, "unused ink after taking the paper");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void isLeftAloneWhileItDraws(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		Player player = makePlayer(helper);
		helper.startSequence()
			.thenExecuteAfter(30, () -> {
				ItemStack paper = hold(player, new ItemStack(Items.PAPER, 1));
				use(helper, player, TABLE);
				assertEquals(paper.getCount(), 1, "paper left");
				ItemStack dye = hold(player, VersionDifferences.dye(DyeColor.BLUE));
				use(helper, player, TABLE);
				assertEquals(dye.getCount(), 1, "dye left");
				assertEquals(table.isDrawing(), true, "drawing");

				hold(player, ItemStack.EMPTY);
				use(helper, player, TABLE);
				Drawing half = DrawingItem.getDrawing(player.getMainHandItem());
				assertEquals(half.strokes()
					.size(), 1, "lines on the unfinished drawing");
				assertEquals(half.strokes()
					.get(0)
					.isComplete(), false, "line on the unfinished drawing is complete");
				assertEquals(table.getInk(), null, "ink after taking an unfinished drawing");
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void newPaperSwapsAFinishedDrawing(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 0, 0);
		Drawing drawing = DrawingItem.getDrawing(DrawingItem.example());
		Player player = makePlayer(helper);
		hold(player, DrawingItem.withDrawing(drawing));
		use(helper, player, TABLE);
		assertEquals(table.getSheet(), drawing, "drawing on the table");
		assertEquals(player.getMainHandItem()
			.isEmpty(), true, "empty hand");

		hold(player, new ItemStack(Items.PAPER, 2));
		use(helper, player, TABLE);
		assertEquals(table.getSheet(), Drawing.BLANK, "paper on the table");
		assertEquals(player.getInventory()
			.countItem(ModContent.DRAWING_ITEM.get()), 1, "drawings that came back");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void aFullSheetTakesNoMoreDye(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 0, 0);
		Drawing full = Drawing.BLANK;
		for (int i = 0; i < Drawing.MAX_STROKES; i++)
			full = full.with(Stroke.complete(1, -2, 1 + i % 16, 16, DyeColor.RED));
		table.setSheet(full);
		Player player = makePlayer(helper);
		ItemStack dye = hold(player, VersionDifferences.dye(DyeColor.BLUE));
		use(helper, player, TABLE);
		assertEquals(dye.getCount(), 1, "dye left");
		assertEquals(table.getInk(), null, "ink");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void breakingItDropsWhatIsOnIt(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 0, 0);
		table.setSheet(DrawingItem.getDrawing(DrawingItem.example()));
		table.setInk(DyeColor.LIME);
		helper.destroyBlock(TABLE);
		helper.startSequence()
			.thenExecuteAfter(2, () -> {
				helper.assertItemEntityCountIs(ModContent.HARMONOGRAPH_ITEM.get(), TABLE, 3, 0);
				helper.assertItemEntityCountIs(VersionDifferences.dye(DyeColor.LIME)
				.getItem(), TABLE, 3, 1);
				assertDropped(helper, DrawingItem.getDrawing(DrawingItem.example()), TABLE);
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void dyeIsNotWastedOnAFullSheet(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		Drawing full = Drawing.BLANK;
		for (int i = 0; i < Drawing.MAX_STROKES; i++)
			full = full.with(Stroke.complete(1, -2, 1 + i % 16, 16, DyeColor.RED));
		table.setInk(DyeColor.BLUE);
		Player player = makePlayer(helper);
		ItemStack drawing = hold(player, DrawingItem.withDrawing(full));
		use(helper, player, TABLE);
		assertEquals(drawing.getCount(), 1, "drawings left");
		assertEquals(table.getSheet(), null, "sheet");
		assertEquals(table.getInk(), DyeColor.BLUE, "ink");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void anIronIngotIsAWeight(GameTestHelper helper) {
		buildMachine(helper, 128, -256);
		arm(helper, WEST_ARM).setReach(5);
		Player player = makePlayer(helper);
		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				assertEquals(arm(helper, WEST_ARM).isWeighted(), false, "weight on a new arm");
				ItemStack ingots = hold(player, new ItemStack(Items.IRON_INGOT, 3));
				use(helper, player, WEST_ARM);
				use(helper, player, WEST_ARM);
				assertEquals(ingots.getCount(), 2, "ingots left after using them twice");
				assertEquals(arm(helper, WEST_ARM).isWeighted(), true, "weight after using an ingot");
			})
			.thenExecuteAfter(5, () -> {
				assertEquals(arm(helper, WEST_ARM).getSpeed(), 128f, "speed of an arm with a weight");
				assertEquals(arm(helper, WEST_ARM).getReach(), 5, "reach of an arm with a weight");
				hold(player, ItemStack.EMPTY);
				use(helper, player, WEST_ARM);
				assertEquals(arm(helper, WEST_ARM).isWeighted(), false, "weight after taking it off");
				assertEquals(player.getMainHandItem()
					.getItem(), Items.IRON_INGOT, "item that came off");
				assertEquals(player.getMainHandItem()
					.getCount(), 1, "ingots that came off");
				hold(player, ItemStack.EMPTY);
				use(helper, player, WEST_ARM);
				assertEquals(player.getMainHandItem()
					.isEmpty(), true, "empty hand without a weight");

				hold(player, new ItemStack(Items.IRON_INGOT));
				use(helper, player, WEST_ARM);
				helper.getLevel()
					.destroyBlock(helper.absolutePos(WEST_ARM), true);
			})
			.thenExecuteAfter(2, () -> {
				helper.assertItemEntityCountIs(Items.IRON_INGOT, WEST_ARM, 2, 1);
				helper.assertItemEntityCountIs(ModContent.DRAWING_ARM_ITEM.get(), WEST_ARM, 2, 1);
			})
			.thenSucceed();
	}

	/** Deployers use items like players do, so machines can make drawings on their own. */
	@GameTest(structure = EMPTY_ROOM, maxTicks = 300)
	public void deployersCanUseIt(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		BlockPos deployer = TABLE.above(2);
		helper.setBlock(deployer, AllBlocks.DEPLOYER.defaultBlockState()
			.setValue(DeployerBlock.FACING, Direction.DOWN)
			.setValue(DeployerBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		placeMotor(helper, deployer.west(), Direction.EAST, 128);
		Player player = makePlayer(helper);
		hold(player, new ItemStack(Items.PAPER, 4));
		helper.startSequence()
			.thenExecuteAfter(2, () -> {
				use(helper, player, deployer, Direction.DOWN);
				table.setInk(DyeColor.RED);
			})
			.thenWaitUntil(() -> assertEquals(table.getComparatorOutput(), 15, "comparator"))
			.thenWaitUntil(() -> assertEquals(table.getSheet(), Drawing.BLANK, "sheet after the deployer swapped it"))
			.thenSucceed();
	}

	// Machines that put things in and take them out

	/** Everything comes from one hopper, and the drawings end up in the one below the table. */
	@GameTest(structure = EMPTY_ROOM, maxTicks = 600)
	public void hoppersMakeDrawingsOnTheirOwn(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		helper.setBlock(TABLE.above(), Blocks.HOPPER);
		helper.setBlock(TABLE.below(), Blocks.HOPPER);
		Container supply = blockEntity(helper, TABLE.above(), HopperBlockEntity.class);
		Container drawings = blockEntity(helper, TABLE.below(), HopperBlockEntity.class);
		supply.setItem(0, new ItemStack(Items.PAPER, 2));
		supply.setItem(1, dye(DyeColor.RED, 1));
		supply.setItem(2, dye(DyeColor.BLUE, 1));
		helper.startSequence()
			.thenWaitUntil(() -> assertEquals(countDrawings(drawings), 2, "drawings in the hopper"))
			.thenExecute(() -> {
				assertEquals(DrawingItem.getDrawing(drawings.getItem(0)),
					Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.RED)), "first drawing");
				assertEquals(DrawingItem.getDrawing(drawings.getItem(1)),
					Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.BLUE)), "second drawing");
				assertEquals(supply.isEmpty(), true, "empty supply");
				assertEquals(table.getSheet(), null, "sheet");
				assertEquals(table.getInk(), null, "ink");
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 600)
	public void beltsBringPaperAndFunnelsTakeDrawings(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		BlockPos start = TABLE.north(3);
		for (BlockPos end : List.of(start, TABLE.north()))
			helper.setBlock(end, AllBlocks.SHAFT.defaultBlockState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(start), helper.absolutePos(TABLE.north()));
		placeMotor(helper, start.west(), Direction.EAST, 64);
		helper.setBlock(TABLE.south(), AllBlocks.ANDESITE_FUNNEL.defaultBlockState()
			.setValue(FunnelBlock.FACING, Direction.SOUTH)
			.setValue(FunnelBlock.EXTRACTING, true));
		helper.startSequence()
			.thenWaitUntil(() -> putOnBelt(helper, start, new ItemStack(Items.PAPER)))
			.thenWaitUntil(() -> assertEquals(table.getSheet(), Drawing.BLANK, "paper from the belt"))
			.thenWaitUntil(() -> putOnBelt(helper, start, dye(DyeColor.RED, 1)))
			.thenWaitUntil(() -> assertDropped(helper, Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.RED)), TABLE))
			.thenExecute(() -> assertEquals(table.getSheet(), null, "sheet after the funnel took it"))
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void machinesOnlyDoWhatMakesSense(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 0, 0);
		WorldlyContainer inventory = table.getInventory();
		ItemStack paper = new ItemStack(Items.PAPER);
		ItemStack drawing = DrawingItem.example();
		ItemStack red = dye(DyeColor.RED, 1);
		assertEquals(accepts(inventory, new ItemStack(Items.STICK)), false, "takes a stick");
		assertEquals(accepts(inventory, paper), true, "takes paper");
		assertEquals(accepts(inventory, red), true, "takes dye before there is paper");
		assertEquals(accepts(inventory, drawing), false, "takes a drawing without dye for it");

		table.setSheet(Drawing.BLANK);
		assertEquals(accepts(inventory, paper), false, "takes a second sheet");
		assertEquals(accepts(inventory, red), true, "takes dye for blank paper");
		assertEquals(gives(inventory), false, "gives blank paper back");

		table.setSheet(DrawingItem.getDrawing(drawing));
		assertEquals(accepts(inventory, red), false, "takes dye for a finished drawing");
		assertEquals(gives(inventory), true, "gives a finished drawing");

		table.setInk(DyeColor.RED);
		assertEquals(gives(inventory), false, "gives a drawing that is about to get a line");
		assertEquals(accepts(inventory, red), false, "takes a second dye");
		table.setSheet(null);
		assertEquals(accepts(inventory, drawing), true, "takes a drawing if there is dye for it");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void machinesLeaveAnUnfinishedLineAlone(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		load(table, DyeColor.RED);
		helper.startSequence()
			.thenExecuteAfter(30, () -> {
				assertEquals(table.isDrawing(), true, "drawing");
				assertEquals(gives(table.getInventory()), false, "gives an unfinished drawing");
				assertEquals(accepts(table.getInventory(), dye(DyeColor.BLUE, 1)), false, "takes dye while it draws");
				assertEquals(table.getInventory()
					.getItem(1)
					.isEmpty(), true, "dye that is in use is gone");
			})
			.thenSucceed();
	}

	// Display Links

	@GameTest(structure = EMPTY_ROOM, maxTicks = 400)
	public void displayLinksTellWhatTheTableDoes(GameTestHelper helper) {
		HarmonographBlockEntity table = buildMachine(helper, 128, -256);
		arm(helper, WEST_ARM).setReach(5);
		FlapDisplayBlockEntity progress = placeDisplayLink(helper, Direction.SOUTH, ModContent.PROGRESS_SOURCE.get());
		FlapDisplayBlockEntity ratio = placeDisplayLink(helper, Direction.NORTH, ModContent.RATIO_SOURCE.get());
		FlapDisplayBlockEntity pattern = placeDisplayLink(helper, Direction.UP, ModContent.PATTERN_SOURCE.get());
		helper.startSequence()
			.thenWaitUntil(() -> {
				assertEquals(firstLine(progress), "0%", "progress without paper");
				assertEquals(firstLine(ratio), "2 : -1", "speed ratio on the board");
				assertEquals(firstLine(pattern), HarmonographInfo.pattern(table)
					.getString(), "pattern on the board");
			})
			.thenExecute(() -> load(table, DyeColor.RED))
			.thenWaitUntil(() -> {
				int percent = Integer.parseInt(firstLine(progress).replace("%", ""));
				assertEquals(percent > 10 && percent < 100, true, "progress halfway, with " + percent + "%");
			})
			// Not a second later: the table says so itself.
			.thenWaitUntil(() -> assertEquals(table.getComparatorOutput(), 15, "comparator"))
			.thenExecuteAfter(1, () -> {
				assertEquals(firstLine(progress), "100%", "progress of a finished drawing");
				// What the player chooses on the link's screen.
				blockEntity(helper, TABLE.south(), DisplayLinkBlockEntity.class).getSourceConfig()
					.putInt("Mode", 1);
				setMotor(helper, WEST_ARM, 0);
			})
			.thenWaitUntil(() -> {
				assertEquals(firstLine(progress).matches("\u2588+"), true, "a full progress bar");
				assertEquals(firstLine(ratio), "", "speed ratio while an arm stands still");
				assertEquals(firstLine(pattern), "", "pattern while an arm stands still");
			})
			.thenSucceed();
	}

	// Schematics and contraptions

	/** What trains and other contraptions do with a block when they stop in another direction. */
	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void turnsWithAContraption(GameTestHelper helper) {
		for (Rotation rotation : Rotation.values()) {
			StructureTransform transform =
				new StructureTransform(BlockPos.ZERO, Direction.Axis.Y, rotation, Mirror.NONE);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				assertEquals(transform.apply(ModContent.DRAWING_ARM.get()
					.defaultBlockState()
					.setValue(DrawingArmBlock.FACING, side))
					.getValue(DrawingArmBlock.FACING), rotation.rotate(side), "arm after " + rotation);
				assertEquals(transform.apply(ModContent.DRAWING.get()
					.defaultBlockState()
					.setValue(DrawingBlock.FACING, side))
					.getValue(DrawingBlock.FACING), rotation.rotate(side), "drawing after " + rotation);
			}
		}
		helper.succeed();
	}

	/** Like ladders and torches, drawings go along with the block they hang on, without super glue. */
	@GameTest(structure = EMPTY_ROOM, maxTicks = 300)
	public void contraptionsTakeDrawingsAlong(GameTestHelper helper) {
		BlockPos wall = TABLE.above();
		helper.setBlock(TABLE, AllBlocks.MECHANICAL_BEARING.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
		helper.setBlock(wall, Blocks.STONE);
		Player player = makePlayer(helper);
		List<Direction> sides = List.of(Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
		for (Direction side : sides) {
			helper.placeAt(player, hold(player, DrawingItem.example()), wall, side);
			DrawingBlockEntity picture = blockEntity(helper, wall.relative(side), DrawingBlockEntity.class);
			picture.setSize(3);
			picture.setGlowing(true);
			picture.setFrame(Frame.BRASS);
		}
		placeMotor(helper, TABLE.below(), Direction.UP, 32);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.AIR, wall))
			.thenExecuteAfter(5, () -> {
				for (Direction side : sides)
					helper.assertBlockPresent(Blocks.AIR, wall.relative(side));
				helper.assertItemEntityCountIs(ModContent.DRAWING_ITEM.get(), wall, 4, 0);
				blockEntity(helper, TABLE.below(), CreativeMotorBlockEntity.class).generatedSpeed.setValue(0);
			})
			// It stops, and puts everything back in another direction.
			.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.STONE, wall))
			.thenExecuteAfter(2, () -> {
				helper.assertItemEntityCountIs(ModContent.DRAWING_ITEM.get(), wall, 4, 0);
				for (Direction side : sides) {
					BlockPos pos = wall.relative(side);
					helper.assertBlockProperty(pos, DrawingBlock.FACING, side);
					DrawingBlockEntity picture = blockEntity(helper, pos, DrawingBlockEntity.class);
					assertEquals(picture.getDrawing(), DrawingItem.getDrawing(DrawingItem.example()), "drawing at " + side);
					assertEquals(picture.getSize(), 3, "size at " + side);
					assertEquals(picture.isGlowing(), true, "glowing at " + side);
					assertEquals(picture.getFrame(), Frame.BRASS, "frame at " + side);
				}
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void turnsWithAStructure(GameTestHelper helper) {
		for (Direction side : List.of(Direction.WEST, Direction.NORTH))
			placeArm(helper, TABLE.relative(side), side.getOpposite());
		helper.setBlock(TABLE, ModContent.HARMONOGRAPH.get());
		BlockPos wall = TABLE.above(2);
		helper.setBlock(wall, Blocks.STONE);
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), wall, Direction.NORTH);

		Drawing drawing = DrawingItem.getDrawing(DrawingItem.example());
		StructureTemplate structure = new StructureTemplate();
		structure.fillFromWorld(helper.getLevel(), helper.absolutePos(TABLE.offset(-1, 0, -1)), new Vec3i(3, 3, 3), false,
			List.of());
		for (Mirror mirror : Mirror.values())
			for (Rotation rotation : Rotation.values()) {
				String how = " after " + mirror + " and " + rotation;
				for (BlockPos pos : BlockPos.betweenClosed(TABLE.offset(-1, 0, -1), TABLE.offset(1, 2, 1)))
					helper.setBlock(pos, Blocks.AIR);
				StructurePlaceSettings settings = new StructurePlaceSettings().setMirror(mirror)
					.setRotation(rotation);
				// The table stays where it is, and everything else turns around it.
				BlockPos corner = helper.absolutePos(TABLE)
					.subtract(StructureTemplate.calculateRelativePosition(settings, new BlockPos(1, 0, 1)));
				structure.placeInWorld(helper.getLevel(), corner, corner, settings, helper.getLevel()
					.getRandom(), 2);
				assertEquals(blockEntity(helper, TABLE, HarmonographBlockEntity.class).getArms()
					.size(), 2, "arms" + how);
				Direction front = rotation.rotate(mirror.mirror(Direction.NORTH));
				BlockPos picture = wall.relative(front);
				helper.assertBlockProperty(picture, DrawingBlock.FACING, front);
				assertEquals(blockEntity(helper, picture, DrawingBlockEntity.class).getDrawing(), drawing, "drawing" + how);
			}
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void schematicsKeepWhatIsOnADrawing(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.STONE);
		BlockPos original = TABLE.north();
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), TABLE, Direction.NORTH);
		DrawingBlockEntity picture = blockEntity(helper, original, DrawingBlockEntity.class);
		picture.setSize(3);

		// The Schematicannon has to use up the same drawing, and no other one.
		var needed = ItemRequirement.of(picture.getBlockState(), picture)
			.getRequiredItems();
		assertEquals(needed.size(), 1, "kinds of items for a drawing");
		assertEquals(needed.get(0)
			.matches(DrawingItem.example()), true, "the same drawing is enough");
		assertEquals(needed.get(0)
			.matches(DrawingItem.withDrawing(Drawing.BLANK)), false, "a blank drawing is enough");

		// With an item, like the Schematicannon does it, and without one, like in creative mode.
		for (ItemStack item : new ItemStack[] { needed.get(0).stack, null }) {
			BlockPos copy = TABLE.above(3)
				.north();
			helper.setBlock(copy, Blocks.AIR);
			helper.setBlock(TABLE.above(3), Blocks.STONE);
			BlockHelper.placeSchematicBlock(helper.getLevel(), picture.getBlockState(), helper.absolutePos(copy), item,
				BlockHelper.prepareBlockEntityData(helper.getLevel(), picture.getBlockState(), picture));
			DrawingBlockEntity copied = blockEntity(helper, copy, DrawingBlockEntity.class);
			assertEquals(copied.getDrawing(), picture.getDrawing(), "drawing from a schematic");
			assertEquals(copied.getSize(), 3, "size from a schematic");
		}
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void schematicsNeedTheWeight(GameTestHelper helper) {
		buildMachine(helper, 0, 0);
		var plain = ItemRequirement.of(arm(helper, WEST_ARM).getBlockState(), arm(helper, WEST_ARM))
			.getRequiredItems();
		assertEquals(plain.size(), 1, "kinds of items for an arm");
		assertEquals(plain.get(0).stack.getItem(), ModContent.DRAWING_ARM_ITEM.get(), "item for an arm");
		helper.setBlock(WEST_ARM, helper.getBlockState(WEST_ARM)
			.setValue(DrawingArmBlock.WEIGHTED, true));
		var needed = ItemRequirement.of(arm(helper, WEST_ARM).getBlockState(), arm(helper, WEST_ARM))
			.getRequiredItems();
		assertEquals(needed.size(), 2, "kinds of items for an arm with a weight");
		assertEquals(needed.get(0).stack.getItem(), ModContent.DRAWING_ARM_ITEM.get(), "first item");
		assertEquals(needed.get(1).stack.getItem(), Items.IRON_INGOT, "second item");
		assertEquals(needed.get(1).stack.getCount(), 1, "ingots");
		helper.succeed();
	}

	// Drawings on walls

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void hangsOnAWallAndKeepsTheDrawing(GameTestHelper helper) {
		Drawing drawing = DrawingItem.getDrawing(DrawingItem.example());
		helper.setBlock(TABLE, Blocks.STONE);
		BlockPos picture = TABLE.north();
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), TABLE, Direction.NORTH);
		helper.assertBlockProperty(picture, DrawingBlock.FACING, Direction.NORTH);
		assertEquals(blockEntity(helper, picture, DrawingBlockEntity.class).getDrawing(), drawing, "drawing on the wall");

		helper.setBlock(TABLE, Blocks.AIR);
		helper.startSequence()
			.thenExecuteAfter(2, () -> {
				helper.assertBlockPresent(Blocks.AIR, picture);
				assertDropped(helper, drawing, picture);
			})
			.thenSucceed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void needsAWall(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.OAK_FENCE);
		Player player = makePlayer(helper);
		ItemStack stack = hold(player, DrawingItem.example());
		helper.placeAt(player, stack, TABLE, Direction.NORTH);
		helper.assertBlockPresent(Blocks.AIR, TABLE.north());
		assertEquals(stack.getCount(), 1, "drawings left");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void glowInkMakesADrawingGlow(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.STONE);
		BlockPos pos = TABLE.north();
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), TABLE, Direction.NORTH);
		DrawingBlockEntity picture = blockEntity(helper, pos, DrawingBlockEntity.class);
		Drawing drawing = picture.getDrawing();
		assertEquals(picture.isGlowing(), false, "glowing without glow ink");

		ItemStack ink = hold(player, new ItemStack(Items.INK_SAC, 2));
		use(helper, player, pos, Direction.NORTH);
		assertEquals(ink.getCount(), 2, "ink sacs left if it doesn't glow");

		ItemStack glowInk = hold(player, new ItemStack(Items.GLOW_INK_SAC, 3));
		use(helper, player, pos, Direction.NORTH);
		use(helper, player, pos, Direction.NORTH);
		assertEquals(glowInk.getCount(), 2, "glow ink sacs left after using it twice");
		assertEquals(picture.isGlowing(), true, "glowing with glow ink");
		assertEquals(picture.getDrawing(), drawing, "drawing with glow ink");
		DrawingBlockEntity loaded = (DrawingBlockEntity) saveAndLoad(picture);
		assertEquals(loaded.isGlowing(), true, "glowing after loading");
		assertEquals(loaded.getDrawing(), drawing, "drawing after loading");

		hold(player, ink);
		use(helper, player, pos, Direction.NORTH);
		assertEquals(ink.getCount(), 1, "ink sacs left after using one");
		assertEquals(picture.isGlowing(), false, "glowing after an ink sac");
		helper.succeed();
	}

	/** Nobody gets glow ink for free. */
	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void schematicsNeedGlowInkForADrawingThatGlows(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.STONE);
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), TABLE, Direction.NORTH);
		DrawingBlockEntity picture = blockEntity(helper, TABLE.north(), DrawingBlockEntity.class);
		picture.setGlowing(true);
		var needed = ItemRequirement.of(picture.getBlockState(), picture)
			.getRequiredItems();
		assertEquals(needed.size(), 2, "kinds of items for a drawing that glows");
		assertEquals(needed.get(0)
			.matches(DrawingItem.example()), true, "the drawing comes first");
		assertEquals(needed.get(1).stack.getItem(), Items.GLOW_INK_SAC, "second item");
		assertEquals(needed.get(1).stack.getCount(), 1, "glow ink sacs");

		BlockPos copy = TABLE.above(3)
			.north();
		helper.setBlock(TABLE.above(3), Blocks.STONE);
		BlockHelper.placeSchematicBlock(helper.getLevel(), picture.getBlockState(), helper.absolutePos(copy),
			needed.get(0).stack,
			BlockHelper.prepareBlockEntityData(helper.getLevel(), picture.getBlockState(), picture));
		DrawingBlockEntity copied = blockEntity(helper, copy, DrawingBlockEntity.class);
		assertEquals(copied.isGlowing(), true, "glowing from a schematic");
		assertEquals(copied.getDrawing(), picture.getDrawing(), "drawing from a schematic");
		helper.succeed();
	}

	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void framesGoAroundADrawing(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.STONE);
		BlockPos pos = TABLE.north();
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), TABLE, Direction.NORTH);
		DrawingBlockEntity picture = blockEntity(helper, pos, DrawingBlockEntity.class);
		Drawing drawing = picture.getDrawing();
		assertEquals(picture.getFrame(), null, "frame of a new drawing");

		ItemStack sticks = hold(player, new ItemStack(Items.STICK, 3));
		use(helper, player, pos, Direction.NORTH);
		use(helper, player, pos, Direction.NORTH);
		assertEquals(sticks.getCount(), 2, "sticks left after using them twice");
		assertEquals(picture.getFrame(), Frame.WOOD, "frame after using a stick");

		ItemStack brass = hold(player, new ItemStack(FrameItems.of(Frame.BRASS), 2));
		use(helper, player, pos, Direction.NORTH);
		assertEquals(brass.getCount(), 1, "brass sheets left");
		assertEquals(picture.getFrame(), Frame.BRASS, "frame after using a brass sheet");
		assertEquals(player.getInventory()
			.countItem(Items.STICK), 1, "sticks that came back");
		assertEquals(picture.getDrawing(), drawing, "drawing in a frame");
		DrawingBlockEntity loaded = (DrawingBlockEntity) saveAndLoad(picture);
		assertEquals(loaded.getFrame(), Frame.BRASS, "frame after loading");
		assertEquals(loaded.getDrawing(), drawing, "drawing after loading");

		helper.setBlock(TABLE, Blocks.AIR);
		helper.startSequence()
			.thenExecuteAfter(2, () -> {
				assertDropped(helper, drawing, pos);
				helper.assertItemEntityCountIs(FrameItems.of(Frame.BRASS), pos, 3, 1);
				helper.assertItemEntityCountIs(Items.STICK, pos, 3, 0);
			})
			.thenSucceed();
	}

	/** Nobody gets a frame for free. */
	@GameTest(structure = EMPTY_ROOM, maxTicks = 100)
	public void schematicsNeedTheFrame(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.STONE);
		Player player = makePlayer(helper);
		helper.placeAt(player, hold(player, DrawingItem.example()), TABLE, Direction.NORTH);
		DrawingBlockEntity picture = blockEntity(helper, TABLE.north(), DrawingBlockEntity.class);
		picture.setGlowing(true);
		for (Frame frame : Frame.values()) {
			picture.setFrame(frame);
			var needed = ItemRequirement.of(picture.getBlockState(), picture)
				.getRequiredItems();
			assertEquals(needed.size(), 3, "kinds of items for a drawing that glows in a frame");
			assertEquals(needed.get(2).stack.getItem(), FrameItems.of(frame), "item for the frame");
			assertEquals(needed.get(2).stack.getCount(), 1, "items for the frame");

			BlockPos copy = TABLE.above(3)
				.north();
			helper.setBlock(copy, Blocks.AIR);
			helper.setBlock(TABLE.above(3), Blocks.STONE);
			BlockHelper.placeSchematicBlock(helper.getLevel(), picture.getBlockState(), helper.absolutePos(copy),
				needed.get(0).stack,
				BlockHelper.prepareBlockEntityData(helper.getLevel(), picture.getBlockState(), picture));
			assertEquals(blockEntity(helper, copy, DrawingBlockEntity.class).getFrame(), frame, "frame from a schematic");
		}
		helper.succeed();
	}

	// Helpers

	/** On a side of the table, or on top of it. It writes on a Display Board next to it. */
	private static FlapDisplayBlockEntity placeDisplayLink(GameTestHelper helper, Direction side, DisplaySource source) {
		BlockPos link = TABLE.relative(side);
		BlockPos board = link.relative(side);
		helper.setBlock(board, AllBlocks.DISPLAY_BOARD.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		// A board only shows something while a cogwheel turns it.
		helper.setBlock(board.west(), AllBlocks.COGWHEEL.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
		placeMotor(helper, board.west()
			.south(), Direction.NORTH, 64);
		helper.setBlock(link, AllBlocks.DISPLAY_LINK.defaultBlockState()
			.setValue(DisplayLinkBlock.FACING, side));
		DisplayLinkBlockEntity entity = blockEntity(helper, link, DisplayLinkBlockEntity.class);
		entity.target(helper.absolutePos(board));
		entity.activeSource = source;
		return blockEntity(helper, board, FlapDisplayBlockEntity.class);
	}

	private static String firstLine(FlapDisplayBlockEntity board) {
		StringBuilder text = new StringBuilder();
		for (FlapDisplaySection section : board.getLines()
			.get(0)
			.getSections())
			// There is no text at all until a link writes something.
			if (section.getText() != null)
				text.append(section.getText()
					.getString());
		return text.toString()
			.trim();
	}

	/** A table with arms at the west and east side, and a motor below each arm. */
	private static HarmonographBlockEntity buildMachine(GameTestHelper helper, int westRpm, int eastRpm) {
		helper.setBlock(TABLE, ModContent.HARMONOGRAPH.get());
		placeArm(helper, WEST_ARM, Direction.EAST);
		placeArm(helper, EAST_ARM, Direction.WEST);
		placeMotor(helper, WEST_ARM.below(), Direction.UP, westRpm);
		placeMotor(helper, EAST_ARM.below(), Direction.UP, eastRpm);
		return blockEntity(helper, TABLE, HarmonographBlockEntity.class);
	}

	private static void placeArm(GameTestHelper helper, BlockPos pos, Direction facing) {
		helper.setBlock(pos, ModContent.DRAWING_ARM.get()
			.defaultBlockState()
			.setValue(DrawingArmBlock.FACING, facing));
	}

	private static void placeMotor(GameTestHelper helper, BlockPos pos, Direction facing, int rpm) {
		helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
			.setValue(CreativeMotorBlock.FACING, facing));
		blockEntity(helper, pos, CreativeMotorBlockEntity.class).generatedSpeed.setValue(rpm);
	}

	private static void setMotor(GameTestHelper helper, BlockPos arm, int rpm) {
		blockEntity(helper, arm.below(), CreativeMotorBlockEntity.class).generatedSpeed.setValue(rpm);
	}

	private static void load(HarmonographBlockEntity table, DyeColor ink) {
		table.setSheet(Drawing.BLANK);
		table.setInk(ink);
	}

	private static BlockEntity saveAndLoad(BlockEntity blockEntity) {
		HolderLookup.Provider registries = blockEntity.getLevel()
			.registryAccess();
		BlockEntity loaded = BlockEntity.loadStatic(blockEntity.getBlockPos(), blockEntity.getBlockState(),
			blockEntity.saveWithFullMetadata(registries), registries);
		loaded.setLevel(blockEntity.getLevel());
		return loaded;
	}

	private static ItemStack dye(DyeColor color, int count) {
		return VersionDifferences.dye(color)
			.copyWithCount(count);
	}

	private static int countDrawings(Container container) {
		int count = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++)
			if (container.getItem(slot)
				.is(ModContent.DRAWING_ITEM.get()))
				count += container.getItem(slot)
					.getCount();
		return count;
	}

	/** Whether a machine at any side can put this in. */
	private static boolean accepts(WorldlyContainer container, ItemStack stack) {
		for (Direction side : Direction.values())
			for (int slot : container.getSlotsForFace(side))
				if (container.canPlaceItem(slot, stack) && container.canPlaceItemThroughFace(slot, stack, side))
					return true;
		return false;
	}

	/** Whether a machine at any side can take something. */
	private static boolean gives(WorldlyContainer container) {
		for (Direction side : Direction.values())
			for (int slot : container.getSlotsForFace(side))
				if (container.canTakeItemThroughFace(slot, container.getItem(slot), side))
					return true;
		return false;
	}

	private static void putOnBelt(GameTestHelper helper, BlockPos pos, ItemStack stack) {
		ItemStack rest = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(pos), DirectBeltInputBehaviour.TYPE)
			.handleInsertion(stack, Direction.SOUTH, false);
		assertEquals(rest.isEmpty(), true, "room on the belt");
	}

	private static Player makePlayer(GameTestHelper helper) {
		return helper.makeMockPlayer(GameType.SURVIVAL);
	}

	private static ItemStack hold(Player player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return stack;
	}

	private static void use(GameTestHelper helper, Player player, BlockPos pos) {
		use(helper, player, pos, Direction.UP);
	}

	private static void use(GameTestHelper helper, Player player, BlockPos pos, Direction side) {
		BlockPos absolute = helper.absolutePos(pos);
		helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute)
			.relative(side, 0.5), side, absolute, false));
	}

	private static DrawingArmBlockEntity arm(GameTestHelper helper, BlockPos pos) {
		return blockEntity(helper, pos, DrawingArmBlockEntity.class);
	}

	private static <T extends BlockEntity> T blockEntity(GameTestHelper helper, BlockPos pos, Class<T> type) {
		return type.cast(helper.getLevel()
			.getBlockEntity(helper.absolutePos(pos)));
	}

	private static void assertDropped(GameTestHelper helper, Drawing drawing, BlockPos pos) {
		List<ItemEntity> items = helper.getLevel()
			.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(3),
				item -> item.getItem()
					.is(ModContent.DRAWING_ITEM.get()));
		assertEquals(items.size(), 1, "dropped drawings");
		assertEquals(DrawingItem.getDrawing(items.get(0)
			.getItem()), drawing, "drawing on the dropped item");
	}

	private static void assertEquals(Object actual, Object expected, String what) {
		if (!Objects.equals(actual, expected))
			throw failure("Expected " + what + " to be " + expected + ", but it is " + actual);
	}

	private static void assertClose(double actual, double expected, String what) {
		if (Math.abs(actual - expected) > 0.001)
			throw failure("Expected " + what + " to be " + expected + ", but it is " + actual);
	}

	/** The game only waits for a test to go right if it gets this kind of exception. */
	private static GameTestAssertException failure(String message) {
		return new GameTestAssertException(Component.literal(message), 0);
	}
}
