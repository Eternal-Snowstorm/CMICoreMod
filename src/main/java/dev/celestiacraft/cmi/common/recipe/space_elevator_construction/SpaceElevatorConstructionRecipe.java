package dev.celestiacraft.cmi.common.recipe.space_elevator_construction;

import java.util.ArrayList;
import java.util.function.IntUnaryOperator;
import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.register.CmiRecipeSerializer;
import dev.celestiacraft.cmi.common.register.CmiRecipeType;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.SimpleContainer;

@AllArgsConstructor
@Getter
public class SpaceElevatorConstructionRecipe implements Recipe<SimpleContainer> {
	private final ResourceLocation id;
	@Getter(AccessLevel.NONE)
	private final List<IngredientEntry> ingredients;
	private final List<FluidIngredientEntry> fluidIngredients;

	@Override
	public @NotNull NonNullList<Ingredient> getIngredients() {
		NonNullList<Ingredient> list = NonNullList.create();
		for (IngredientEntry entry : ingredients) {
			list.add(entry.ingredient());
		}
		return list;
	}

	@Override
	public boolean matches(@NotNull SimpleContainer container, @NotNull Level level) {
		for (IngredientEntry entry : ingredients) {
			int count = 0;
			for (int i = 0; i < container.getContainerSize(); i++) {
				ItemStack stack = container.getItem(i);
				if (entry.ingredient().test(stack)) {
					count += stack.getCount();
				}
			}
			if (count < entry.count()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public @NotNull ItemStack assemble(@NotNull SimpleContainer container, @NotNull RegistryAccess registryAccess) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public @NotNull ItemStack getResultItem(@NotNull RegistryAccess registryAccess) {
		return ItemStack.EMPTY;
	}

	@Override
	public @NotNull ResourceLocation getId() {
		return id;
	}

	@Override
	public @NotNull RecipeSerializer<?> getSerializer() {
		return CmiRecipeSerializer.SPACE_ELEVATOR_CONSTRUCTION.get();
	}

	@Override
	public @NotNull RecipeType<?> getType() {
		return CmiRecipeType.SPACE_ELEVATOR_CONSTRUCTION.get();
	}

	public List<IngredientEntry> ingredients() {
		return ingredients;
	}

	public List<FluidIngredientEntry> fluidIngredients() {
		return fluidIngredients;
	}

	@Nullable
	public static SpaceElevatorConstructionRecipe getRecipe(Level level) {
		return level.getRecipeManager()
				.getAllRecipesFor(CmiRecipeType.SPACE_ELEVATOR_CONSTRUCTION.get())
				.stream()
				.findFirst()
				.orElse(null);
	}

	public static List<DisplayIngredient> getDisplayIngredients(SpaceElevatorConstructionRecipe recipe, IntUnaryOperator ownedProvider) {
		List<DisplayIngredient> result = new ArrayList<>();
		for (int ingredientIndex = 0; ingredientIndex < recipe.ingredients().size(); ingredientIndex++) {
			IngredientEntry entry = recipe.ingredients().get(ingredientIndex);
			result.add(new DisplayIngredient(collectDisplayStacks(entry.ingredient()), entry.count(), Math.max(0, ownedProvider.applyAsInt(ingredientIndex))));
		}
		return result;
	}

	// 收集原料的全部候选物品, 供界面轮播展示
	private static List<ItemStack> collectDisplayStacks(Ingredient ingredient) {
		List<ItemStack> stacks = new ArrayList<>();
		for (ItemStack stack : ingredient.getItems()) {
			if (stack.isEmpty()) {
				continue;
			}
			stacks.add(stack.copyWithCount(1));
		}
		return stacks;
	}

	public static List<DisplayFluidIngredient> getDisplayFluidIngredients(SpaceElevatorConstructionRecipe recipe, IntUnaryOperator ownedProvider) {
		List<DisplayFluidIngredient> result = new ArrayList<>();
		for (int i = 0; i < recipe.fluidIngredients().size(); i++) {
			FluidIngredientEntry entry = recipe.fluidIngredients().get(i);
			result.add(new DisplayFluidIngredient(entry.displayStack(), entry.amount(), Math.max(0, ownedProvider.applyAsInt(i))));
		}
		return result;
	}

	public static float getCompletionRatio(SpaceElevatorConstructionRecipe recipe, IntUnaryOperator ownedProvider, IntUnaryOperator fluidOwnedProvider, boolean bypassRequirements) {
		if (bypassRequirements) {
			return 1.0F;
		}

		float itemRatio = computeDimensionRatio(getDisplayIngredients(recipe, ownedProvider).stream()
				.mapToLong(DisplayIngredient::required).sum(),
				getDisplayIngredients(recipe, ownedProvider).stream()
						.mapToLong(ing -> Math.min(ing.owned(), ing.required())).sum());
		float fluidRatio = computeDimensionRatio(getDisplayFluidIngredients(recipe, fluidOwnedProvider).stream()
				.mapToLong(DisplayFluidIngredient::required).sum(),
				getDisplayFluidIngredients(recipe, fluidOwnedProvider).stream()
						.mapToLong(ing -> Math.min(ing.owned(), ing.required())).sum());

		boolean hasItems = !recipe.ingredients().isEmpty();
		boolean hasFluids = !recipe.fluidIngredients().isEmpty();
		if (hasItems && hasFluids) {
			return Math.min(itemRatio, fluidRatio);
		}
		if (hasItems) {
			return itemRatio;
		}
		if (hasFluids) {
			return fluidRatio;
		}
		return 1.0F;
	}

	private static float computeDimensionRatio(long required, long owned) {
		if (required <= 0) {
			return 1.0F;
		}
		return Math.min(1.0F, owned / (float) required);
	}

	public record IngredientEntry(Ingredient ingredient, int count) {
	}

	public record DisplayIngredient(List<ItemStack> stacks, int required, int owned) {
		public boolean complete(boolean bypassRequirements) {
			return bypassRequirements || owned >= required;
		}

		// 按轮播序号取当前展示的物品
		public ItemStack stack(long rotation) {
			if (stacks.isEmpty()) {
				return ItemStack.EMPTY;
			}
			return stacks.get((int) Math.floorMod(rotation, stacks.size()));
		}
	}

	public record DisplayFluidIngredient(net.minecraftforge.fluids.FluidStack stack, int required, int owned) {
		public boolean complete(boolean bypassRequirements) {
			return bypassRequirements || owned >= required;
		}
	}

	public static class Type implements RecipeType<SpaceElevatorConstructionRecipe> {
		public static final Type INSTANCE = new Type();

		private Type() {
		}
	}

	public static class Serializer implements RecipeSerializer<SpaceElevatorConstructionRecipe> {
		public static final Serializer INSTANCE = new Serializer();
		public static final ResourceLocation ID = Cmi.loadResource("space_elevator_construction");

		@Override
		public @NotNull SpaceElevatorConstructionRecipe fromJson(@NotNull ResourceLocation id, @NotNull JsonObject json) {
			JsonArray ingredientsJson = json.getAsJsonArray("ingredients");
			if (ingredientsJson == null) {
				throw new JsonParseException("Missing ingredients for recipe " + id);
			}

			List<IngredientEntry> ingredients = new ArrayList<>();
			for (int i = 0; i < ingredientsJson.size(); i++) {
				ingredients.add(parseIngredientEntry(ingredientsJson.get(i), id));
			}

			List<FluidIngredientEntry> fluidIngredients = new ArrayList<>();
			JsonArray fluidJson = null;
			if (json.has("fluidIngredients")) {
				fluidJson = json.getAsJsonArray("fluidIngredients");
			} else if (json.has("fluid_ingredients")) {
				fluidJson = json.getAsJsonArray("fluid_ingredients");
			} else if (json.has("fluidIngredient")) {
				fluidJson = json.getAsJsonArray("fluidIngredient");
			}
			if (fluidJson != null) {
				for (int i = 0; i < fluidJson.size(); i++) {
					JsonElement element = fluidJson.get(i);
					if (!element.isJsonObject()) {
						throw new JsonParseException("Invalid fluid ingredient entry for recipe " + id);
					}
					fluidIngredients.add(FluidIngredientEntry.fromJson(element.getAsJsonObject()));
				}
			}
			return new SpaceElevatorConstructionRecipe(id, ingredients, fluidIngredients);
		}

		private static IngredientEntry parseIngredientEntry(JsonElement ingredientElement, ResourceLocation recipeId) {
			if (!ingredientElement.isJsonObject()) {
				throw new JsonParseException("Invalid ingredient entry for recipe " + recipeId);
			}

			JsonObject ingredientJson = ingredientElement.getAsJsonObject();
			if (ingredientJson.has("ingredient")) {
				JsonElement nested = ingredientJson.get("ingredient");
				if (!nested.isJsonObject() && !nested.isJsonArray()) {
					throw new JsonParseException("Invalid ingredient entry for recipe " + recipeId);
				}
				int nestedCount = ingredientJson.has("count") ? ingredientJson.get("count").getAsInt() : 1;
				return new IngredientEntry(Ingredient.fromJson(nested), nestedCount);
			}

			if (!ingredientJson.has("item") && !ingredientJson.has("tag")) {
				throw new JsonParseException("Ingredient entry must define item or tag for recipe " + recipeId);
			}

			int count = ingredientJson.has("count") ? ingredientJson.get("count").getAsInt() : 1;
			JsonObject standardIngredientJson = ingredientJson.deepCopy();
			standardIngredientJson.remove("count");
			Ingredient ingredient = Ingredient.fromJson(standardIngredientJson);
			return new IngredientEntry(ingredient, count);
		}

		@Override
		public @Nullable SpaceElevatorConstructionRecipe fromNetwork(@NotNull ResourceLocation id, @NotNull FriendlyByteBuf buf) {
			int size = buf.readVarInt();
			List<IngredientEntry> ingredients = new ArrayList<>();
			for (int i = 0; i < size; i++) {
				Ingredient ingredient = Ingredient.fromNetwork(buf);
				int count = buf.readVarInt();
				ingredients.add(new IngredientEntry(ingredient, count));
			}
			int fluidSize = buf.readVarInt();
			List<FluidIngredientEntry> fluidIngredients = new ArrayList<>();
			for (int i = 0; i < fluidSize; i++) {
				fluidIngredients.add(FluidIngredientEntry.fromNetwork(buf));
			}
			return new SpaceElevatorConstructionRecipe(id, ingredients, fluidIngredients);
		}

		@Override
		public void toNetwork(@NotNull FriendlyByteBuf buf, @NotNull SpaceElevatorConstructionRecipe recipe) {
			buf.writeVarInt(recipe.ingredients.size());
			for (IngredientEntry ingredient : recipe.ingredients) {
				ingredient.ingredient().toNetwork(buf);
				buf.writeVarInt(ingredient.count());
			}
			buf.writeVarInt(recipe.fluidIngredients.size());
			for (FluidIngredientEntry fluidIngredient : recipe.fluidIngredients) {
				fluidIngredient.toNetwork(buf);
			}
		}
	}
}
