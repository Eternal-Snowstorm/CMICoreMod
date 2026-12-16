package dev.celestiacraft.cmi.common.entity.space_elevator;

import com.teamresourceful.resourcefullib.common.utils.SaveHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SpaceElevatorFlightRegistry extends SaveHandler {
	private static final String DATA_NAME = "cmi_space_elevator_flights";
	private static final String ANCHORS_KEY = "Anchors";
	private static final String FLIGHTS_KEY = "Flights";

	// 全部电梯锚点
	private final Set<Long> anchors = new HashSet<>();
	// 飞行中的电梯锚点
	private final Set<Long> flights = new HashSet<>();

	// 从存档恢复锚点与飞行中锚点
	@Override
	public void loadData(CompoundTag tag) {
		anchors.clear();
		flights.clear();
		for (long anchor : tag.getLongArray(ANCHORS_KEY)) {
			anchors.add(anchor);
		}
		for (long anchor : tag.getLongArray(FLIGHTS_KEY)) {
			flights.add(anchor);
		}
	}

	// 写回锚点与飞行中锚点
	@Override
	public void saveData(CompoundTag tag) {
		tag.putLongArray(ANCHORS_KEY, toArray(anchors));
		tag.putLongArray(FLIGHTS_KEY, toArray(flights));
	}

	// 坐标集合转定长数组, 供写盘使用
	private static long[] toArray(Set<Long> values) {
		long[] result = new long[values.size()];
		int index = 0;
		for (long value : values) {
			result[index++] = value;
		}
		return result;
	}

	// 取当前维度的数据存储
	private static SpaceElevatorFlightRegistry read(ServerLevel level) {
		return read(level.getDataStorage(), SpaceElevatorFlightRegistry::new, DATA_NAME);
	}

	// 登记电梯锚点
	public static void track(ServerLevel level, BlockPos anchor) {
		SpaceElevatorFlightRegistry handler = read(level);
		if (handler.anchors.add(anchor.asLong())) {
			handler.setDirty();
		}
	}

	// 注销电梯锚点
	public static void untrack(ServerLevel level, BlockPos anchor) {
		SpaceElevatorFlightRegistry handler = read(level);
		if (handler.anchors.remove(anchor.asLong())) {
			handler.setDirty();
		}
	}

	// 登记飞行中的电梯锚点
	public static void trackFlight(ServerLevel level, BlockPos anchor) {
		SpaceElevatorFlightRegistry handler = read(level);
		if (handler.flights.add(anchor.asLong())) {
			handler.setDirty();
		}
	}

	// 注销飞行中的电梯锚点
	public static void untrackFlight(ServerLevel level, BlockPos anchor) {
		SpaceElevatorFlightRegistry handler = read(level);
		if (handler.flights.remove(anchor.asLong())) {
			handler.setDirty();
		}
	}

	// 取当前维度全部锚点快照
	public static List<BlockPos> getAnchors(ServerLevel level) {
		return toPosList(read(level).anchors);
	}

	// 取当前维度全部飞行中锚点快照
	public static List<BlockPos> getFlights(ServerLevel level) {
		return toPosList(read(level).flights);
	}

	// 坐标集合转坐标列表
	private static List<BlockPos> toPosList(Set<Long> values) {
		List<BlockPos> result = new ArrayList<>();
		for (long anchor : values) {
			result.add(BlockPos.of(anchor));
		}
		return result;
	}
}
