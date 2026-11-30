package dev.celestiacraft.cmi.client.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.SpaceElevatorBaseConsoleBlockEntity;
import dev.celestiacraft.cmi.common.block.space_elevator_top.SpaceElevatorTopBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cmi.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpaceElevatorCableRenderHandler {
	private static final int SCAN_INTERVAL_TICKS = 20;
	private static final int MAX_SCAN_RADIUS_CHUNKS = 12;
	private static final Map<ResourceKey<Level>, List<Site>> SITES = new HashMap<>();
	private static int scanTicks;

	private SpaceElevatorCableRenderHandler() {
	}

	// 定期刷新玩家周围已加载区块中的站点缓存
	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			SITES.clear();
			return;
		}
		scanTicks++;
		if (scanTicks < SCAN_INTERVAL_TICKS) {
			return;
		}
		scanTicks = 0;
		scanSites(minecraft, level);
	}

	// 扫描已加载区块, 记录基座与终端位置
	private static void scanSites(Minecraft minecraft, ClientLevel level) {
		int radius = Math.min(MAX_SCAN_RADIUS_CHUNKS, minecraft.options.getEffectiveRenderDistance());
		ChunkPos center = new ChunkPos(minecraft.player.blockPosition());
		List<Site> sites = new ArrayList<>();
		for (int offsetX = -radius; offsetX <= radius; offsetX++) {
			for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
				LevelChunk chunk = level.getChunkSource().getChunk(center.x + offsetX, center.z + offsetZ, ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					if (blockEntity instanceof SpaceElevatorBaseConsoleBlockEntity) {
						sites.add(new Site(blockEntity.getBlockPos().immutable(), false));
					} else if (blockEntity instanceof SpaceElevatorTopBlockEntity) {
						sites.add(new Site(blockEntity.getBlockPos().immutable(), true));
					}
				}
			}
		}
		SITES.put(level.dimension(), sites);
	}

	// 在方块层之后绘制站点常驻缆绳
	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			return;
		}
		List<Site> sites = SITES.get(level.dimension());
		if (sites == null || sites.isEmpty()) {
			return;
		}
		Vec3 cameraPos = event.getCamera().getPosition();
		PoseStack poseStack = event.getPoseStack();
		MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
		for (Site site : sites) {
			if (!SpaceElevatorCableRender.isWithinHorizontalRenderDistance(site.pos(), cameraPos)) {
				continue;
			}
			SpaceElevatorCableRender.renderCables(level, site.pos(), site.orbitSide(), poseStack, bufferSource, cameraPos);
		}
		bufferSource.endBatch(RenderType.leash());
	}

	private record Site(BlockPos pos, boolean orbitSide) {
	}
}
