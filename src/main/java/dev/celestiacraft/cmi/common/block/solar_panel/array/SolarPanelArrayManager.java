package dev.celestiacraft.cmi.common.block.solar_panel.array;

import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlockEntity;
import mekanism.api.math.FloatingLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SolarPanelArrayManager {
	public static final SolarPanelArrayManager INSTANCE = new SolarPanelArrayManager();

	private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

	private final Map<ResourceKey<Level>, LevelState> states = new HashMap<>();

	private SolarPanelArrayManager() {
	}

	// 面板加载后登记并请求重建
	public void onPanelLoaded(SolarPanelBlockEntity panel) {
		Level level = panel.getLevel();
		if (level == null || level.isClientSide) {
			return;
		}
		LevelState state = getState(level);
		state.panels.put(panel.getBlockPos(), panel);
		state.dirty = true;
	}

	// 面板移除后注销并请求重建
	public void onPanelRemoved(SolarPanelBlockEntity panel) {
		Level level = panel.getLevel();
		if (level == null || level.isClientSide) {
			return;
		}
		ResourceKey<Level> key = level.dimension();
		LevelState state = states.get(key);
		if (state == null) {
			return;
		}
		state.panels.remove(panel.getBlockPos());
		state.dirty = true;
		if (state.panels.isEmpty()) {
			for (SolarPanelArray array : state.arrays.values()) {
				array.unbind();
			}
			state.arrays.clear();
			states.remove(key);
		}
	}

	// 邻居变化时标记需要重建
	public void requestRebuild(Level level) {
		if (level == null || level.isClientSide) {
			return;
		}
		getState(level).dirty = true;
	}

	// 每 tick 消费一次重建请求
	public void tick(Level level) {
		if (level == null || level.isClientSide) {
			return;
		}
		LevelState state = states.get(level.dimension());
		if (state == null || !state.dirty) {
			return;
		}
		state.dirty = false;
		rebuild(state);
	}

	// 按连通矩形重新划分组网
	private void rebuild(LevelState state) {
		List<OldGroup> oldGroups = snapshot(state);
		for (SolarPanelArray array : state.arrays.values()) {
			array.unbind();
		}
		state.arrays.clear();

		Map<BlockPos, SolarPanelBlockEntity> panels = state.panels;
		Set<BlockPos> visited = new HashSet<>();
		List<Set<BlockPos>> islands = new ArrayList<>();
		for (BlockPos pos : panels.keySet()) {
			if (visited.contains(pos)) {
				continue;
			}
			islands.add(floodFill(panels, pos, visited));
		}

		for (Set<BlockPos> island : islands) {
			boolean rectangular = isRectangle(island);
			List<Set<BlockPos>> chunks = new ArrayList<>();
			if (rectangular) {
				chunks.add(island);
			} else {
				for (BlockPos pos : island) {
					Set<BlockPos> single = new HashSet<>();
					single.add(pos);
					chunks.add(single);
				}
			}
			for (Set<BlockPos> chunk : chunks) {
				createArray(state, chunk, rectangular, oldGroups);
			}
		}

		for (SolarPanelArray array : state.arrays.values()) {
			for (SolarPanelBlockEntity panel : array.getPanels()) {
				panel.clearLoadedEnergy();
			}
		}
		for (OldGroup oldGroup : oldGroups) {
			for (SolarPanelBlockEntity panel : oldGroup.panels) {
				panel.clearLoadedEnergy();
			}
		}
	}

	// 生成一个组并分配能量
	private void createArray(LevelState state, Set<BlockPos> chunk, boolean rectangular, List<OldGroup> oldGroups) {
		List<SolarPanelBlockEntity> members = new ArrayList<>();
		for (BlockPos pos : chunk) {
			SolarPanelBlockEntity panel = state.panels.get(pos);
			if (panel != null) {
				members.add(panel);
			}
		}
		if (members.isEmpty()) {
			return;
		}
		SolarPanelArray array = new SolarPanelArray(chunk, members, rectangular);
		array.setEnergy(resolveEnergy(members, oldGroups));
		state.arrays.put(anchor(chunk), array);
	}

	// 旧组按成员交集比例分配, 并兼容首次加载的存档值
	private FloatingLong resolveEnergy(List<SolarPanelBlockEntity> members, List<OldGroup> oldGroups) {
		Set<BlockPos> positions = new HashSet<>();
		for (SolarPanelBlockEntity panel : members) {
			positions.add(panel.getBlockPos());
		}
		FloatingLong allocated = FloatingLong.ZERO;
		for (OldGroup oldGroup : oldGroups) {
			int intersection = 0;
			for (BlockPos pos : oldGroup.positions) {
				if (positions.contains(pos)) {
					intersection++;
				}
			}
			if (intersection == 0) {
				continue;
			}
			FloatingLong share = oldGroup.energy.multiply(intersection).divide(oldGroup.positions.size());
			allocated = allocated.add(share);
		}
		FloatingLong pending = FloatingLong.ZERO;
		for (SolarPanelBlockEntity panel : members) {
			FloatingLong loaded = panel.getLoadedEnergy();
			if (loaded != null) {
				pending = pending.max(loaded);
			}
		}
		return allocated.max(pending);
	}

	// 快照当前组的坐标与能量
	private List<OldGroup> snapshot(LevelState state) {
		List<OldGroup> groups = new ArrayList<>();
		for (SolarPanelArray array : state.arrays.values()) {
			groups.add(new OldGroup(array.getPositions(), array.getEnergy(), array.getPanels()));
		}
		return groups;
	}

	// 水平四邻接洪泛
	private Set<BlockPos> floodFill(Map<BlockPos, SolarPanelBlockEntity> panels, BlockPos start, Set<BlockPos> visited) {
		Set<BlockPos> group = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		queue.add(start);
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			if (!group.add(pos)) {
				continue;
			}
			visited.add(pos);
			for (Direction dir : HORIZONTAL) {
				BlockPos next = pos.relative(dir);
				if (panels.containsKey(next) && !group.contains(next)) {
					queue.add(next);
				}
			}
		}
		return group;
	}

	// 判断连通域是否填满外接矩形
	private boolean isRectangle(Set<BlockPos> island) {
		if (island.isEmpty()) {
			return false;
		}
		int minX = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxZ = Integer.MIN_VALUE;
		int y = 0;
		boolean first = true;
		for (BlockPos pos : island) {
			if (first) {
				y = pos.getY();
				first = false;
			} else if (pos.getY() != y) {
				return false;
			}
			minX = Math.min(minX, pos.getX());
			maxX = Math.max(maxX, pos.getX());
			minZ = Math.min(minZ, pos.getZ());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		long width = (long) maxX - minX + 1L;
		long depth = (long) maxZ - minZ + 1L;
		return width * depth == island.size();
	}

	// 组锚点取最小坐标
	private BlockPos anchor(Set<BlockPos> chunk) {
		BlockPos result = null;
		for (BlockPos pos : chunk) {
			if (result == null || pos.compareTo(result) < 0) {
				result = pos;
			}
		}
		if (result == null) {
			return BlockPos.ZERO;
		}
		return result;
	}

	// 取得或创建维度状态
	private LevelState getState(Level level) {
		return states.computeIfAbsent(level.dimension(), (key) -> {
			return new LevelState();
		});
	}

	private static class LevelState {
		private final Map<BlockPos, SolarPanelBlockEntity> panels = new HashMap<>();
		private final Map<BlockPos, SolarPanelArray> arrays = new HashMap<>();
		private boolean dirty;
	}

	private static class OldGroup {
		private final Set<BlockPos> positions;
		private final FloatingLong energy;
		private final List<SolarPanelBlockEntity> panels;

		private OldGroup(Set<BlockPos> positions, FloatingLong energy, List<SolarPanelBlockEntity> panels) {
			this.positions = positions;
			this.energy = energy;
			this.panels = panels;
		}
	}
}
