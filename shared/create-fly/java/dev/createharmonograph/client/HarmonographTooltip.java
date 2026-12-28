package dev.createharmonograph.client;

import java.util.List;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;

import dev.createharmonograph.harmonograph.HarmonographBlockEntity;
import dev.createharmonograph.harmonograph.HarmonographInfo;
import net.minecraft.network.chat.Component;

/** What you see when you look at a Harmonograph through goggles. */
class HarmonographTooltip extends TooltipBehaviour<HarmonographBlockEntity> implements IHaveGoggleInformation {

	HarmonographTooltip(HarmonographBlockEntity harmonograph) {
		super(harmonograph);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		HarmonographInfo.addTo(tooltip, blockEntity);
		return true;
	}
}
