package dev.createharmonograph.client.ponder;

import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;

import dev.createharmonograph.arm.DrawingArmBlock;
import dev.createharmonograph.arm.DrawingArmBlockEntity;
import dev.createharmonograph.drawing.Drawing;
import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.picture.DrawingBlockEntity;
import dev.createharmonograph.picture.DrawingItem;
import dev.createharmonograph.picture.Frame;
import dev.createharmonograph.picture.FrameItems;
import dev.createharmonograph.version.VersionDifferences;
import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Helps to write scenes with one machine in them. Where everything is comes from tools/make_ponder.py. */
class HarmonographStage {

	final CreateSceneBuilder scene;
	final SceneBuildingUtil util;
	final BlockPos table;
	final BlockPos westArm;
	final BlockPos eastArm;
	/** The middle of the paper. */
	final Vec3 paper;
	/** Texts that point here leave the paper visible. */
	final Vec3 belowPaper;

	HarmonographStage(SceneBuilder builder, SceneBuildingUtil util, String id, String title) {
		this.scene = new CreateSceneBuilder(builder);
		this.util = util;
		this.table = util.grid()
			.at(2, 2, 2);
		this.westArm = table.west();
		this.eastArm = table.east();
		this.paper = util.vector()
			.of(2.5, 2.85, 2.5);
		this.belowPaper = util.vector()
			.blockSurface(table.below(), Direction.NORTH);
		scene.title(id, title);
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(1.3f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();
		scene.idle(10);
	}

	/** An arm with everything that turns it. */
	Selection drive(BlockPos arm) {
		return util.select()
			.fromTo(arm.getX(), 1, 2, arm.getX(), 1, 4)
			.add(util.select()
				.position(arm));
	}

	void showTable() {
		scene.world()
			.showSection(util.select()
				.fromTo(table.below(), table), Direction.DOWN);
	}

	void setSpeeds(float west, float east) {
		scene.world()
			.setKineticSpeed(drive(westArm), west);
		scene.world()
			.setKineticSpeed(drive(eastArm), east);
	}

	void setReach(BlockPos arm, int reach) {
		scene.world()
			.modifyBlockEntity(arm, DrawingArmBlockEntity.class, entity -> entity.setReach(reach));
	}

	void useWeight(BlockPos arm) {
		click(util.vector()
			.topOf(arm), new ItemStack(DrawingArmBlock.WEIGHT));
		scene.world()
			.modifyBlock(arm, state -> state.setValue(DrawingArmBlock.WEIGHTED, true), false);
	}

	void useNewPaper() {
		clickPaper(new ItemStack(Items.PAPER));
		scene.world()
			.modifyBlockEntity(table, HarmonographBlockEntity.class, entity -> entity.setSheet(Drawing.BLANK));
	}

	void useDye(DyeColor color) {
		clickPaper(VersionDifferences.dye(color));
		setInk(color);
	}

	void setInk(DyeColor color) {
		scene.world()
			.modifyBlockEntity(table, HarmonographBlockEntity.class, entity -> entity.setInk(color));
	}

	void takePaper() {
		scene.overlay()
			.showControls(paper, Pointing.DOWN, 30)
			.rightClick();
		scene.idle(7);
		scene.world()
			.modifyBlockEntity(table, HarmonographBlockEntity.class, HarmonographBlockEntity::takeSheet);
	}

	/** Like a machine does it. */
	void addPaper(Drawing drawing) {
		scene.world()
			.modifyBlockEntity(table, HarmonographBlockEntity.class, entity -> entity.setSheet(drawing));
	}

	/** Moves the drawing to the depot below the funnel. */
	void takePaperWithFunnel(BlockPos funnel, Drawing drawing) {
		scene.world()
			.modifyBlockEntity(table, HarmonographBlockEntity.class, HarmonographBlockEntity::takeSheet);
		scene.world()
			.flapFunnel(funnel, true);
		scene.world()
			.createItemOnBeltLike(funnel.below(), Direction.SOUTH, DrawingItem.withDrawing(drawing));
	}

	/** On a drawing that hangs on a wall. */
	void useFrame(BlockPos picture, Vec3 middle, Frame frame) {
		click(middle, new ItemStack(FrameItems.of(frame)));
		scene.world()
			.modifyBlockEntity(picture, DrawingBlockEntity.class, entity -> entity.setFrame(frame));
	}

	private void clickPaper(ItemStack item) {
		click(paper, item);
	}

	private void click(Vec3 where, ItemStack item) {
		scene.overlay()
			.showControls(where, Pointing.DOWN, 20)
			.rightClick()
			.withItem(item);
		scene.idle(7);
	}

	void say(int ticks, String text, Vec3 about) {
		scene.overlay()
			.showText(ticks)
			.attachKeyFrame()
			.text(text)
			.pointAt(about)
			.placeNearTarget();
	}
}
