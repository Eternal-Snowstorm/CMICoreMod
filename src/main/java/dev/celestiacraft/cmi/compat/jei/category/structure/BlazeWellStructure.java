package dev.celestiacraft.cmi.compat.jei.category.structure;

import dev.celestiacraft.cmi.common.register.block.OtherBlocks;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.compat.jei.api.structure.WellStructure;
import dev.celestiacraft.cmi.utils.ModResources;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.shared.TinkerMaterials;

public class BlazeWellStructure extends WellStructure {
	@Override
	protected BlockState getWell() {
		return WallBlocks.BLAZING_BLOOD_WELL.get().defaultBlockState();
	}

	@Override
	protected BlockState getMaterial() {
		return TinkerMaterials.blazewood.get().defaultBlockState();
	}

	@Override
	protected BlockState getFence() {
		return TinkerMaterials.blazewood.getFence().defaultBlockState();
	}

	@Override
	protected BlockState getScaffold() {
		return OtherBlocks.BLAZEWOOD_SCAFFOLD.get().defaultBlockState();
	}

	@Override
	protected BlockState getSlab() {
		return ModResources.BLAZEWOOD_SLAB.defaultBlockState();
	}
}