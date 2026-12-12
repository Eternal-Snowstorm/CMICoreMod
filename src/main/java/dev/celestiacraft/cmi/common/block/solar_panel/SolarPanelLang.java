package dev.celestiacraft.cmi.common.block.solar_panel;

import mekanism.api.text.ILangEntry;

public enum SolarPanelLang implements ILangEntry {
	DESCRIPTION_SOLAR_PANEL("description.cmi.solar_panel");

	private final String key;

	SolarPanelLang(String key) {
		this.key = key;
	}

	@Override
	public String getTranslationKey() {
		return key;
	}
}
