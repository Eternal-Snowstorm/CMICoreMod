package dev.celestiacraft.cmi.common.entity.space_elevator;

public interface IElevatorEnergyAnchor {
	int getEnergyStored();

	int getLaunchEnergyCost();

	boolean consumeLaunchEnergy();
}