package dev.celestiacraft.cmi.compat.jei.category.structure;

import dev.celestiacraft.cmi.common.register.block.MachineBlocks;
import dev.celestiacraft.cmi.compat.jei.api.structure.StructureAnimation;
import dev.celestiacraft.cmi.utils.ModResources;
import dev.celestiacraft.libs.api.register.block.BasicBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.NotNull;

public class VoidDustCollectorStructure extends StructureAnimation {
	@Override
	public void draw(@NotNull GuiGraphics graphics, int offsetX, int offsetY) {
		prepare(graphics, offsetX, offsetY);

		int scale = 23;

		renderBlock(graphics, MachineBlocks.VOID_DUST_COLLECTOR.getDefaultState()
						.setValue(BasicBlock.LIT, true)
						.setValue(BasicBlock.HORIZONTAL_FACING, Direction.SOUTH),
				0.0F,
				1.0F,
				0.0F,
				scale
		);

		renderBlock(graphics, ModResources.VOID_SPRING.defaultBlockState(),
				0.0F,
				2.0F,
				0.0F,
				scale
		);

		finish(graphics);
	}
}