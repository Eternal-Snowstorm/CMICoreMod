package dev.celestiacraft.cmi.compat.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;

public interface InputItemComponent {
	RecipeComponent<InputItem> ENTRY = new RecipeComponent<>() {
		@Override
		public Class<?> componentClass() {
			return InputItem.class;
		}

		// 读取单条物品需求, 兼容字符串/JSON/物品对象
		@Override
		public InputItem read(RecipeJS recipe, Object from) {
			if (from instanceof InputItem item) {
				return item;
			}
			if (from == null) {
				return null;
			}
			return InputItem.of(from);
		}

		// 写出数量与原料本体, 内置实现会丢弃数量
		@Override
		public JsonElement write(RecipeJS recipe, InputItem value) {
			JsonObject json = new JsonObject();
			json.addProperty("count", value.count);
			json.add("ingredient", value.ingredient.toJson());
			return json;
		}
	};
	RecipeComponent<InputItem[]> ARRAY = ENTRY.asArray();
}