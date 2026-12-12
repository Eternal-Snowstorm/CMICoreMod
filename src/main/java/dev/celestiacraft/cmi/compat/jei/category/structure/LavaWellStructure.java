package dev.celestiacraft.cmi.compat.jei.category.structure;

import dev.celestiacraft.cmi.common.register.block.OtherBlocks;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.compat.jei.api.structure.WellStructure;
import dev.celestiacraft.cmi.utils.ModResources;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.shared.TinkerMaterials;

public class LavaWellStructure extends WellStructure {
	@Override
	protected BlockState getWell() {
		return WallBlocks.LAVA_WELL.get().defaultBlockState();
	}

	@Override
	protected BlockState getMaterial() {
		return TinkerMaterials.nahuatl.get().defaultBlockState();
	}

	@Override
	protected BlockState getFence() {
		return TinkerMaterials.nahuatl.getFence().defaultBlockState();
	}

	@Override
	protected BlockState getScaffold() {
		return OtherBlocks.NAHUATL_SCAFFOLD.get().defaultBlockState();
	}

	@Override
	protected BlockState getSlab() {
		return ModResources.NAHUATL_SLAB.defaultBlockState();
	}
}