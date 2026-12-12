package dev.celestiacraft.cmi.compat.jei.api.structure;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.NotNull;

public abstract class WellStructure extends StructureAnimation {
	protected abstract BlockState getWell();

	protected abstract BlockState getMaterial();

	protected abstract BlockState getFence();

	protected abstract BlockState getScaffold();

	protected abstract BlockState getSlab();

	@Override
	public void draw(@NotNull GuiGraphics graphics, int offsetX, int offsetY) {
		prepare(graphics, offsetX, offsetY);

		int scale = 15;

		renderBlock(graphics, getWell(), 0.0F, 4.0F, 0.0F, scale);

		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (x == 0 && z == 0) {
					continue;
				}

				renderBlock(graphics, getMaterial(), x, 4.0F, z, scale);
			}
		}

		for (int y = 2; y <= 3; y++) {
			for (int x = -1; x <= 1; x += 2) {
				for (int z = -1; z <= 1; z += 2) {
					renderBlock(graphics, getFence(), x, y, z, scale);
				}
			}
		}

		for (int x = -1; x <= 1; x += 2) {
			for (int z = -1; z <= 1; z += 2) {
				renderBlock(graphics, getScaffold(), x, 1.0F, z, scale);
			}
		}

		BlockState slab = getSlab().setValue(SlabBlock.TYPE, SlabType.TOP);

		renderBlock(graphics, slab, 0.0F, 1.0F, -1.0F, scale);
		renderBlock(graphics, slab, 0.0F, 1.0F, 1.0F, scale);
		renderBlock(graphics, slab, -1.0F, 1.0F, 0.0F, scale);
		renderBlock(graphics, slab, 1.0F, 1.0F, 0.0F, scale);

		finish(graphics);
	}
}