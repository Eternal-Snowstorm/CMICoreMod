package dev.celestiacraft.cmi.common.block.solar_panel.capability;

import dev.celestiacraft.cmi.common.block.solar_panel.array.SolarPanelArray;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlockEntity;
import dev.celestiacraft.cmi.config.common.SolarPanelConfig;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.math.FloatingLong;
import mekanism.api.NBTConstants;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

public class SolarPanelEnergyContainer implements IEnergyContainer {
	private final SolarPanelBlockEntity owner;
	private SolarPanelArray array;
	private FloatingLong stored = FloatingLong.ZERO;

	public SolarPanelEnergyContainer(@Nullable SolarPanelBlockEntity owner) {
		this.owner = owner;
	}

	// 绑定所属组
	public void bindArray(SolarPanelArray array) {
		this.array = array;
	}

	// 解除组绑定
	public void unbindArray() {
		this.array = null;
	}

	@Nullable
	public SolarPanelArray getArray() {
		return array;
	}

	// 指向组能量池, 未组网时指向自身
	private SolarPanelEnergyContainer target() {
		if (array == null) {
			return this;
		}
		SolarPanelEnergyContainer pool = array.getEnergyPool();
		if (pool == this) {
			return this;
		}
		return pool;
	}

	@Override
	public FloatingLong getEnergy() {
		SolarPanelEnergyContainer target = target();
		if (target != this) {
			return target.getEnergy();
		}
		return stored;
	}

	@Override
	public void setEnergy(FloatingLong energy) {
		SolarPanelEnergyContainer target = target();
		if (target != this) {
			target.setEnergy(energy);
			return;
		}
		if (!stored.equals(energy)) {
			stored = energy.copy();
			onContentsChanged();
		}
	}

	@Override
	public FloatingLong getMaxEnergy() {
		SolarPanelEnergyContainer target = target();
		if (target != this) {
			return target.getMaxEnergy();
		}
		FloatingLong capacity = SolarPanelConfig.getCapacity();
		if (array == null) {
			return capacity;
		}
		return capacity.multiply(array.getPanelCount());
	}

	@Override
	public boolean isEmpty() {
		SolarPanelEnergyContainer target = target();
		if (target != this) {
			return target.isEmpty();
		}
		return stored.isZero();
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		String stored = nbt.getString(NBTConstants.STORED);
		if (stored.isEmpty()) {
			setEnergy(FloatingLong.ZERO);
		} else {
			setEnergy(FloatingLong.parseFloatingLong(stored));
		}
	}

	@Override
	public void onContentsChanged() {
		SolarPanelEnergyContainer target = target();
		if (target != this) {
			target.onContentsChanged();
			return;
		}
		if (array != null) {
			array.onEnergyChanged();
		}
	}

	@Nullable
	public SolarPanelBlockEntity getOwner() {
		return owner;
	}
}
