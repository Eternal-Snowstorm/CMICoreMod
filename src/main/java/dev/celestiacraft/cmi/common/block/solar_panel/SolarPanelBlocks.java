package dev.celestiacraft.cmi.common.block.solar_panel;

import dev.celestiacraft.cmi.Cmi;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.eventbus.api.IEventBus;

public class SolarPanelBlocks {
	public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Cmi.MODID);
	public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES = new TileEntityTypeDeferredRegister(Cmi.MODID);

	public static final BlockRegistryObject<SolarPanelBlock, BlockItem> SOLAR_PANEL = BLOCKS.register("solar_panel", () -> {
		return new SolarPanelBlock(SolarPanelBlockTypes.SOLAR_PANEL, SolarPanelBlock.properties());
	});

	public static final TileEntityTypeRegistryObject<SolarPanelBlockEntity> SOLAR_PANEL_TILE = TILE_ENTITY_TYPES.register(
			SOLAR_PANEL, SolarPanelBlockEntity::new, TileEntityMekanism::tickServer, TileEntityMekanism::tickClient);

	private SolarPanelBlocks() {
	}

	// 注册方块与方块实体类型
	public static void register(IEventBus bus) {
		BLOCKS.register(bus);
		TILE_ENTITY_TYPES.register(bus);
	}
}
