package dev.createharmonograph.client;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllDisplaySourceRenders;
import com.zurrtum.create.client.content.redstone.displayLink.source.SingleLineDisplaySourceRender;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;

import dev.createharmonograph.CreateHarmonograph;
import dev.createharmonograph.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.special.SpecialModelRenderers;

/** Only loaded in the game itself, never on a dedicated server. */
public class CreateHarmonographClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		MachineParts.init();
		BlockEntityRenderers.register(ModContent.HARMONOGRAPH_BE.get(), HarmonographRenderer::new);
		BlockEntityRenderers.register(ModContent.DRAWING_ARM_BE.get(), DrawingArmRenderer::new);
		BlockEntityRenderers.register(ModContent.DRAWING_BE.get(), PictureRenderer::new);
		SpecialModelRenderers.ID_MAPPER.put(CreateHarmonograph.id("drawing"), DrawingItemRenderer.Unbaked.CODEC);

		// The information you see through goggles, and the humming of machines that turn.
		BlockEntityBehaviour.addClient(ModContent.HARMONOGRAPH_BE.get(), HarmonographTooltip::new);
		BlockEntityBehaviour.addClient(ModContent.DRAWING_ARM_BE.get(), KineticTooltipBehaviour::new);
		BlockEntityBehaviour.addClient(ModContent.DRAWING_ARM_BE.get(), KineticAudioBehaviour::new);
		// The places where you can change a number.
		BlockEntityBehaviour.addClient(ModContent.DRAWING_ARM_BE.get(), ValuePanels::reach);
		BlockEntityBehaviour.addClient(ModContent.DRAWING_BE.get(), ValuePanels::size);
		// What players can choose on the screen of a Display Link.
		AllDisplaySourceRenders.register(ModContent.PROGRESS_SOURCE.get(), ProgressWidgets::new);
		AllDisplaySourceRenders.register(ModContent.RATIO_SOURCE.get(), SingleLineDisplaySourceRender::new);
		AllDisplaySourceRenders.register(ModContent.PATTERN_SOURCE.get(), SingleLineDisplaySourceRender::new);
		MachineTooltips.register();
	}
}
