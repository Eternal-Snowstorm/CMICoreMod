package dev.celestiacraft.cmi.common.entity.space_elevator;

import java.util.*;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cmi.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpaceElevatorChunkLoader {
	// 临时票据等级为 33 减 distance, 2 得实体 ticking, 0 得仅加载
	private static final int CENTER_TICKET_DISTANCE = 2;
	private static final int NEIGHBOR_TICKET_DISTANCE = 0;
	// 锚点常驻票据: 中心单区块实体 ticking, 飞行时周围八区块仅加载
	private static final int ANCHOR_CENTER_LEVEL = 31;
	private static final int ANCHOR_NEIGHBOR_LEVEL = 33;
	private static final int REFRESH_INTERVAL_TICKS = 20;
	// 到达后保持强制加载的时长, 让实体进入服务端 tick 列表
	private static final int FORCED_RELEASE_DELAY_TICKS = 200;
	// 1.20.1 的票据不会自动过期, 一律由句柄显式释放
	private static final TicketType<String> ANCHOR_TICKET = TicketType.create("cmi_space_elevator_anchor", String::compareTo);
	// 锚点票据句柄由坐标派生, 保证重复申请幂等
	private static final String ANCHOR_TICKET_PREFIX = "cmi_space_elevator_anchor:";
	private static final Set<SpaceElevatorEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());
	private static final Set<CargoRocketEntity> TRACKED_ROCKETS = Collections.newSetFromMap(new WeakHashMap<>());
	// 强制加载登记: 按维度与区块索引, 区分飞行保活与到达延迟
	private static final Map<ServerLevel, Map<Long, ForcedEntry>> FORCED_CHUNKS = new HashMap<>();

	// 登记需要持续持有停泊点票据的电梯
	public static void track(SpaceElevatorEntity elevator) {
		TRACKED.add(elevator);
	}

	// 注销不再需要票据的电梯
	public static void untrack(SpaceElevatorEntity elevator) {
		TRACKED.remove(elevator);
	}

	// 登记需要票据兜底的货运火箭
	public static void trackRocket(CargoRocketEntity rocket) {
		TRACKED_ROCKETS.add(rocket);
	}

	// 注销货运火箭的票据兜底
	public static void untrackRocket(CargoRocketEntity rocket) {
		TRACKED_ROCKETS.remove(rocket);
	}

	// 到达时强制加载锚点区块, 延迟释放保证实体进入 tick
	public static void forceLoadForArrival(ServerLevel level, BlockPos anchorPos) {
		ForcedEntry entry = getForcedEntry(level, anchorPos);
		entry.arrivalTicks = FORCED_RELEASE_DELAY_TICKS;
		applyForcedChunk(level, anchorPos, entry);
	}

	// 飞行期强制加载所在区块, 解除空维度实体 tick 冻结
	public static void holdFlightChunk(ServerLevel level, BlockPos pos) {
		ForcedEntry entry = getForcedEntry(level, pos);
		if (entry.flight) {
			return;
		}
		entry.flight = true;
		applyForcedChunk(level, pos, entry);
	}

	// 释放飞行期强制加载引用, 无其它引用时取消强制
	public static void releaseFlightChunk(ServerLevel level, BlockPos pos) {
		Map<Long, ForcedEntry> entries = FORCED_CHUNKS.get(level);
		if (entries == null) {
			return;
		}
		long key = new ChunkPos(pos).toLong();
		ForcedEntry entry = entries.get(key);
		if (entry == null || !entry.flight) {
			return;
		}
		entry.flight = false;
		dropForcedEntryIfIdle(level, entries, key);
	}

	// 每 tick 递减到达延迟计时, 到期且无飞行引用则释放
	private static void tickForcedChunks() {
		Iterator<Map.Entry<ServerLevel, Map<Long, ForcedEntry>>> levelIterator = FORCED_CHUNKS.entrySet().iterator();
		while (levelIterator.hasNext()) {
			Map.Entry<ServerLevel, Map<Long, ForcedEntry>> levelEntry = levelIterator.next();
			ServerLevel level = levelEntry.getKey();
			Map<Long, ForcedEntry> entries = levelEntry.getValue();
			Iterator<Map.Entry<Long, ForcedEntry>> iterator = entries.entrySet().iterator();
			while (iterator.hasNext()) {
				Map.Entry<Long, ForcedEntry> chunkEntry = iterator.next();
				ForcedEntry entry = chunkEntry.getValue();
				if (entry.arrivalTicks > 0) {
					entry.arrivalTicks--;
				}
				if (entry.flight || entry.arrivalTicks > 0) {
					continue;
				}
				iterator.remove();
				releaseOwnedChunk(level, chunkEntry.getKey(), entry);
			}
			if (entries.isEmpty()) {
				levelIterator.remove();
			}
		}
	}

	// 取或建立区块的强制加载条目
	private static ForcedEntry getForcedEntry(ServerLevel level, BlockPos pos) {
		Map<Long, ForcedEntry> entries = FORCED_CHUNKS.computeIfAbsent(level, key -> {
			return new HashMap<>();
		});
		long key = new ChunkPos(pos).toLong();
		return entries.computeIfAbsent(Long.valueOf(key), missing -> {
			return new ForcedEntry();
		});
	}

	// 向原版写入强制加载, 只认领自己加入的区块
	private static void applyForcedChunk(ServerLevel level, BlockPos pos, ForcedEntry entry) {
		ChunkPos chunkPos = new ChunkPos(pos);
		if (level.getForcedChunks().contains(chunkPos.toLong())) {
			return;
		}
		entry.owned = level.setChunkForced(chunkPos.x, chunkPos.z, true);
	}

	// 条目无引用时移除并释放本工具加入的强制区块
	private static void dropForcedEntryIfIdle(ServerLevel level, Map<Long, ForcedEntry> entries, long key) {
		ForcedEntry entry = entries.get(key);
		if (entry == null) {
			return;
		}
		if (entry.flight || entry.arrivalTicks > 0) {
			return;
		}
		entries.remove(key);
		releaseOwnedChunk(level, key, entry);
	}

	// 释放本工具加入的强制区块, 玩家手动强制的区块不撤销
	private static void releaseOwnedChunk(ServerLevel level, long key, ForcedEntry entry) {
		if (!entry.owned) {
			return;
		}
		ChunkPos chunkPos = new ChunkPos(key);
		level.setChunkForced(chunkPos.x, chunkPos.z, false);
	}

	// 维度卸载时丢弃该维度的强制加载登记
	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event) {
		if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
			return;
		}
		FORCED_CHUNKS.remove(serverLevel);
	}

	// 每 20 tick 校正票据并保活索引里的电梯
	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		tickForcedChunks();
		if (event.getServer().getTickCount() % REFRESH_INTERVAL_TICKS != 0) {
			return;
		}
		refreshTrackedElevators();
		refreshFlightAnchors(event.getServer());
	}

	// 校正内存中已登记的电梯与火箭票据
	private static void refreshTrackedElevators() {
		if (TRACKED.isEmpty() && TRACKED_ROCKETS.isEmpty()) {
			return;
		}
		for (SpaceElevatorEntity elevator : new ArrayList<>(TRACKED)) {
			if (elevator.isRemoved()) {
				TRACKED.remove(elevator);
				continue;
			}
			elevator.ensureAnchorChunks();
		}
		for (CargoRocketEntity rocket : new ArrayList<>(TRACKED_ROCKETS)) {
			if (rocket.isRemoved()) {
				TRACKED_ROCKETS.remove(rocket);
				continue;
			}
			rocket.ensureFlightChunks();
		}
	}

	// 按落盘索引保活全部电梯锚点, 重启与失联都能自愈
	private static void refreshFlightAnchors(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) {
			for (BlockPos anchor : SpaceElevatorFlightRegistry.getAnchors(level)) {
				refreshAnchor(level, anchor);
			}
			for (BlockPos anchor : SpaceElevatorFlightRegistry.getFlights(level)) {
				refreshFlightAnchor(level, anchor);
			}
		}
	}

	// 常驻保活锚点并校验方块, 失效则销账
	private static void refreshAnchor(ServerLevel level, BlockPos anchor) {
		holdAnchor(level, anchor, false);
		loadCenter(level, anchor);
		if (SpaceElevatorAnchors.isValidAnchor(level, anchor)) {
			return;
		}
		releaseFlightAnchor(level, anchor);
	}

	// 飞行锚点额外强制加载区块, 保证维度实体 tick 不被冻结
	private static void refreshFlightAnchor(ServerLevel level, BlockPos anchor) {
		holdAnchor(level, anchor, false);
		holdFlightChunk(level, anchor);
		loadCenter(level, anchor);
		if (SpaceElevatorAnchors.isValidAnchor(level, anchor)) {
			return;
		}
		releaseFlightAnchor(level, anchor);
	}

	// 由锚点坐标派生出稳定的票据句柄
	private static String anchorTicketId(BlockPos anchor) {
		return ANCHOR_TICKET_PREFIX + anchor.asLong();
	}

	// 取维度的票据管理器
	private static DistanceManager distanceManager(ServerLevel level) {
		return level.getChunkSource().chunkMap.getDistanceManager();
	}

	// 保活锚点: 中心区块实体 ticking, 可选弱加载周围八区块
	public static void holdAnchor(ServerLevel level, BlockPos anchorPos, boolean withNeighbors) {
		DistanceManager manager = distanceManager(level);
		String handle = anchorTicketId(anchorPos);
		ChunkPos center = new ChunkPos(anchorPos);
		manager.addTicket(ANCHOR_TICKET, center, ANCHOR_CENTER_LEVEL, handle);
		if (!withNeighbors) {
			return;
		}
		holdNeighbors(manager, center, handle);
	}

	// 给周围八个区块加仅加载票据
	private static void holdNeighbors(DistanceManager manager, ChunkPos center, String handle) {
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				if (offsetX == 0 && offsetZ == 0) {
					continue;
				}
				ChunkPos neighbor = new ChunkPos(center.x + offsetX, center.z + offsetZ);
				manager.addTicket(ANCHOR_TICKET, neighbor, ANCHOR_NEIGHBOR_LEVEL, handle);
			}
		}
	}

	// 释放锚点全部保活票据
	public static void releaseAnchor(ServerLevel level, BlockPos anchorPos) {
		DistanceManager manager = distanceManager(level);
		String handle = anchorTicketId(anchorPos);
		ChunkPos center = new ChunkPos(anchorPos);
		manager.removeTicket(ANCHOR_TICKET, center, ANCHOR_CENTER_LEVEL, handle);
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				if (offsetX == 0 && offsetZ == 0) {
					continue;
				}
				ChunkPos neighbor = new ChunkPos(center.x + offsetX, center.z + offsetZ);
				manager.removeTicket(ANCHOR_TICKET, neighbor, ANCHOR_NEIGHBOR_LEVEL, handle);
			}
		}
	}

	// 释放锚点票据与强制加载并从落盘索引中销账
	public static void releaseFlightAnchor(ServerLevel level, BlockPos anchorPos) {
		releaseAnchor(level, anchorPos);
		releaseFlightChunk(level, anchorPos);
		SpaceElevatorFlightRegistry.untrack(level, anchorPos);
		SpaceElevatorFlightRegistry.untrackFlight(level, anchorPos);
	}

	// 判断锚点区块是否已进入实体 tick 范围
	public static boolean isEntityTicking(ServerLevel level, BlockPos anchorPos) {
		ChunkPos chunkPos = new ChunkPos(anchorPos);
		return level.getChunkSource().chunkMap.getDistanceManager().inEntityTickingRange(chunkPos.toLong());
	}

	// 描述锚点区块的加载与实体 tick 状态
	public static String describeAnchorState(ServerLevel level, BlockPos anchorPos) {
		ChunkPos chunkPos = new ChunkPos(anchorPos);
		boolean loaded = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z) != null;
		boolean entityTicking = isEntityTicking(level, anchorPos);
		return "维度=" + level.dimension().location() + " 区块=" + chunkPos.x + "," + chunkPos.z + " 已加载=" + loaded + " 实体tick=" + entityTicking;
	}

	// 申请一组临时加载票据并返回句柄
	public static String hold(ServerLevel level, BlockPos anchorPos) {
		String handle = UUID.randomUUID().toString();
		hold(level, anchorPos, handle);
		return handle;
	}

	// 用指定句柄申请临时票据, 中心强加载周边弱加载
	public static void hold(ServerLevel level, BlockPos anchorPos, String handle) {
		ChunkPos center = new ChunkPos(anchorPos);
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				ChunkPos chunkPos = new ChunkPos(center.x + offsetX, center.z + offsetZ);
				int distance = offsetX == 0 && offsetZ == 0 ? CENTER_TICKET_DISTANCE : NEIGHBOR_TICKET_DISTANCE;
				level.getChunkSource().addRegionTicket(ANCHOR_TICKET, chunkPos, distance, handle);
			}
		}
	}

	// 按句柄释放临时票据
	public static void release(ServerLevel level, BlockPos anchorPos, String handle) {
		ChunkPos center = new ChunkPos(anchorPos);
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				ChunkPos chunkPos = new ChunkPos(center.x + offsetX, center.z + offsetZ);
				int distance = offsetX == 0 && offsetZ == 0 ? CENTER_TICKET_DISTANCE : NEIGHBOR_TICKET_DISTANCE;
				level.getChunkSource().removeRegionTicket(ANCHOR_TICKET, chunkPos, distance, handle);
			}
		}
	}

	// 立即把停泊点区块读入内存
	public static void loadCenter(ServerLevel level, BlockPos anchorPos) {
		ChunkPos center = new ChunkPos(anchorPos);
		level.getChunk(center.x, center.z);
	}

	// 用短期票据加载锚点区块并保证方块实体就绪
	public static void loadCenterHard(ServerLevel level, BlockPos anchorPos) {
		ChunkPos center = new ChunkPos(anchorPos);
		level.getChunkSource().addRegionTicket(TicketType.PORTAL, center, 1, anchorPos);
		level.getChunk(center.x, center.z);
	}

	// 一个强制加载条目: 飞行保活引用与到达延迟计时
	private static class ForcedEntry {
		private boolean flight;
		private int arrivalTicks;
		private boolean owned;
	}
}
