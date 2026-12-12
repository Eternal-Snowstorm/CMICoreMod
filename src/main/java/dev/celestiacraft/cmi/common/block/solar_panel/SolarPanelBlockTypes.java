package dev.celestiacraft.cmi.common.block.solar_panel;

public class SolarPanelBlockTypes {
	public static final SolarPanelBlockType SOLAR_PANEL;

	static {
		SOLAR_PANEL = new SolarPanelBlockType(() -> {
			return SolarPanelBlocks.SOLAR_PANEL_TILE;
		});
	}

	private SolarPanelBlockTypes() {
	}
}
