package dev.createharmonograph.client;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.drawing.Canvas;
import dev.createharmonograph.picture.Frame;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;

/** The models of everything that moves, and where it is. The numbers have to match tools/make_models.py. */
final class MachineParts {

	static final PartialModel DISC = part("drawing_arm/disc");
	static final PartialModel PIN = part("drawing_arm/pin");
	static final PartialModel WEIGHT = part("drawing_arm/weight");
	static final PartialModel ROD = part("drawing_arm/rod");
	static final PartialModel PEN = part("harmonograph/pen");
	static final PartialModel PEN_INK = part("harmonograph/pen_ink");

	/** The paper is a bit smaller than the table. */
	static final float SHEET_SIZE = 14 / 16f;
	static final float SHEET_HEIGHT = 13.05f / 16;
	/** How far the pen can get from the middle of the table. */
	static final float PEN_RANGE = SHEET_SIZE * Canvas.RADIUS / Canvas.SIZE;
	/** How far the pen goes up when it isn't drawing. */
	static final float PEN_LIFT = 1 / 16f;

	/** How far the pin can get from the middle of the disc. */
	static final float PIN_RANGE = 4.5f / 16;
	/** The second rod goes over the first one. */
	static final float ROD_HEIGHT = 0.6f / 16;
	/** The rods go through the pen and stick out a bit, because the distance to it changes all the time. */
	static final float ROD_OVERSHOOT = 1.5f / 16;

	private MachineParts() {}

	/** Loads this class, so that the game knows about the models before it bakes them. */
	static void init() {}

	/** Not part of a model, because frames come in every size. */
	static String frameTexture(Frame frame) {
		return "textures/entity/frame/" + frame.getSerializedName() + ".png";
	}

	private static PartialModel part(String name) {
		return PartialModel.of(CreateHarmonograph.id("block/" + name));
	}
}
