package dev.celestiacraft.cmi.common.block.solar_panel;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import mekanism.common.block.attribute.AttributeState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class SolarPanelPortState implements AttributeState {
	private static final Map<Direction, BooleanProperty> PORTS = new EnumMap<>(Direction.class);

	static {
		PORTS.put(Direction.NORTH, BooleanProperty.create("port_north"));
		PORTS.put(Direction.EAST, BooleanProperty.create("port_east"));
		PORTS.put(Direction.SOUTH, BooleanProperty.create("port_south"));
		PORTS.put(Direction.WEST, BooleanProperty.create("port_west"));
	}

	@Override
	public BlockState copyStateData(BlockState oldState, BlockState newState) {
		for (BooleanProperty property : PORTS.values()) {
			if (oldState.hasProperty(property) && newState.hasProperty(property)) {
				newState = newState.setValue(property, oldState.getValue(property));
			}
		}
		return newState;
	}

	@Override
	public void fillBlockStateContainer(Block block, List<Property<?>> properties) {
		properties.addAll(PORTS.values());
	}

	@Override
	public BlockState getDefaultState(BlockState state) {
		for (BooleanProperty property : PORTS.values()) {
			state = state.setValue(property, false);
		}
		return state;
	}

	// 取方向对应的输出口属性
	public static BooleanProperty property(Direction direction) {
		return PORTS.get(direction);
	}

	// 全部水平输出口属性
	public static Map<Direction, BooleanProperty> ports() {
		return Collections.unmodifiableMap(PORTS);
	}
}
