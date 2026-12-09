package dev.celestiacraft.cmi.compat.jei.category;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import dev.celestiacraft.cmi.compat.jei.category.animations.AnimatedBeltGrinder;
import net.minecraft.client.gui.GuiGraphics;

public abstract class CmiSequencedAssemblySubCategory extends SequencedAssemblySubCategory {
	public CmiSequencedAssemblySubCategory(int width) {
		super(width);
	}

	public static class AssemblyGrinding extends CmiSequencedAssemblySubCategory {
		AnimatedBeltGrinder grinder;

		public AssemblyGrinding() {
			super(25);
			grinder = new AnimatedBeltGrinder();
		}

		@Override
		public void draw(SequencedRecipe<?> recipe, GuiGraphics graphics, double mouseX, double mouseY, int index) {
			PoseStack stack = graphics.pose();
			stack.pushPose();
			stack.translate(0, 51.5f, 0);
			stack.scale(0.6f, 0.6f, 0.6f);
			grinder.draw(graphics, getWidth() / 2, 30);
			stack.popPose();
		}
	}
}