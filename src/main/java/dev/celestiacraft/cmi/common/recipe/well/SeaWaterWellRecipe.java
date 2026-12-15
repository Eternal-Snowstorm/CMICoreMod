package dev.celestiacraft.cmi.common.recipe.well;

import dev.celestiacraft.cmi.utils.ModResources;
import net.minecraft.world.level.material.Fluid;

public class SeaWaterWellRecipe implements IWellRecipe {
	@Override
	public boolean equals(Object obj) {
		return obj != null && obj.getClass() == getClass();
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}

	@Override
	public Fluid getFluid() {
		return ModResources.SEA_WATER.getFluid();
	}
}