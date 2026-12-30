package dev.createharmonograph.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;

import dev.createharmonograph.CreateHarmonograph;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Tells Ponder which scenes there are. The blocks in them come from the files in assets/.../ponder. */
public class HarmonographPonderPlugin implements PonderPlugin {

	private static final ResourceLocation HARMONOGRAPH = CreateHarmonograph.id("harmonograph");
	private static final ResourceLocation DRAWING_ARM = CreateHarmonograph.id("drawing_arm");
	private static final ResourceLocation DRAWING = CreateHarmonograph.id("drawing");

	@Override
	public String getModId() {
		return CreateHarmonograph.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.forComponents(HARMONOGRAPH, DRAWING_ARM, DRAWING)
			.addStoryBoard("harmonograph/drawing", HarmonographScenes::drawing, AllCreatePonderTags.KINETIC_APPLIANCES)
			.addStoryBoard("harmonograph/patterns", HarmonographScenes::patterns)
			.addStoryBoard("harmonograph/automation", HarmonographScenes::automation);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(HARMONOGRAPH)
			.add(DRAWING_ARM);
	}
}
