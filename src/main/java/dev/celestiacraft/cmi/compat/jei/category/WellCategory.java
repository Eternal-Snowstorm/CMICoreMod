package dev.celestiacraft.cmi.compat.jei.category;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import dev.celestiacraft.cmi.api.client.CmiLang;
import dev.celestiacraft.cmi.common.recipe.well.IWellRecipe;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.compat.jei.api.CmiJeiRecipeType;
import dev.celestiacraft.cmi.compat.jei.category.well.WellAttachment;
import dev.celestiacraft.cmi.compat.jei.category.well.WellDisplay;
import dev.celestiacraft.cmi.compat.jei.category.well.WellDisplays;
import dev.celestiacraft.libs.compat.jei.api.SimpleJeiCategory;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;

import java.util.Collections;

public class WellCategory {
	private static final int OUTPUT_X = 150;
	private static final int OUTPUT_Y = 30;
	private static final int ARROW_X = 75;
	private static final int ARROW_Y = 36;
	private static final int STRUCTURE_X = 30;
	private static final int STRUCTURE_Y = 5;
	private static final int INFINITE = Integer.MAX_VALUE;

	public static SimpleJeiCategory<IWellRecipe> builder(IGuiHelper helper) {
		return SimpleJeiCategory.builder(CmiJeiRecipeType.WELL, helper)
				.setTitle(CmiLang.JeiLang.setTranCategoryTitle("well"))
				.setSize(178, 72)
				.setIcon(WallBlocks.WATER_WELL.asStack())
				.setBackground(0, 0)
				.setRecipe((builder, recipe, group) -> {
					WellDisplay display = WellDisplays.get(recipe);
					if (display == null) {
						return;
					}

					builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y)
							.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
							.addFluidStack(display.getOutput(), INFINITE)
							.addItemStack(display.getBucket());
				})
				.setTooltips((recipe, view, mouseX, mouseY) -> {
					WellDisplay display = WellDisplays.get(recipe);
					if (display == null) {
						return Collections.emptyList();
					}

					WellAttachment hovered = display.findHovered(mouseX, mouseY);
					if (hovered == null) {
						return Collections.emptyList();
					}

					return ImmutableList.of(Component.translatable(hovered.getTooltipKey()));
				})
				.setDraw((recipe, view, graphics, mouseX, mouseY) -> {
					WellDisplay display = WellDisplays.get(recipe);
					if (display == null) {
						return;
					}

					AllGuiTextures.JEI_LONG_ARROW.render(graphics, ARROW_X, ARROW_Y);
					for (WellAttachment attachment : display.getAttachments()) {
						attachment.render(graphics);
					}

					display.getStructure().draw(graphics, STRUCTURE_X, STRUCTURE_Y);
				})
				.build();
	}
}