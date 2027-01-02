package dev.createharmonograph.client.ponder;

import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.drawing.Stroke;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.Frame;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/**
 * The scenes themselves. If you change a text here, change it in the language file too: that is the one people see.
 */
class HarmonographScenes {

	private HarmonographScenes() {}

	static void drawing(SceneBuilder builder, SceneBuildingUtil util) {
		HarmonographStage stage =
			new HarmonographStage(builder, util, "harmonograph_drawing", "Drawing with the Harmonograph");
		var scene = stage.scene;

		stage.showTable();
		scene.idle(10);
		scene.world()
			.showSection(util.select()
				.position(stage.westArm), Direction.EAST);
		scene.world()
			.showSection(util.select()
				.position(stage.eastArm), Direction.WEST);
		scene.idle(15);
		stage.say(70, "The Harmonograph draws patterns. Two Drawing Arms next to it hold its pen", stage.paper);
		scene.idle(80);

		scene.world()
			.showSection(util.select()
				.fromTo(1, 1, 2, 1, 1, 4)
				.add(util.select()
					.fromTo(3, 1, 2, 3, 1, 4)),
				Direction.UP);
		scene.idle(10);
		// 3 to -4, which draws 7 points in 150 ticks.
		stage.setSpeeds(192, -256);
		stage.say(60, "Both arms need their own Rotational Force, from below", util.vector()
			.blockSurface(stage.westArm.below(), Direction.WEST));
		scene.idle(70);

		stage.say(70, "Put paper on the table, and use a dye to fill the pen", stage.paper);
		stage.useNewPaper();
		scene.idle(33);
		stage.useDye(DyeColor.BLUE);
		scene.idle(33);

		stage.say(80, "Now the arms move the pen, until its line ends where it started", stage.belowPaper);
		scene.idle(130);

		stage.say(60, "Use an empty hand to take the drawing", stage.paper);
		stage.takePaper();
		scene.idle(63);

		BlockPos picture = stage.table.offset(0, 1, 1);
		Vec3 pictureMiddle = util.vector()
			.blockSurface(picture, Direction.SOUTH);
		scene.world()
			.showSection(util.select()
				.fromTo(1, 2, 4, 3, 4, 4), Direction.DOWN);
		scene.idle(15);
		scene.world()
			.showSection(util.select()
				.position(picture), Direction.SOUTH);
		scene.idle(10);
		stage.say(70, "It can hang on any wall", pictureMiddle);
		scene.idle(25);
		scene.world()
			.modifyBlockEntity(picture, DrawingBlockEntity.class, entity -> entity.setSize(3));
		scene.idle(55);
		stage.say(80, "A stick or a brass sheet gives it a frame", pictureMiddle);
		stage.useFrame(picture, pictureMiddle, Frame.WOOD);
		scene.idle(40);
		stage.useFrame(picture, pictureMiddle, Frame.BRASS);
		scene.idle(50);
		scene.markAsFinished();
	}

	static void patterns(SceneBuilder builder, SceneBuildingUtil util) {
		HarmonographStage stage =
			new HarmonographStage(builder, util, "harmonograph_patterns", "Choosing what the Harmonograph draws");
		var scene = stage.scene;

		stage.showTable();
		scene.world()
			.showSection(stage.drive(stage.westArm), Direction.DOWN);
		scene.world()
			.showSection(stage.drive(stage.eastArm), Direction.DOWN);
		scene.idle(15);
		stage.setSpeeds(64, -128);
		stage.say(80, "The speeds of the arms decide the pattern. Here, one arm turns twice as fast as the other",
			stage.belowPaper);
		scene.idle(90);

		stage.useNewPaper();
		stage.useDye(DyeColor.RED);
		stage.say(80, "They turn in opposite directions, so this draws 3 points", stage.belowPaper);
		scene.idle(165);

		stage.setSpeeds(64, 128);
		stage.useNewPaper();
		stage.useDye(DyeColor.MAGENTA);
		stage.say(80, "Turning one of them around makes a very different pattern", stage.belowPaper);
		scene.idle(165);

		stage.setSpeeds(128, -256);
		stage.useNewPaper();
		stage.useDye(DyeColor.RED);
		scene.effects()
			.rotationSpeedIndicator(stage.westArm.below());
		stage.say(80, "Speeding up both arms doesn't change the pattern. It is just done sooner", stage.belowPaper);
		scene.idle(95);

		Vec3 panel = util.vector()
			.blockSurface(stage.westArm, Direction.WEST);
		scene.overlay()
			.showScrollInput(panel, Direction.WEST, 60);
		stage.say(70, "The value panels on the arms change how far they move the pen", panel);
		scene.idle(30);
		stage.setReach(stage.westArm, 6);
		scene.idle(55);

		stage.useDye(DyeColor.ORANGE);
		stage.say(80, "With more dye, it draws the next line on the same paper", stage.belowPaper);
		scene.idle(95);

		stage.takePaper();
		stage.setReach(stage.westArm, 16);
		scene.idle(25);
		stage.useWeight(stage.westArm);
		scene.idle(15);
		stage.useWeight(stage.eastArm);
		scene.idle(15);
		stage.say(100, "An iron ingot on an arm is a weight. It makes the arm swing less and less far, so the line spirals inwards",
			stage.belowPaper);
		stage.useNewPaper();
		stage.useDye(DyeColor.BLUE);
		scene.idle(330);
		scene.markAsFinished();
	}

	static void automation(SceneBuilder builder, SceneBuildingUtil util) {
		HarmonographStage stage =
			new HarmonographStage(builder, util, "harmonograph_automation", "Automating the Harmonograph");
		var scene = stage.scene;
		BlockPos hopper = stage.table.south();
		BlockPos funnel = stage.table.north();
		BlockPos depot = funnel.below();

		stage.showTable();
		scene.world()
			.showSection(stage.drive(stage.westArm), Direction.DOWN);
		scene.world()
			.showSection(stage.drive(stage.eastArm), Direction.DOWN);
		scene.idle(10);
		// 1 to -2, which draws 3 points in 70 ticks.
		stage.setSpeeds(128, -256);
		scene.world()
			.showSection(util.select()
				.fromTo(hopper.below(), hopper.above()), Direction.NORTH);
		scene.idle(15);
		stage.say(70, "Hoppers, funnels and belts can bring paper and dye to the table", util.vector()
			.blockSurface(hopper.above(), Direction.WEST));
		scene.idle(80);

		stage.addPaper(Drawing.BLANK);
		scene.idle(8);
		stage.setInk(DyeColor.RED);
		stage.say(70, "They only add what is missing, so one supply of both is enough", stage.paper);
		scene.idle(85);

		scene.world()
			.showSection(util.select()
				.fromTo(depot, funnel), Direction.SOUTH);
		scene.idle(15);
		// The arm at the east is the first one.
		Drawing drawing = Drawing.of(Stroke.complete(-2, 1, 16, 16, DyeColor.RED));
		stage.takePaperWithFunnel(funnel, drawing);
		stage.say(70, "Machines can only take a drawing when it is finished", util.vector()
			.blockSurface(funnel, Direction.WEST));
		scene.idle(80);

		stage.say(80, "To add a line, bring a drawing back. The table takes it as soon as there is new dye in the pen",
			stage.paper);
		scene.idle(20);
		stage.setSpeeds(128, 256);
		stage.setInk(DyeColor.BLUE);
		scene.idle(20);
		scene.world()
			.removeItemsFromBelt(depot);
		stage.addPaper(drawing);
		scene.idle(90);
		scene.markAsFinished();
	}
}
