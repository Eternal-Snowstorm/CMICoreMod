package dev.celestiacraft.cmi.common.recipe.well;

import net.minecraft.world.level.material.Fluid;
import slimeknights.tconstruct.fluids.TinkerFluids;

public class BlazeWellRecipe implements IWellRecipe {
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
		return TinkerFluids.blazingBlood.get();
	}
}