package dev.celestiacraft.cmi.compat.jei.category.structure;

import blusunrize.immersiveengineering.common.blocks.wooden.TreatedWoodStyles;
import blusunrize.immersiveengineering.common.register.IEBlocks;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.compat.jei.api.structure.WellStructure;
import net.minecraft.world.level.block.state.BlockState;

public class WaterWellStructure extends WellStructure {
	@Override
	protected BlockState getWell() {
		return WallBlocks.WATER_WELL.get().defaultBlockState();
	}

	@Override
	protected BlockState getMaterial() {
		return IEBlocks.WoodenDecoration.TREATED_WOOD.get(TreatedWoodStyles.HORIZONTAL).defaultBlockState();
	}

	@Override
	protected BlockState getFence() {
		return IEBlocks.WoodenDecoration.TREATED_FENCE.get().defaultBlockState();
	}

	@Override
	protected BlockState getScaffold() {
		return IEBlocks.WoodenDecoration.TREATED_SCAFFOLDING.get().defaultBlockState();
	}

	@Override
	protected BlockState getSlab() {
		return IEBlocks.TO_SLAB.get(IEBlocks.WoodenDecoration.TREATED_WOOD.get(TreatedWoodStyles.HORIZONTAL).getId()).defaultBlockState();
	}
}