package dev.celestiacraft.cmi.common.block.solar_panel.capability;

import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlockEntity;
import mekanism.api.energy.IEnergyContainer;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SolarPanelEnergyHolder implements IEnergyContainerHolder {
	private final SolarPanelBlockEntity owner;

	public SolarPanelEnergyHolder(SolarPanelBlockEntity owner) {
		this.owner = owner;
	}

	// 仅已开启的输出面提供能量能力
	@Override
	public List<IEnergyContainer> getEnergyContainers(@Nullable Direction side) {
		if (side == null || owner.isOutputSide(side)) {
			return List.of(owner.getPanelEnergyContainer());
		}
		return List.of();
	}
}
