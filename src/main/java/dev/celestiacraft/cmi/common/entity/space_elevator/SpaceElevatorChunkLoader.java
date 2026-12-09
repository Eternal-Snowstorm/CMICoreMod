package dev.celestiacraft.cmi.common.entity.space_elevator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cmi.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpaceElevatorChunkLoader {
	// 票据等级为 33 减 distance, 2 得实体 ticking, 0 得仅加载
	private static final int CENTER_TICKET_DISTANCE = 2;
	private static final int NEIGHBOR_TICKET_DISTANCE = 0;
	private static final int REFRESH_INTERVAL_TICKS = 20;
	// 到达后保持强制加载的时长, 让实体进入服务端 tick 列表
	private static final int FORCED_RELEASE_DELAY_TICKS = 200;
	// 1.20.1 的票据不会自动过期, 一律由句柄显式释放
	private static final TicketType<String> ANCHOR_TICKET = TicketType.create("cmi_space_elevator_anchor", String::compareTo);
	private static final Set<SpaceElevatorEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<SpaceElevatorEntity, Boolean>());
	private static final Set<CargoRocketEntity> TRACKED_ROCKETS = Collections.newSetFromMap(new WeakHashMap<CargoRocketEntity, Boolean>());
	private static final List<ForcedChunk> FORCED_CHUNKS = new ArrayList<>();

	// 统一日志出口, 避免调用方重复依赖日志器
	public static void log(String message, Object... args) {
		Cmi.LOGGER.info(message, args);
	}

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
			log("[SpaceElevator] 延长强制加载: 维度={} 区块={},{}", level.dimension().location(), chunkPos.x, chunkPos.z);
			return;
		}
		level.setChunkForced(chunkPos.x, chunkPos.z, true);
		FORCED_CHUNKS.add(new ForcedChunk(level, chunkPos));
		log("[SpaceElevator] 强制加载锚点: 维度={} 区块={},{} 持续={}tick", level.dimension().location(), chunkPos.x, chunkPos.z, FORCED_RELEASE_DELAY_TICKS);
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
			log("[SpaceElevator] 释放强制加载: 维度={} 区块={},{}", forced.level.dimension().location(), forced.pos.x, forced.pos.z);
		}
	}

	// 每 20 tick 校正票据, 同时推进强制加载计时
	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		tickForcedChunks();
		if (TRACKED.isEmpty() && TRACKED_ROCKETS.isEmpty()) {
			return;
		}
		if (event.getServer().getTickCount() % REFRESH_INTERVAL_TICKS != 0) {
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

	// 描述锚点区块的加载与实体 tick 状态
	public static String describeAnchorState(ServerLevel level, BlockPos anchorPos) {
		ChunkPos chunkPos = new ChunkPos(anchorPos);
		boolean loaded = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z) != null;
		boolean entityTicking = level.getChunkSource().chunkMap.getDistanceManager().inEntityTickingRange(chunkPos.toLong());
		return "维度=" + level.dimension().location() + " 区块=" + chunkPos.x + "," + chunkPos.z + " 已加载=" + loaded + " 实体tick=" + entityTicking;
	}

	// 申请一组加载票据并返回句柄
	public static String hold(ServerLevel level, BlockPos anchorPos) {
		String handle = UUID.randomUUID().toString();
		hold(level, anchorPos, handle);
		return handle;
	}

	// 用指定句柄申请一组加载票据, 中心强加载周边弱加载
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

	// 按句柄释放一组加载票据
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
