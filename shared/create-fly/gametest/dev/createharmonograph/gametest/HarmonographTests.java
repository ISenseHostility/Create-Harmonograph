package dev.createharmonograph.gametest;

import java.util.List;
import java.util.Objects;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlock;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlock;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.ModContent;
import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Ratio;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.picture.DrawingBlock;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import dev.createharmonograph.version.VersionDifferences;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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

	// Helpers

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
