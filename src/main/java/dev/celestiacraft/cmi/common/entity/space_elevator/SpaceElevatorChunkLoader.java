package dev.celestiacraft.cmi.common.entity.space_elevator;

import java.util.Comparator;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class SpaceElevatorChunkLoader {
	// 票据等级为 33 减 distance, 2 得实体 ticking, 0 得仅加载
	private static final int CENTER_TICKET_DISTANCE = 2;
	private static final int NEIGHBOR_TICKET_DISTANCE = 0;
	private static final TicketType<ChunkPos> ANCHOR_TICKET = TicketType.create("cmi_space_elevator_anchor", Comparator.comparingLong(ChunkPos::toLong), 400);

	private SpaceElevatorChunkLoader() {
	}

	// 强加载停泊点区块并弱加载周边八区块
	public static void hold(ServerLevel level, BlockPos anchorPos) {
		ChunkPos center = new ChunkPos(anchorPos);
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				ChunkPos chunkPos = new ChunkPos(center.x + offsetX, center.z + offsetZ);
				int distance = offsetX == 0 && offsetZ == 0 ? CENTER_TICKET_DISTANCE : NEIGHBOR_TICKET_DISTANCE;
				level.getChunkSource().addRegionTicket(ANCHOR_TICKET, chunkPos, distance, chunkPos);
			}
		}
	}

	// 立即把停泊点区块读入内存
	public static void loadCenter(ServerLevel level, BlockPos anchorPos) {
		ChunkPos center = new ChunkPos(anchorPos);
		level.getChunk(center.x, center.z);
	}

	// 释放停泊点及其周边持有的加载票据
	public static void release(ServerLevel level, BlockPos anchorPos) {
		ChunkPos center = new ChunkPos(anchorPos);
		for (int offsetX = -1; offsetX <= 1; offsetX++) {
			for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
				ChunkPos chunkPos = new ChunkPos(center.x + offsetX, center.z + offsetZ);
				int distance = offsetX == 0 && offsetZ == 0 ? CENTER_TICKET_DISTANCE : NEIGHBOR_TICKET_DISTANCE;
				level.getChunkSource().removeRegionTicket(ANCHOR_TICKET, chunkPos, distance, chunkPos);
			}
		}
	}
}
