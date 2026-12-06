package dev.celestiacraft.cmi.common.entity.space_elevator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import dev.celestiacraft.cmi.Cmi;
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
	// 1.20.1 的票据不会自动过期, 一律由句柄显式释放
	private static final TicketType<String> ANCHOR_TICKET = TicketType.create("cmi_space_elevator_anchor", String::compareTo);
	private static final Set<SpaceElevatorEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<SpaceElevatorEntity, Boolean>());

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

	// 每 20 tick 校正票据, 避免实体因区块降级停摆后无法自愈
	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || TRACKED.isEmpty()) {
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
}
