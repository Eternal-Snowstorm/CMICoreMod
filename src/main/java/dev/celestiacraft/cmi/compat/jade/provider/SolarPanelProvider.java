package dev.celestiacraft.cmi.compat.jade.provider;

import dev.celestiacraft.cmi.common.block.solar_panel.array.SolarPanelArray;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlockEntity;
import dev.celestiacraft.cmi.compat.jade.CmiType;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public enum SolarPanelProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	INSTANCE;

	private static final String TAG_PRODUCTION = "SolarPanelProduction";
	private static final String TAG_PANELS = "SolarPanelCount";
	private static final String TAG_ENERGY = "SolarPanelEnergy";
	private static final String TAG_CAPACITY = "SolarPanelCapacity";
	private static final String TAG_PORTS = "SolarPanelPorts";

	@Override
	public ResourceLocation getUid() {
		return CmiType.SOLAR_PANEL;
	}

	@Override
	public void appendServerData(CompoundTag data, BlockAccessor accessor) {
		if (!(accessor.getBlockEntity() instanceof SolarPanelBlockEntity panel)) {
			return;
		}
		SolarPanelArray array = panel.getArray();
		if (array == null) {
			data.putString(TAG_PRODUCTION, String.valueOf(panel.getProductionRate()));
			data.putInt(TAG_PANELS, 1);
			data.putString(TAG_ENERGY, String.valueOf(panel.getStoredEnergy()));
			data.putString(TAG_CAPACITY, String.valueOf(panel.getMaxStoredEnergy()));
			data.putString(TAG_PORTS, formatPorts(panel.getOutputSides()));
			return;
		}
		data.putString(TAG_PRODUCTION, String.valueOf(array.getCurrentProduction()));
		data.putInt(TAG_PANELS, array.getPanelCount());
		data.putString(TAG_ENERGY, String.valueOf(array.getEnergy()));
		data.putString(TAG_CAPACITY, String.valueOf(array.getCapacity()));
		data.putString(TAG_PORTS, formatPorts(panel.getOutputSides()));
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		CompoundTag data = accessor.getServerData();
		if (!data.contains(TAG_PRODUCTION)) {
			return;
		}
		tooltip.add(Component.translatable("jade.cmi.solar_panel.production",
				data.getString(TAG_PRODUCTION), data.getInt(TAG_PANELS)));
		tooltip.add(Component.translatable("jade.cmi.solar_panel.storage",
				data.getString(TAG_ENERGY), data.getString(TAG_CAPACITY)));
		tooltip.add(Component.translatable("jade.cmi.solar_panel.ports", data.getString(TAG_PORTS)));
	}

	// 输出面显示为方向名
	private static String formatPorts(Set<Direction> sides) {
		if (sides.isEmpty()) {
			return "-";
		}
		List<String> names = new ArrayList<>();
		for (Direction direction : sides) {
			names.add(direction.getName());
		}
		return String.join("/", names);
	}
}