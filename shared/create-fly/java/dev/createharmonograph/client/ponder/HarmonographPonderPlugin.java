package dev.createharmonograph.client.ponder;

import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;

import dev.createharmonograph.CreateHarmonograph;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.Identifier;

/** Tells Ponder which scenes there are. The blocks in them come from the files in assets/.../ponder. */
public class HarmonographPonderPlugin implements PonderPlugin {

	private static final Identifier HARMONOGRAPH = CreateHarmonograph.id("harmonograph");
	private static final Identifier DRAWING_ARM = CreateHarmonograph.id("drawing_arm");
	private static final Identifier DRAWING = CreateHarmonograph.id("drawing");

	@Override
	public String getModId() {
		return CreateHarmonograph.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
		helper.forComponents(HARMONOGRAPH, DRAWING_ARM, DRAWING)
			.addStoryBoard("harmonograph/drawing", HarmonographScenes::drawing, AllCreatePonderTags.KINETIC_APPLIANCES)
			.addStoryBoard("harmonograph/patterns", HarmonographScenes::patterns)
			.addStoryBoard("harmonograph/automation", HarmonographScenes::automation);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
		helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(HARMONOGRAPH)
			.add(DRAWING_ARM);
	}
}
