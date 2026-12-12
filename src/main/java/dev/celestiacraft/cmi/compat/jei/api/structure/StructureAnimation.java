package dev.celestiacraft.cmi.compat.jei.api.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public abstract class StructureAnimation extends AnimatedKinetics {
	protected void prepare(@NotNull GuiGraphics graphics, int offsetX, int offsetY) {
		PoseStack stack = graphics.pose();

		stack.pushPose();
		stack.translate(offsetX, offsetY, 100.0F);
		stack.mulPose(Axis.XP.rotationDegrees(-15.5F));
		stack.mulPose(Axis.YP.rotationDegrees(22.5F));
	}

	protected void renderBlock(@NotNull GuiGraphics graphics, BlockState state, float x, float y, float z, int scale) {
		defaultBlockElement(state)
				.atLocal(x, y, z)
				.scale(scale)
				.render(graphics);
	}

	protected void finish(@NotNull GuiGraphics graphics) {
		graphics.pose().popPose();
	}
}