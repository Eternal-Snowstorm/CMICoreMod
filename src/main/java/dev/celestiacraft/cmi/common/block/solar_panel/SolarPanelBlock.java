package dev.celestiacraft.cmi.common.block.solar_panel;

import mekanism.common.block.prefab.BlockTile;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.function.UnaryOperator;

public class SolarPanelBlock extends BlockTile.BlockTileModel<SolarPanelBlockEntity, SolarPanelBlockType> {
	public SolarPanelBlock(SolarPanelBlockType type, UnaryOperator<BlockBehaviour.Properties> propertiesModifier) {
		super(type, propertiesModifier);
	}

	// 默认面板方块属性
	public static UnaryOperator<BlockBehaviour.Properties> properties() {
		return (properties) -> {
			return properties.mapColor(MapColor.COLOR_BLUE);
		};
	}
}
