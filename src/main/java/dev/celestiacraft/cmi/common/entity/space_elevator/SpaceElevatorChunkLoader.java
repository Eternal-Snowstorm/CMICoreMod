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
	private static final List<ForcedChunk> FORCED_CHUNKS = new ArrayList<>();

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
		ChunkPos chunkPos = new ChunkPos(anchorPos);
		for (ForcedChunk forced : FORCED_CHUNKS) {
			if (forced.level != level || !forced.pos.equals(chunkPos)) {
				continue;
			}
			forced.remainingTicks = FORCED_RELEASE_DELAY_TICKS;
			return;
		}
		level.setChunkForced(chunkPos.x, chunkPos.z, true);
		FORCED_CHUNKS.add(new ForcedChunk(level, chunkPos));
	}

	// 每 tick 递减强制加载计时, 到期释放
	private static void tickForcedChunks() {
		for (int index = FORCED_CHUNKS.size() - 1; index >= 0; index--) {
			ForcedChunk forced = FORCED_CHUNKS.get(index);
			forced.remainingTicks--;
			if (forced.remainingTicks > 0) {
				continue;
			}
			forced.level.setChunkForced(forced.pos.x, forced.pos.z, false);
			FORCED_CHUNKS.remove(index);
		}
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

	// 释放锚点票据并从落盘索引中销账
	public static void releaseFlightAnchor(ServerLevel level, BlockPos anchorPos) {
		releaseAnchor(level, anchorPos);
		SpaceElevatorFlightRegistry.untrack(level, anchorPos);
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

	// 记录一个待释放的强制加载区块与剩余计时
	private static class ForcedChunk {
		private final ServerLevel level;
		private final ChunkPos pos;
		private int remainingTicks = FORCED_RELEASE_DELAY_TICKS;

		// 记录目标维度与区块, 计时从构造时开始
		private ForcedChunk(ServerLevel level, ChunkPos pos) {
			this.level = level;
			this.pos = pos;
		}
	}
}
