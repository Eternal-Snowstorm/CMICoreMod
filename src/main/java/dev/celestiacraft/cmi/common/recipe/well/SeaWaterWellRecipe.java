package dev.celestiacraft.cmi.common.recipe.well;

public class SeaWaterWellRecipe implements IWellRecipe {
	@Override
	public boolean equals(Object obj) {
		return obj != null && obj.getClass() == getClass();
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}