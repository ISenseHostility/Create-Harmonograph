package dev.createharmonograph.clienttest;

import java.util.List;
import java.util.Objects;

import dev.createharmonograph.ModContent;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import dev.createharmonograph.picture.Frame;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * Plays the real game: it builds a workshop, uses it like a player would, and takes screenshots. The steps are in order, and
 * run next to the game on a thread of their own. {@link Game} has everything that waits for the game.
 */
public final class ClientTest {

	/** The first block above the grass. */
	private static final int FLOOR = -60;
	private static final BlockPos SLOW_TABLE = new BlockPos(0, FLOOR + 1, 0);
	private static final BlockPos CORNER_TABLE = new BlockPos(8, FLOOR + 1, 0);
	private static final BlockPos WAITING_TABLE = new BlockPos(16, FLOOR + 1, 0);
	private static final BlockPos FAST_TABLE = new BlockPos(24, FLOOR + 1, 0);

	private final Game game = new Game();

	/** Every loader calls this once, when the game starts. */
	public static void start() {
		Thread thread = new Thread(() -> new ClientTest().run(), "client test");
		thread.setDaemon(true);
		thread.start();
	}

	private void run() {
		try {
			game.openNewWorld();
			game.command("time set noon");
			game.command("gamemode creative @a");
			game.fly();
			buildWorkshop();
			useTheTables();
			lookAtTheTables();
			finishADrawing();
			useHoppers();
			lookAtTheDrawings();
			changeNumbers();
			useFrames();
			useGlowInk();
			rideAContraption();
			useWeights();
			useADisplayLink();
			lookAtTheItems();
			ponder();
		} catch (Throwable error) {
			game.fail(error);
		}
		game.finish();
	}

	// The workshop

	private void buildWorkshop() {
		// Even ground, without grass that is in the way of the pictures.
		game.command("fill -10 %d -10 45 %d 25 minecraft:smooth_stone".formatted(FLOOR - 1, FLOOR - 1));
		machine(SLOW_TABLE, 16, -32, Direction.WEST, Direction.EAST);
		machine(CORNER_TABLE, 16, -48, Direction.WEST, Direction.SOUTH);
		machine(WAITING_TABLE, 16, -32, Direction.WEST, Direction.EAST);
		machine(FAST_TABLE, 128, -256, Direction.WEST, Direction.EAST);

		// A wall with every size, and a floor and a ceiling with a few.
		game.command("fill -6 %d 20 42 %d 20 minecraft:stripped_spruce_wood".formatted(FLOOR, FLOOR + 9));
		int x = 41;
		for (int size = 8; size >= 1; size--) {
			// On this wall, larger drawings reach to the west.
			int before = (size - 1) / 2;
			drawing(new BlockPos(x - before, FLOOR + 1 + before, 19), Direction.NORTH, size);
			x -= size + 1;
		}
		game.command("fill -9 %d 8 -5 %d 12 minecraft:stripped_spruce_wood".formatted(FLOOR + 5, FLOOR + 5));
		drawing(new BlockPos(-7, FLOOR + 4, 10), Direction.DOWN, 3);
		drawing(new BlockPos(-7, FLOOR, 10), Direction.UP, 3);
		game.waitFor("the drawings are there", 60, () -> game.onClient(() -> picture(8) != null && picture(8).getSize() == 8
			&& picture(1) != null));
	}

	/** The arms go at two sides of the table, and get a motor each. */
	private void machine(BlockPos table, int rpmA, int rpmB, Direction sideA, Direction sideB) {
		game.command("setblock %s create_harmonograph:harmonograph".formatted(text(table)));
		arm(table, sideA, rpmA);
		arm(table, sideB, rpmB);
	}

	private void arm(BlockPos table, Direction side, int rpm) {
		BlockPos arm = table.relative(side);
		game.command("setblock %s create:creative_motor[facing=up]{ScrollValue:%d}".formatted(text(arm.below()), rpm));
		game.command("setblock %s create_harmonograph:drawing_arm[facing=%s]".formatted(text(arm), side.getOpposite()
			.getName()));
	}

	private void drawing(BlockPos pos, Direction facing, int size) {
		game.command(("setblock %s create_harmonograph:drawing[facing=%s]{ScrollValue:%d,Drawing:["
			+ "{turns_a:%d,turns_b:%d,reach_a:16,reach_b:16,color:\"%s\",steps:%d},"
			+ "{turns_a:1,turns_b:-3,reach_a:6,reach_b:9,color:\"%s\",steps:192}]}").formatted(text(pos), facing.getName(),
				size, size, -size - 1, DyeColor.byId(size + 6)
					.getName(),
				64 * (size + 1), DyeColor.byId(size)
					.getName()));
	}

	private static String text(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}

	/** The drawing of this size on the wall, on the player's side. */
	private DrawingBlockEntity picture(int size) {
		return game.clientBlockEntity(picturePos(size), DrawingBlockEntity.class);
	}

	private static BlockPos picturePos(int size) {
		int x = 41;
		for (int larger = 8; larger > size; larger--)
			x -= larger + 1;
		int before = (size - 1) / 2;
		return new BlockPos(x - before, FLOOR + 1 + before, 19);
	}

	// Tables

	private void useTheTables() {
		for (BlockPos table : List.of(SLOW_TABLE, CORNER_TABLE, WAITING_TABLE)) {
			game.look(table.getX() + 0.5, FLOOR + 3, -2, table.getX() + 0.5, FLOOR + 1.8, 0.5);
			game.hold("minecraft:paper");
			game.use(table, Direction.UP);
		}
		game.check("paper goes on the table", () -> game.onServer(() -> Drawing.BLANK.equals(serverTable(WAITING_TABLE)
			.getSheet())));
		game.look(CORNER_TABLE.getX() + 0.5, FLOOR + 3, -2, CORNER_TABLE.getX() + 0.5, FLOOR + 1.8, 0.5);
		game.hold("minecraft:blue_dye");
		game.use(CORNER_TABLE, Direction.UP);
		game.look(0.5, FLOOR + 3, -2, 0.5, FLOOR + 1.8, 0.5);
		game.hold("minecraft:red_dye");
		game.use(SLOW_TABLE, Direction.UP);
		game.check("dye makes it draw", () -> game.onServer(() -> serverTable(SLOW_TABLE).isDrawing()));
		game.hold("minecraft:air");
	}

	private void lookAtTheTables() {
		game.waitFor("the pen is on its way", 60, () -> game.onServer(() -> serverTable(SLOW_TABLE).getProgress() > 0.2f));
		game.look(0.5, FLOOR + 4.5, 0.2, 0.5, FLOOR + 1.8, 0.5);
		game.screenshot("table-above");
		float onServer = game.onServer(() -> serverTable(SLOW_TABLE).getProgress());
		float onClient = game.onClient(() -> clientTable(SLOW_TABLE).getProgress());
		game.check("the player sees the pen where it is", () -> Math.abs(onServer - onClient) < 0.2f);
		game.look(1.8, FLOOR + 2.9, -2, 0.5, FLOOR + 1.6, 0.5);
		game.screenshot("table-side");
		game.look(CORNER_TABLE.getX() + 0.5, FLOOR + 4.5, 0.2, CORNER_TABLE.getX() + 0.5, FLOOR + 1.8, 0.5);
		game.screenshot("corner-above");
		game.look(CORNER_TABLE.getX() + 2, FLOOR + 3.4, -1.6, CORNER_TABLE.getX() + 0.5, FLOOR + 1.6, 0.5);
		game.screenshot("corner-side");
		game.look(WAITING_TABLE.getX() + 1.8, FLOOR + 3.4, -2, WAITING_TABLE.getX() + 0.5, FLOOR + 1.6, 0.5);
		game.screenshot("waiting");
		game.check("a table without dye waits", () -> game.onServer(() -> !serverTable(WAITING_TABLE).isDrawing()));

		game.command("item replace entity @a armor.head with create:goggles");
		game.look(WAITING_TABLE.getX() + 0.5, FLOOR + 3, -1.5, WAITING_TABLE.getX() + 0.5, FLOOR + 1.75, 0.5);
		game.screenshot("goggles-waiting");
		game.look(0.5, FLOOR + 3, -1.5, 0.5, FLOOR + 1.75, 0.5);
		game.screenshot("goggles-drawing");
		game.command("item replace entity @a armor.head with minecraft:air");
	}

	/** From blank paper to a drawing on a wall, all by hand. */
	private void finishADrawing() {
		game.look(FAST_TABLE.getX() + 0.5, FLOOR + 3, -2, FAST_TABLE.getX() + 0.5, FLOOR + 1.8, 0.5);
		game.hold("minecraft:paper");
		game.use(FAST_TABLE, Direction.UP);
		game.hold("minecraft:green_dye");
		game.use(FAST_TABLE, Direction.UP);
		game.waitFor("the drawing is done", 60, () -> game.onServer(() -> serverTable(FAST_TABLE).getComparatorOutput() == 15));
		// The arm at the east is the first one.
		Drawing expected = Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.GREEN));
		game.check("it draws the right line", () -> game.onServer(() -> expected.equals(serverTable(FAST_TABLE).getSheet())));
		game.check("the player sees the same line", () -> game.onClient(() -> expected.equals(clientTable(FAST_TABLE)
			.getSheet())));
		game.screenshot("finished");

		game.hold("minecraft:air");
		game.use(FAST_TABLE, Direction.UP);
		game.check("an empty hand takes the drawing", () -> game.onServer(() -> expected.equals(DrawingItem.getDrawing(game
			.serverPlayer()
			.getMainHandItem()))));
		game.screenshot("in-hand");

		BlockPos wall = new BlockPos(-4, FLOOR + 1, 20);
		game.look(-3.5, FLOOR + 2, 17, -3.5, FLOOR + 1.5, 20);
		game.use(wall, Direction.NORTH);
		game.check("it hangs on a wall", () -> game.onClient(() -> {
			DrawingBlockEntity picture = game.clientBlockEntity(wall.north(), DrawingBlockEntity.class);
			return picture != null && expected.equals(picture.getDrawing());
		}));
		game.screenshot("hung-by-hand");
		game.hold("minecraft:air");
	}

	/** A hopper brings everything, and another one takes the drawing. */
	private void useHoppers() {
		BlockPos supply = FAST_TABLE.south();
		BlockPos drawings = FAST_TABLE.below();
		game.command("setblock %s minecraft:hopper".formatted(text(drawings)));
		game.command(("setblock %s minecraft:hopper[facing=north]{Items:[{Slot:0b,id:\"minecraft:paper\",Count:1b,count:1},"
			+ "{Slot:1b,id:\"minecraft:purple_dye\",Count:1b,count:1}]}").formatted(text(supply)));
		game.look(FAST_TABLE.getX() + 2, FLOOR + 3.6, 2.6, FAST_TABLE.getX() + 0.5, FLOOR + 1.6, 0.5);
		Drawing expected = Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.PURPLE));
		game.check("the player sees what hoppers put on the table", () -> game.onClient(() -> clientTable(FAST_TABLE)
			.isDrawing()));
		game.screenshot("hoppers");
		game.waitFor("the hopper takes the drawing", 60, () -> game.onServer(() -> expected.equals(DrawingItem
			.getDrawing(game.serverBlockEntity(drawings, HopperBlockEntity.class)
				.getItem(0)))));
		game.check("the player sees that the table is empty", () -> game.onClient(() -> clientTable(FAST_TABLE)
			.getSheet() == null));
	}

	private void lookAtTheDrawings() {
		game.look(20.5, FLOOR + 5, 1.5, 20.5, FLOOR + 4.5, 20);
		game.screenshot("wall");
		game.look(37.5, FLOOR + 4.5, 13, 37.5, FLOOR + 4.5, 20);
		game.screenshot("wall-large");
		game.look(6, FLOOR + 2.5, 14, 6, FLOOR + 2.5, 20);
		game.screenshot("wall-small");
		game.look(-4, FLOOR + 2.2, 7, -6.5, FLOOR + 0.5, 10.5);
		game.screenshot("floor");
		game.look(-4, FLOOR + 1.6, 7, -6.5, FLOOR + 4.8, 10.5);
		game.screenshot("ceiling");
	}

	// Value panels

	private void changeNumbers() {
		BlockPos arm = FAST_TABLE.west();
		game.look(arm.getX() - 1.5, FLOOR + 1.9, 0.5, arm.getX() + 0.06, FLOOR + 1.5, 0.5);
		game.screenshot("reach-panel");
		int reach = game.onServer(() -> game.serverBlockEntity(arm, DrawingArmBlockEntity.class)
			.getReach());
		game.useValuePanel("reach-values", -120);
		game.check("the value panel changes the reach", () -> game.onServer(() -> game
			.serverBlockEntity(arm, DrawingArmBlockEntity.class)
			.getReach() != reach));

		BlockPos picture = new BlockPos(-4, FLOOR + 1, 19);
		game.hold("create:wrench");
		game.look(-3.5, FLOOR + 1.9, 17.6, -3.5, FLOOR + 1.5, 19.95);
		game.screenshot("size-panel");
		game.useValuePanel("size-values", 60);
		game.check("the value panel changes the size", () -> game.onServer(() -> game
			.serverBlockEntity(picture, DrawingBlockEntity.class)
			.getSize() > 1));
		game.screenshot("size-after");
		game.hold("minecraft:air");
	}

	// Frames

	private void useFrames() {
		BlockPos hung = new BlockPos(-4, FLOOR + 1, 19);
		game.look(-3.5, FLOOR + 1.9, 16.5, -3.5, FLOOR + 1.5, 20);
		for (Frame frame : Frame.values()) {
			game.hold(frame == Frame.WOOD ? "minecraft:stick" : "create:brass_sheet");
			game.use(hung, Direction.NORTH);
			game.check("the player sees a frame of " + frame.getSerializedName(), () -> game.onClient(() -> game
				.clientBlockEntity(hung, DrawingBlockEntity.class)
				.getFrame() == frame));
			game.hold("minecraft:air");
			game.screenshot("frame-" + frame.getSerializedName());
		}
		// Every size, and on every side. One of them stays without a frame, to compare.
		game.onServer(() -> {
			for (int size = 1; size <= 8; size++)
				if (size != 3)
					game.serverBlockEntity(picturePos(size), DrawingBlockEntity.class)
						.setFrame(size % 2 == 0 ? Frame.WOOD : Frame.BRASS);
			game.serverBlockEntity(new BlockPos(-7, FLOOR, 10), DrawingBlockEntity.class)
				.setFrame(Frame.WOOD);
			game.serverBlockEntity(new BlockPos(-7, FLOOR + 4, 10), DrawingBlockEntity.class)
				.setFrame(Frame.BRASS);
			return null;
		});
		game.look(20.5, FLOOR + 5, 1.5, 20.5, FLOOR + 4.5, 20);
		game.screenshot("frames-wall");
		game.look(37.5, FLOOR + 4.5, 13, 37.5, FLOOR + 4.5, 20);
		game.screenshot("frames-large");
		game.look(6, FLOOR + 2.5, 14, 6, FLOOR + 2.5, 20);
		game.screenshot("frames-small");
		game.look(6.2, FLOOR + 1.9, 18.6, 7.5, FLOOR + 1.4, 20);
		game.screenshot("frames-slanted");
		game.look(-4, FLOOR + 2.2, 7, -6.5, FLOOR + 0.5, 10.5);
		game.screenshot("frames-floor");
		game.look(-4, FLOOR + 1.6, 7, -6.5, FLOOR + 4.8, 10.5);
		game.screenshot("frames-ceiling");
	}

	/** A bearing turns a wall with a drawing on it. */
	private void rideAContraption() {
		BlockPos bearing = new BlockPos(-6, FLOOR + 1, 0);
		BlockPos wall = bearing.above();
		game.command("setblock %s create:mechanical_bearing[facing=up]".formatted(text(bearing)));
		game.command("setblock %s minecraft:smooth_stone".formatted(text(wall)));
		for (Direction side : Direction.Plane.HORIZONTAL)
			drawing(wall.relative(side), side, 1);
		game.onServer(() -> {
			game.serverBlockEntity(wall.north(), DrawingBlockEntity.class)
				.setFrame(Frame.BRASS);
			game.serverBlockEntity(wall.east(), DrawingBlockEntity.class)
				.setFrame(Frame.WOOD);
			return null;
		});
		game.look(-5.5, FLOOR + 3.4, -2.4, -5.5, FLOOR + 2.4, 0.5);
		game.screenshot("contraption-before");
		game.command("setblock %s create:creative_motor[facing=up]{ScrollValue:4}".formatted(text(bearing.below())));
		game.check("the bearing takes the drawings along", () -> game.onClient(() -> game.player()
			.level()
			.getBlockState(wall)
			.isAir() && game.clientBlockEntity(wall.north(), DrawingBlockEntity.class) == null));
		Game.pause(1500);
		game.screenshot("contraption-turning");
	}

	// Glow ink

	/** At midnight, so that there is a difference. */
	private void useGlowInk() {
		BlockPos hung = new BlockPos(-4, FLOOR + 1, 19);
		game.look(-3.5, FLOOR + 1.9, 17, -3.5, FLOOR + 1.5, 20);
		game.hold("minecraft:glow_ink_sac");
		game.use(hung, Direction.NORTH);
		game.check("glow ink makes a drawing glow, and the player sees that", () -> game.onClient(() -> game
			.clientBlockEntity(hung, DrawingBlockEntity.class)
			.isGlowing()));
		game.hold("minecraft:air");
		game.command("time set midnight");
		// The largest one glows, and the one next to it doesn't.
		BlockPos large = game.onClient(() -> picture(8).getBlockPos());
		game.hold("minecraft:glow_ink_sac");
		game.look(large.getX() + 0.5, large.getY() + 0.5, 16.5, large.getX() + 0.5, large.getY() + 0.5, 20);
		game.use(large, Direction.NORTH);
		game.check("a large drawing glows too", () -> game.onClient(() -> picture(8).isGlowing()));
		game.hold("minecraft:air");
		game.look(33, FLOOR + 5, 9, 33, FLOOR + 4.5, 20);
		game.screenshot("glow-at-night");
		game.look(-3.5, FLOOR + 2.4, 15.5, -3, FLOOR + 1.6, 20);
		game.screenshot("glow-small-at-night");
		game.command("time set noon");
		game.look(33, FLOOR + 5, 9, 33, FLOOR + 4.5, 20);
		// The server only tells the time once a second.
		Game.pause(2000);
		game.screenshot("glow-at-noon");
	}

	// Weights

	private static final BlockPos WEIGHT_TABLE = new BlockPos(32, FLOOR + 1, 0);

	/** Both arms get a weight by hand, and lose it again. */
	private void useWeights() {
		machine(WEIGHT_TABLE, 64, -128, Direction.WEST, Direction.EAST);
		double x = WEIGHT_TABLE.getX() + 0.5;
		BlockPos west = WEIGHT_TABLE.west();
		BlockPos east = WEIGHT_TABLE.east();
		game.look(x, FLOOR + 3.4, -1.6, x, FLOOR + 1.8, 0.5);
		game.hold("minecraft:iron_ingot");
		for (BlockPos arm : List.of(west, east)) {
			game.use(arm, Direction.UP);
			game.check("the player sees a weight on the arm", () -> game.onClient(() -> game
				.clientBlockEntity(arm, DrawingArmBlockEntity.class)
				.isWeighted()));
		}
		game.hold("minecraft:paper");
		game.use(WEIGHT_TABLE, Direction.UP);
		game.hold("minecraft:blue_dye");
		game.use(WEIGHT_TABLE, Direction.UP);
		game.hold("minecraft:air");
		game.screenshot("weights-start");
		game.command("item replace entity @a armor.head with create:goggles");
		game.look(x, FLOOR + 3, -1.5, x, FLOOR + 1.75, 0.5);
		game.screenshot("weights-goggles");
		game.command("item replace entity @a armor.head with minecraft:air");
		game.waitFor("the line with weights is halfway", 120, () -> game.onServer(() -> serverTable(WEIGHT_TABLE)
			.getProgress() > 0.5f));
		game.check("the player sees the arms swing less far", () -> game.onClient(() -> clientTable(WEIGHT_TABLE)
			.getArmSwing(0, 1) < 0.65f));
		game.look(x, FLOOR + 4.5, 0.2, x, FLOOR + 1.8, 0.5);
		game.screenshot("weights-above");
		game.look(x + 1.3, FLOOR + 2.9, -2, x, FLOOR + 1.6, 0.5);
		game.screenshot("weights-side");
		game.waitFor("the line with weights is done", 180, () -> game.onServer(() -> serverTable(WEIGHT_TABLE)
			.getComparatorOutput() == 15));
		Drawing expected = Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.BLUE)
			.withWeights(true, true));
		game.check("weights make a line that spirals inwards", () -> game.onClient(() -> expected.equals(clientTable(
			WEIGHT_TABLE).getSheet())));
		game.look(x, FLOOR + 4.5, 0.2, x, FLOOR + 1.8, 0.5);
		game.screenshot("weights-finished");

		game.use(west, Direction.UP);
		game.check("an empty hand takes the weight off", () -> game.onClient(() -> !game
			.clientBlockEntity(west, DrawingArmBlockEntity.class)
			.isWeighted()));
		// With an ingot in the hand, a click on the value panel is for the weight.
		game.hold("minecraft:iron_ingot");
		game.look(west.getX() - 1.5, FLOOR + 1.9, 0.5, west.getX() + 0.06, FLOOR + 1.5, 0.5);
		game.useWhatIsAhead();
		game.check("an ingot goes on through the value panel", () -> game.onClient(() -> game
			.clientBlockEntity(west, DrawingArmBlockEntity.class)
			.isWeighted() && game.screen() == null));
		game.hold("minecraft:air");
	}

	// Display Links

	/** Like a player does it: click the display first, then the table, and then choose what to show. */
	private void useADisplayLink() {
		BlockPos display = new BlockPos(SLOW_TABLE.getX() + 1, FLOOR + 3, 4);
		for (int i = 0; i < 3; i++)
			game.command("setblock %s create:display_board[facing=north]".formatted(text(display.west(i))));
		game.command("setblock %s create:cogwheel[axis=z]".formatted(text(display.east())));
		game.command("setblock %s create:creative_motor[facing=north]{ScrollValue:64}".formatted(text(display.east()
			.south())));
		game.look(1.5, FLOOR + 3.6, 1.8, 0.5, FLOOR + 3.5, 4);
		game.hold("create:display_link");
		game.use(display, Direction.NORTH);
		game.use(SLOW_TABLE, Direction.SOUTH);
		game.hold("minecraft:air");
		BlockPos link = SLOW_TABLE.south();
		for (String source : new String[] { "progress", "speed-ratio", "pattern" }) {
			game.use(link, Direction.UP);
			game.waitFor("the screen of the Display Link", 30, () -> game.onClient(() -> game.screen() != null));
			if (!source.equals("progress"))
				game.nextDisplaySource();
			game.screenshot("display-link-" + source);
			game.closeScreen();
			game.look(0.5, FLOOR + 3.4, 1.2, 0.5, FLOOR + 3.5, 4);
			game.waitFor("the display shows it", 30, () -> game.onClient(() -> !game.displayText(display)
				.isBlank()));
			game.check("the display shows the " + source, () -> {
				String text = game.onClient(() -> game.displayText(display));
				return switch (source) {
					case "progress" -> text.contains("%");
					case "speed-ratio" -> text.contains("2 : -1");
					default -> text.toLowerCase().contains("3 points");
				};
			});
			// The flaps need a moment to turn.
			Game.pause(4000);
			game.screenshot("display-" + source);
		}
	}

	// Items

	private void lookAtTheItems() {
		game.command("gamemode survival @a");
		game.onServer(() -> {
			var inventory = game.serverPlayer()
				.getInventory();
			inventory.setItem(1, new ItemStack(ModContent.HARMONOGRAPH_ITEM.get()));
			inventory.setItem(2, new ItemStack(ModContent.DRAWING_ARM_ITEM.get(), 2));
			inventory.setItem(3, DrawingItem.example());
			inventory.setItem(4, DrawingItem.withDrawing(Drawing.of(Stroke.complete(3, -4, 16, 16, DyeColor.BLUE)
				.withWeights(true, false), Stroke.complete(1, 2, 16, 16, DyeColor.RED)
					.withWeights(true, true))));
			return null;
		});
		game.waitFor("the items arrive", 30, () -> game.onClient(() -> !game.player()
			.getInventory()
			.getItem(4)
			.isEmpty()));
		game.onClient(() -> {
			game.setScreen(new InventoryScreen(game.player()));
			return null;
		});
		for (int i = 1; i <= 4; i++) {
			// 36 is the first slot of the hotbar.
			game.hoverSlot(36 + i);
			game.screenshot("inventory-" + i);
			game.key("keydown", "Shift_L");
			game.screenshot("tooltip-" + i);
			game.key("keyup", "Shift_L");
		}
		game.onClient(() -> {
			game.setScreen(null);
			return null;
		});
		game.command("gamemode creative @a");
	}

	private void ponder() {
		game.ponder(new ItemStack(ModContent.HARMONOGRAPH_ITEM.get()));
	}

	private HarmonographBlockEntity serverTable(BlockPos pos) {
		return Objects.requireNonNull(game.serverBlockEntity(pos, HarmonographBlockEntity.class));
	}

	private HarmonographBlockEntity clientTable(BlockPos pos) {
		return Objects.requireNonNull(game.clientBlockEntity(pos, HarmonographBlockEntity.class));
	}
}
