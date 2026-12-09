package dev.celestiacraft.cmi.compat.kubejs.recipe;

import com.google.gson.JsonElement;

import dev.celestiacraft.cmi.common.recipe.space_elevator_construction.FluidIngredientEntry;
import dev.latvian.mods.kubejs.fluid.FluidStackJS;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

public interface FluidIngredientComponent {
	RecipeComponent<FluidIngredientEntry> ENTRY = new RecipeComponent<>() {
		@Override
		public Class<?> componentClass() {
			return FluidIngredientEntry.class;
		}

		// 单条流体需求, 支持 JSON/字符串/KubeJS 流体对象
		@Override
		public FluidIngredientEntry read(RecipeJS recipe, Object from) {
			if (from instanceof FluidIngredientEntry entry) {
				return entry;
			}
			if (from instanceof JsonElement element) {
				return FluidIngredientEntry.fromJson(element.getAsJsonObject());
			}
			if (from instanceof FluidStackJS stack) {
				return fromFluidStack(stack);
			}
			if (from != null) {
				return parseText(from.toString());
			}
			return null;
		}

		@Override
		public JsonElement write(RecipeJS recipe, FluidIngredientEntry value) {
			return value.toJson();
		}
	};
	RecipeComponent<FluidIngredientEntry[]> ARRAY = ENTRY.asArray();

	// 把 KubeJS 流体对象转换为配方流体条目
	private static FluidIngredientEntry fromFluidStack(FluidStackJS stack) {
		ResourceLocation fluidId = ForgeRegistries.FLUIDS.getKey(stack.getFluid());
		if (fluidId == null) {
			return null;
		}
		return FluidIngredientEntry.ofFluid(fluidId, (int) stack.getAmount());
	}

	// 解析 "数量x 流体" 的简写, 缺省数量为一
	private static FluidIngredientEntry parseText(String text) {
		String trimmed = text.trim();
		int split = trimmed.indexOf('x');
		if (split > 0) {
			String amountText = trimmed.substring(0, split).trim();
			String fluidText = trimmed.substring(split + 1).trim();
			if (amountText.matches("\\d+")) {
				return FluidIngredientEntry.ofFluid(ResourceLocation.parse(fluidText), Integer.parseInt(amountText));
			}
		}
		return FluidIngredientEntry.ofFluid(ResourceLocation.parse(trimmed), 1);
	}
}
