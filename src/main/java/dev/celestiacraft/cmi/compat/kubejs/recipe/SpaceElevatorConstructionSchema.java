package dev.celestiacraft.cmi.compat.kubejs.recipe;

import dev.celestiacraft.cmi.common.recipe.space_elevator_construction.FluidIngredientEntry;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;

public interface SpaceElevatorConstructionSchema {
	RecipeKey<InputItem[]> INPUT = ItemComponents.INPUT_ARRAY.key("ingredients").defaultOptional();
	RecipeKey<FluidIngredientEntry[]> FLUID = FluidIngredientComponent.ARRAY.key("fluidIngredients").alt("fluid_ingredients").defaultOptional();

	RecipeSchema SCHEMA = createSchema();

	// 先触发默认构造器生成, 再补充零参数构造器
	static RecipeSchema createSchema() {
		RecipeSchema schema = new RecipeSchema(INPUT, FLUID);
		if (!schema.constructors().containsKey(0)) {
			schema.constructor();
		}
		return schema;
	}
}
