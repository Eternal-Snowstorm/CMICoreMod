package dev.celestiacraft.cmi.compat.jei.category.well;

import dev.celestiacraft.cmi.common.recipe.well.BlazeWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.LavaWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.SeaWaterWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.WaterWellRecipe;
import dev.celestiacraft.cmi.common.recipe.well.IWellRecipe;
import dev.celestiacraft.cmi.compat.jei.api.CmiGuiTextures;
import dev.celestiacraft.cmi.compat.jei.api.structure.WellStructure;
import dev.celestiacraft.cmi.compat.jei.category.structure.BlazeWellStructure;
import dev.celestiacraft.cmi.compat.jei.category.structure.LavaWellStructure;
import dev.celestiacraft.cmi.compat.jei.category.structure.WaterWellStructure;
import dev.celestiacraft.cmi.utils.ModResources;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import slimeknights.tconstruct.fluids.TinkerFluids;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class WellDisplays {
	private static final WellStructure WATER_STRUCTURE = new WaterWellStructure();
	private static final WellStructure LAVA_STRUCTURE = new LavaWellStructure();
	private static final WellStructure BLAZE_STRUCTURE = new BlazeWellStructure();

	private static final Map<Class<? extends IWellRecipe>, WellDisplay> DISPLAYS = Map.of(
			WaterWellRecipe.class, new WellDisplay(
					Fluids.WATER,
					Items.WATER_BUCKET.getDefaultInstance(),
					WATER_STRUCTURE,
					List.of(
							new WellAttachment(CmiGuiTextures.STRUCTURE, 101, 20, "jei.category.cmi.water_pump.complete")
					)
			),
			SeaWaterWellRecipe.class, new WellDisplay(
					ModResources.SEA_WATER.getFluid(),
					ModResources.SEA_WATER.getBucketStack(),
					WATER_STRUCTURE,
					List.of(
							new WellAttachment(CmiGuiTextures.STRUCTURE, 85, 20, "jei.category.cmi.water_pump.complete"),
							new WellAttachment(CmiGuiTextures.OCEAN, 101, 20, "jei.category.cmi.water_pump.ocean"),
							new WellAttachment(CmiGuiTextures.HEIGHT, 117, 20, "jei.category.cmi.water_pump.pos")
					)
			),
			LavaWellRecipe.class, new WellDisplay(
					Fluids.LAVA,
					Items.LAVA_BUCKET.getDefaultInstance(),
					LAVA_STRUCTURE,
					List.of(
							new WellAttachment(CmiGuiTextures.STRUCTURE, 93, 20, "jei.category.cmi.water_pump.complete"),
							new WellAttachment(CmiGuiTextures.NETHER, 109, 20, "jei.category.cmi.well.nether")
					)
			),
			BlazeWellRecipe.class, new WellDisplay(
					TinkerFluids.blazingBlood.get(),
					Objects.requireNonNull(TinkerFluids.blazingBlood.getBucket()).getDefaultInstance(),
					BLAZE_STRUCTURE,
					List.of(
							new WellAttachment(CmiGuiTextures.STRUCTURE, 85, 20, "jei.category.cmi.water_pump.complete"),
							new WellAttachment(CmiGuiTextures.NETHER, 101, 20, "jei.category.cmi.well.nether"),
							new WellAttachment(CmiGuiTextures.FORTRESS, 117, 20, "jei.category.cmi.well.fortress")
					)
			)
	);

	// 按配方类型取展示数据, 未登记的类型返回 null
	public static WellDisplay get(IWellRecipe recipe) {
		return DISPLAYS.get(recipe.getClass());
	}
}