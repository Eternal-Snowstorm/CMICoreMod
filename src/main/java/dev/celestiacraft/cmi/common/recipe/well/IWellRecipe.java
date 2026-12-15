package dev.celestiacraft.cmi.common.recipe.well;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

public interface IWellRecipe {
	boolean equals(Object object);

	int hashCode();

	Fluid getFluid();

	default Item getBucket() {
		return getFluid().getBucket();
	}
}