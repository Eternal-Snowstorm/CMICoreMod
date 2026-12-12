package dev.celestiacraft.cmi.common.block.solar_panel.array;

import dev.celestiacraft.cmi.common.block.solar_panel.capability.SolarPanelEnergyContainer;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlockEntity;
import dev.celestiacraft.cmi.config.common.SolarPanelConfig;
import mekanism.api.math.FloatingLong;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.Set;

public class SolarPanelArray {
	private final Set<BlockPos> positions;
	private final List<SolarPanelBlockEntity> panels;
	private final SolarPanelEnergyContainer energyPool;
	private final boolean rectangular;

	public SolarPanelArray(Set<BlockPos> positions, List<SolarPanelBlockEntity> panels, boolean rectangular) {
		this.positions = Set.copyOf(positions);
		this.panels = List.copyOf(panels);
		this.rectangular = rectangular;
		this.energyPool = new SolarPanelEnergyContainer(null);
		this.energyPool.bindArray(this);
		for (SolarPanelBlockEntity panel : this.panels) {
			panel.bindArray(this);
		}
	}

	// 组能量变更通知全部成员存档
	public void onEnergyChanged() {
		for (SolarPanelBlockEntity panel : panels) {
			panel.setChanged();
		}
	}

	// 解绑组内全部面板
	public void unbind() {
		for (SolarPanelBlockEntity panel : panels) {
			panel.unbindArray();
		}
	}

	public void setEnergy(FloatingLong energy) {
		energyPool.setEnergy(energy);
	}

	public FloatingLong getEnergy() {
		return energyPool.getEnergy();
	}

	public FloatingLong getCapacity() {
		return energyPool.getMaxEnergy();
	}

	public Set<BlockPos> getPositions() {
		return positions;
	}

	public List<SolarPanelBlockEntity> getPanels() {
		return panels;
	}

	public SolarPanelEnergyContainer getEnergyPool() {
		return energyPool;
	}

	public int getPanelCount() {
		return panels.size();
	}

	public boolean isRectangular() {
		return rectangular;
	}

	// 组网当前实际产能
	public FloatingLong getCurrentProduction() {
		FloatingLong total = FloatingLong.ZERO;
		for (SolarPanelBlockEntity panel : panels) {
			total = total.add(panel.getProductionRate());
		}
		return total;
	}

	// 组网峰值产能
	public FloatingLong getPeakProduction() {
		return SolarPanelConfig.getProduction().multiply(panels.size());
	}
}
