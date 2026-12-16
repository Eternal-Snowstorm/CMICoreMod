package dev.celestiacraft.cmi.common.recipe.well;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class WaterWellRecipe implements IWellRecipe {
	@Override
	public boolean equals(Object object) {
		return object != null && object.getClass() == getClass();
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}

	@Override
	public Fluid getFluid() {
		return Fluids.WATER;
	}
}