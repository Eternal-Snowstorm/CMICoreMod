package dev.celestiacraft.cmi.compat.jei.category;

import com.jesz.createdieselgenerators.CDGBlocks;
import com.jesz.createdieselgenerators.CDGConfig;
import com.jesz.createdieselgenerators.CDGRegistries;
import com.jesz.createdieselgenerators.content.diesel_engine.EngineTypes;
import com.jesz.createdieselgenerators.fuel_type.FuelType;
import com.jesz.createdieselgenerators.fuel_type.FuelType.PerEngineProperties;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.celestiacraft.cmi.api.client.CmiLang;
import dev.celestiacraft.cmi.compat.jei.api.CmiJeiRecipeType;
import dev.celestiacraft.cmi.compat.jei.category.animations.AnimatedDieselEngine;
import dev.celestiacraft.libs.compat.jei.api.SimpleJeiCategory;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class DieselEngineCategory {
	public static boolean isEnabled() {
		return CDGConfig.DIESEL_ENGINE_IN_JEI.get();
	}

	public static SimpleJeiCategory<FuelRecipe> builder(IGuiHelper helper) {
		AnimatedDieselEngine animation = new AnimatedDieselEngine();

		return SimpleJeiCategory.builder(CmiJeiRecipeType.ENGINE_COMBUSTION, helper)
				.setTitle(CmiLang.JeiLang.setTranCategoryTitle("engine_combustion"))
				.setSize(177, 70)
				.setIcon(CDGBlocks.DIESEL_ENGINE.asStack())
				.setRecipe((builder, recipe, group) -> {
					builder.addSlot(RecipeIngredientRole.INPUT, 10, 10)
							.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
							.setFluidRenderer(FluidType.BUCKET_VOLUME, false, 16, 16)
							.addIngredients(ForgeTypes.FLUID_STACK, recipe.fluids);
					builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
							.addItemStacks(recipe.buckets);
				})
				.setDraw((recipe, view, graphics, mouseX, mouseY) -> {
					EngineStats engine = recipe.currentEngine();
					Font font = Minecraft.getInstance().font;

					AllGuiTextures.JEI_ARROW.render(graphics, 82, 40);
					AllGuiTextures.JEI_SHADOW.render(graphics, 28, 52);
					graphics.drawString(font, engine.consumption, 5, 40, 0x888888, false);
					graphics.drawString(font, engine.stressMultiplier, 125, 41, 0x888888, false);
					graphics.drawString(font, engine.speed, 85, 33, 0x888888, false);
					graphics.drawString(font, engine.stress, 81, 50, 0x888888, false);
					animation.withEngine(engine.type).draw(graphics, 47, 62);
					AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 40, 15);
				})
				.build();
	}

	public static List<FuelRecipe> getRecipes(RegistryAccess registryAccess) {
		Optional<Registry<FuelType>> registry = registryAccess.registry(CDGRegistries.FUEL_TYPE);
		if (registry.isEmpty()) {
			return List.of();
		}

		List<EngineTypes> enabledEngines = getEnabledEngines();
		if (enabledEngines.isEmpty()) {
			return List.of();
		}

		Registry<FuelType> fuels = registry.get();
		List<FuelRecipe> recipes = new ArrayList<>(fuels.size());
		for (FuelType fuel : fuels) {
			List<EngineStats> engines = getEngineStats(fuel, enabledEngines);
			if (engines.isEmpty()) {
				continue;
			}
			addFuelRecipe(recipes, fuel, engines);
		}
		return recipes;
	}

	public static void registerCatalysts(IRecipeCatalystRegistration registration) {
		for (EngineTypes engine : EngineTypes.values()) {
			if (engine.enabled()) {
				registration.addRecipeCatalyst(getEngineStack(engine), CmiJeiRecipeType.ENGINE_COMBUSTION);
			}
		}
	}

	private static List<EngineTypes> getEnabledEngines() {
		EngineTypes[] engineTypes = EngineTypes.values();
		List<EngineTypes> enabledEngines = new ArrayList<>(engineTypes.length);
		for (EngineTypes engine : engineTypes) {
			if (engine.enabled()) {
				enabledEngines.add(engine);
			}
		}
		return enabledEngines;
	}

	private static List<EngineStats> getEngineStats(FuelType fuel, List<EngineTypes> enabledEngines) {
		List<EngineStats> engines = new ArrayList<>(enabledEngines.size());
		for (EngineTypes engine : enabledEngines) {
			PerEngineProperties properties = fuel.getGenerated(engine);
			if (properties.speed() > 0) {
				engines.add(new EngineStats(engine, properties));
			}
		}
		return engines;
	}

	private static void addFuelRecipe(List<FuelRecipe> recipes, FuelType fuel, List<EngineStats> engines) {
		int fluidCount = fuel.fluid().size();
		List<FluidStack> fluids = new ArrayList<>(fluidCount);
		List<ItemStack> buckets = new ArrayList<>(fluidCount);
		Set<Fluid> seenFluids = new HashSet<>();
		Set<Item> seenBuckets = new HashSet<>();

		for (Holder<Fluid> holder : fuel.fluid()) {
			Fluid fluid = holder.value();
			if (fluid == Fluids.EMPTY) {
				continue;
			}
			if (fluid instanceof FlowingFluid flowing) {
				fluid = flowing.getSource();
			}
			if (!seenFluids.add(fluid)) {
				continue;
			}

			fluids.add(new FluidStack(fluid, FluidType.BUCKET_VOLUME));
			Item bucket = fluid.getBucket();
			if (bucket != Items.AIR && seenBuckets.add(bucket)) {
				buckets.add(bucket.getDefaultInstance());
			}
		}

		if (!fluids.isEmpty()) {
			recipes.add(new FuelRecipe(fluids, buckets, engines));
		}
	}

	private static ItemStack getEngineStack(EngineTypes engine) {
		return switch (engine) {
			case NORMAL -> CDGBlocks.DIESEL_ENGINE.asStack();
			case MODULAR -> CDGBlocks.MODULAR_DIESEL_ENGINE.asStack();
			case HUGE -> CDGBlocks.HUGE_DIESEL_ENGINE.asStack();
		};
	}

	public static class FuelRecipe {
		private final List<FluidStack> fluids;
		private final List<ItemStack> buckets;
		private final List<EngineStats> engines;

		private FuelRecipe(List<FluidStack> fluids, List<ItemStack> buckets, List<EngineStats> engines) {
			this.fluids = List.copyOf(fluids);
			this.buckets = List.copyOf(buckets);
			this.engines = List.copyOf(engines);
		}

		private EngineStats currentEngine() {
			int index = Math.floorMod(AnimationTickHolder.getTicks() / SharedConstants.TICKS_PER_SECOND, engines.size());
			return engines.get(index);
		}
	}

	private static class EngineStats {
		private final EngineTypes type;
		private final Component speed;
		private final Component stress;
		private final Component stressMultiplier;
		private final Component consumption;

		private EngineStats(EngineTypes type, PerEngineProperties properties) {
			this.type = type;
			float rpm = properties.speed();
			float capacity = properties.strength();
			speed = CreateLang.number(rpm).component()
					.append(Component.translatable("create.generic.unit.rpm"));
			stress = CreateLang.number(capacity).component()
					.append(Component.translatable("create.generic.unit.stress"));
			stressMultiplier = CreateLang.number(capacity / rpm).component()
					.append("x").append(Component.translatable("create.generic.unit.rpm"));
			consumption = CreateLang.number(properties.burn() * SharedConstants.TICKS_PER_SECOND).component()
					.append(Component.translatable("createdieselgenerators.generic.unit.mbps"));
		}
	}
}