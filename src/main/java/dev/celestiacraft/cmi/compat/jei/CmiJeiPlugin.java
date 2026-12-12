package dev.celestiacraft.cmi.compat.jei;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.CreateJEI;
import com.simibubi.create.compat.jei.DoubleItemIcon;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.ItemIcon;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.config.CRecipes;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.block.belt_grinder.GrindingRecipe;
import dev.celestiacraft.cmi.common.recipe.accelerator.AcceleratorRecipe;
import dev.celestiacraft.cmi.common.recipe.fan_processig.freezing.FreezingRecipe;
import dev.celestiacraft.cmi.common.recipe.void_dust_collector.VoidDustCollectorRecipe;
import dev.celestiacraft.cmi.common.recipe.well.BlazeWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.LavaWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.SeaWaterWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.WaterWellRecipe;
import dev.celestiacraft.cmi.common.register.CmiCreateRecipe;
import dev.celestiacraft.cmi.common.register.CmiRecipeType;
import dev.celestiacraft.cmi.common.register.block.MachineBlocks;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.compat.jei.api.CmiJeiRecipeType;
import dev.celestiacraft.cmi.compat.jei.category.*;
import dev.celestiacraft.cmi.utils.ModResources;
import dev.celestiacraft.libs.compat.ICheckModLoaded;
import earth.terrarium.adastra.common.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

@JeiPlugin
public class CmiJeiPlugin implements IModPlugin {
	private static final List<CreateRecipeCategory<?>> ALL_CATEGORIES = new ArrayList<>();
	private boolean dieselEngineCategoryRegistered;

	@Override
	public @NotNull ResourceLocation getPluginUid() {
		return Cmi.loadResource("jei_plugin");
	}

	@Override
	public void registerCategories(@NotNull IRecipeCategoryRegistration registration) {
		loadCategories();
		IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();

		registration.addRecipeCategories(
				AcceleratorCategory.builder(helper),
				WellCategory.builder(helper),
				VoidDustCollectorCategory.builder(helper),
				GrindingCategory.builder(helper)
		);

		registration.addRecipeCategories(ALL_CATEGORIES.toArray(IRecipeCategory[]::new));
		dieselEngineCategoryRegistered = ICheckModLoaded.hasMod("createdieselgenerators") && DieselEngineCategory.isEnabled();
		if (dieselEngineCategoryRegistered) {
			registration.addRecipeCategories(DieselEngineCategory.builder(helper));
		}
	}

	@Override
	public void registerRecipes(@NotNull IRecipeRegistration registration) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}

		RecipeManager manager = level.getRecipeManager();

		List<AcceleratorRecipe> acceleratorRecipe = manager.getAllRecipesFor(CmiRecipeType.ACCELERATOR.get());
		List<VoidDustCollectorRecipe> voidDustCollectorRecipe = List.of(new VoidDustCollectorRecipe());
		List<GrindingRecipe> grindingRecipe = manager.getAllRecipesFor(CmiCreateRecipe.GRINDING.getType());

		registration.addRecipes(CmiJeiRecipeType.ACCELERATOR, acceleratorRecipe);
		registration.addRecipes(CmiJeiRecipeType.WELL, List.of(
				new SeaWaterWellRecipe(),
				new WaterWellRecipe(),
				new LavaWellRecipe(),
				new BlazeWellRecipe()
		));
		registration.addRecipes(CmiJeiRecipeType.VOID_DUST_COLLECTOR, voidDustCollectorRecipe);
		registration.addRecipes(CmiJeiRecipeType.GRINDING, grindingRecipe);
		if (dieselEngineCategoryRegistered) {
			registration.addRecipes(CmiJeiRecipeType.ENGINE_COMBUSTION, DieselEngineCategory.getRecipes(level.registryAccess()));
		}

		ALL_CATEGORIES.forEach((category) -> {
			category.registerRecipes(registration);
		});
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		List<ItemStack> wellBlockList = List.of(
				WallBlocks.WATER_WELL.asStack(),
				WallBlocks.LAVA_WELL.asStack(),
				WallBlocks.BLAZING_BLOOD_WELL.asStack()
		);
		wellBlockList.forEach((block) -> {
			registration.addRecipeCatalyst(block, CmiJeiRecipeType.WELL);
		});

		registration.addRecipeCatalyst(
				MachineBlocks.ACCELERATOR.asStack(),
				CmiJeiRecipeType.ACCELERATOR
		);
		registration.addRecipeCatalyst(
				MachineBlocks.VOID_DUST_COLLECTOR.asStack(),
				CmiJeiRecipeType.VOID_DUST_COLLECTOR
		);
		registration.addRecipeCatalyst(
				ModResources.VOID_SPRING.getItemStack(),
				CmiJeiRecipeType.VOID_DUST_COLLECTOR
		);
		registration.addRecipeCatalyst(
				MachineBlocks.BELT_GRINDER.asStack(),
				CmiJeiRecipeType.GRINDING
		);
		if (dieselEngineCategoryRegistered) {
			DieselEngineCategory.registerCatalysts(registration);
		}

		ALL_CATEGORIES.forEach((category) -> {
			category.registerCatalysts(registration);
		});
	}

	private void loadCategories() {
		ALL_CATEGORIES.clear();

		CreateRecipeCategory<FreezingRecipe> freezing = builder(FreezingRecipe.class)
				.addTypedRecipes(CmiCreateRecipe.FREEZING)
				.catalyst(AllBlocks.ENCASED_FAN::asItem)
				.catalyst(Items.POWDER_SNOW_BUCKET::asItem)
				.catalyst(ModItems.CRYO_FUEL_BUCKET::get)
				.doubleItemIcon(AllItems.PROPELLER.get(), Items.POWDER_SNOW_BUCKET)
				.emptyBackground(178, 72)
				.build("freezing", FanFreezingCategory::new);
	}

	private <T extends Recipe<?>> CmiCreateJeiPlugin<T> builder(Class<? extends T> recipeClass) {
		return new CmiCreateJeiPlugin<>(recipeClass);
	}

	private static class CmiCreateJeiPlugin<T extends Recipe<?>> {
		private final Class<? extends T> recipeClass;
		private final Predicate<CRecipes> predicate = (recipes) -> true;

		private IDrawable background;
		private IDrawable icon;

		private final List<Consumer<List<T>>> recipeListConsumers = new ArrayList<>();
		private final List<Supplier<? extends ItemStack>> catalysts = new ArrayList<>();

		public CmiCreateJeiPlugin(Class<? extends T> recipeClass) {
			this.recipeClass = recipeClass;
		}

		public CmiCreateJeiPlugin<T> addRecipeListConsumer(Consumer<List<T>> consumer) {
			recipeListConsumers.add(consumer);
			return this;
		}

		public CmiCreateJeiPlugin<T> addTypedRecipes(IRecipeTypeInfo recipeTypeEntry) {
			return addTypedRecipes(recipeTypeEntry::getType);
		}

		public CmiCreateJeiPlugin<T> addTypedRecipes(Supplier<RecipeType<? extends T>> recipeType) {
			return addRecipeListConsumer((recipes) -> {
				CreateJEI.<T>consumeTypedRecipes(recipes::add, recipeType.get());
			});
		}

		public CmiCreateJeiPlugin<T> catalystStack(Supplier<ItemStack> supplier) {
			catalysts.add(supplier);
			return this;
		}

		public CmiCreateJeiPlugin<T> catalyst(Supplier<ItemLike> item) {
			return catalystStack(() -> item.get().asItem().getDefaultInstance());
		}

		public CmiCreateJeiPlugin<T> icon(IDrawable icon) {
			this.icon = icon;
			return this;
		}

		public CmiCreateJeiPlugin<T> itemIcon(ItemLike item) {
			icon(new ItemIcon(() -> {
				return item.asItem().getDefaultInstance();
			}));
			return this;
		}

		public CmiCreateJeiPlugin<T> doubleItemIcon(ItemLike item1, ItemLike item2) {
			icon(new DoubleItemIcon(
					() -> new ItemStack(item1),
					() -> new ItemStack(item2)
			));
			return this;
		}

		public CmiCreateJeiPlugin<T> background(IDrawable background) {
			this.background = background;
			return this;
		}

		public CmiCreateJeiPlugin<T> emptyBackground(int width, int height) {
			background(new EmptyBackground(width, height));
			return this;
		}

		public CreateRecipeCategory<T> build(String name, CreateRecipeCategory.Factory<T> factory) {
			Supplier<List<T>> recipesSupplier;
			if (predicate.test(AllConfigs.server().recipes)) {
				recipesSupplier = () -> {
					List<T> recipes = new ArrayList<>();
					for (Consumer<List<T>> consumer : recipeListConsumers) {
						consumer.accept(recipes);
					}
					return recipes;
				};
			} else {
				recipesSupplier = Collections::emptyList;
			}

			CreateRecipeCategory.Info<T> info = new CreateRecipeCategory.Info<>(
					new mezz.jei.api.recipe.RecipeType<>(Cmi.loadResource(name), recipeClass),
					Component.translatable(Cmi.MODID + ".recipe." + name),
					background,
					icon,
					recipesSupplier,
					catalysts
			);
			CreateRecipeCategory<T> category = factory.create(info);
			ALL_CATEGORIES.add(category);
			return category;
		}
	}
}