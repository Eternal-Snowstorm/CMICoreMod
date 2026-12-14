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

	private final Set<Long> anchors = new HashSet<>();

	// 从存档恢复全部电梯锚点
	@Override
	public void loadData(CompoundTag tag) {
		anchors.clear();
		for (long anchor : tag.getLongArray(ANCHORS_KEY)) {
			anchors.add(anchor);
		}
	}

	// 写回全部电梯锚点
	@Override
	public void saveData(CompoundTag tag) {
		long[] values = new long[anchors.size()];
		int index = 0;
		for (long anchor : anchors) {
			values[index++] = anchor;
		}
		tag.putLongArray(ANCHORS_KEY, values);
	}

	private static SpaceElevatorFlightRegistry read(ServerLevel level) {
		return read(level.getDataStorage(), SpaceElevatorFlightRegistry::new, DATA_NAME);
	}

	// 登记一个处于飞行中的电梯锚点
	public static void track(ServerLevel level, BlockPos anchor) {
		SpaceElevatorFlightRegistry handler = read(level);
		if (handler.anchors.add(anchor.asLong())) {
			handler.setDirty();
		}
	}

	// 注销已结束飞行的电梯锚点
	public static void untrack(ServerLevel level, BlockPos anchor) {
		SpaceElevatorFlightRegistry handler = read(level);
		if (handler.anchors.remove(anchor.asLong())) {
			handler.setDirty();
		}
	}

	// 取当前维度全部飞行中锚点的快照
	public static List<BlockPos> getAnchors(ServerLevel level) {
		List<BlockPos> result = new ArrayList<>();
		for (long anchor : read(level).anchors) {
			result.add(BlockPos.of(anchor));
		}
		return result;
	}
}
