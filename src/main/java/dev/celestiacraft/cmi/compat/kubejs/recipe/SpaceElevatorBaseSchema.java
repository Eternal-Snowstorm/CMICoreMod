package dev.celestiacraft.cmi.compat.kubejs.recipe;

import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;

public interface SpaceElevatorBaseSchema {
	RecipeKey<InputItem[]> INPUT = ItemComponents.INPUT_ARRAY.key("ingredients").defaultOptional();

	RecipeSchema SCHEMA = createSchema();

	// 先触发默认构造器生成, 再补充零参数构造器
	static RecipeSchema createSchema() {
		RecipeSchema schema = new RecipeSchema(INPUT);
		if (!schema.constructors().containsKey(0)) {
			schema.constructor();
		}
		return schema;
	}
}
