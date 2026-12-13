package dev.celestiacraft.cmi.common.block.solar_panel;

import mekanism.common.block.attribute.AttributeCustomShape;
import mekanism.common.block.attribute.Attributes;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

public class SolarPanelBlockType extends BlockTypeTile<SolarPanelBlockEntity> {
	private static final VoxelShape PANEL_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D);

	public SolarPanelBlockType(Supplier<TileEntityTypeRegistryObject<SolarPanelBlockEntity>> tileEntityRegistrar) {
		super(tileEntityRegistrar, SolarPanelLang.DESCRIPTION_SOLAR_PANEL);
		add(Attributes.ACTIVE, new AttributeCustomShape(new VoxelShape[] {PANEL_SHAPE}), Attributes.AttributeMobSpawn.NEVER, new SolarPanelPortState());
	}
}
