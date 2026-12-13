package dev.celestiacraft.cmi.compat.adastra;

import org.jetbrains.annotations.Nullable;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.SpaceElevatorBaseConsoleBlock;
import dev.celestiacraft.cmi.common.register.block.SpaceElevatorBlocks;
import dev.celestiacraft.cmi.event.PlaceBlockInWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class AdAstraSpaceElevatorCompat {
	private static final String ROOT_TAG = "CmiAdAstraSpaceElevator";
	private static final String LAST_LAUNCH_TAG = "LastLaunchOrigin";
	private static final Vec3i STRUCTURE_OFFSET = new Vec3i(-4, 0, -12);
	private static final Vec3i GROUND_CONSOLE_OFFSET = new Vec3i(0, 7, 0);

	// 清除玩家上一次的发射原点
	public static void clearLastLaunchOrigin(ServerPlayer player) {
		CompoundTag persistentData = player.getPersistentData();
		if (!persistentData.contains(ROOT_TAG, Tag.TAG_COMPOUND)) {
			return;
		}

		CompoundTag rootTag = persistentData.getCompound(ROOT_TAG);
		rootTag.remove(LAST_LAUNCH_TAG);
		persistentData.put(ROOT_TAG, rootTag);
	}

	// 只记录拥有轨道的行星表面发射原点
	public static void recordLaunchOrigin(ServerPlayer player, BlockPos pos, ResourceKey<Level> dimension) {
		if (dimension == null || AdAstraSpaceElevatorTravelCompat.findOrbitDimension(dimension) == null) {
			return;
		}

		CompoundTag persistentData = player.getPersistentData();
		CompoundTag rootTag = persistentData.getCompound(ROOT_TAG);
		CompoundTag launchOriginTag = new CompoundTag();

		launchOriginTag.putString("Dimension", dimension.location().toString());
		launchOriginTag.putInt("X", pos.getX());
		launchOriginTag.putInt("Y", pos.getY());
		launchOriginTag.putInt("Z", pos.getZ());

		rootTag.put(LAST_LAUNCH_TAG, launchOriginTag);
		persistentData.put(ROOT_TAG, rootTag);
	}

	// 是否仍持有可用的发射原点
	public static boolean hasValidLaunchOrigin(ServerPlayer player) {
		return getLastLaunchOrigin(player) != null;
	}

	// 取最近一次发射原点坐标, 无记录时为空
	@Nullable
	public static BlockPos getLastLaunchOriginPos(ServerPlayer player) {
		LaunchOrigin launchOrigin = getLastLaunchOrigin(player);
		if (launchOrigin == null) {
			return null;
		}
		return launchOrigin.pos();
	}

	// 用该行星表面的发射原点在对应轨道建造地面基站
	public static boolean buildSurfaceBaseFromLastLaunch(ServerPlayer player, ServerLevel orbitLevel) {
		LaunchOrigin launchOrigin = getLastLaunchOrigin(player);
		if (launchOrigin == null) {
			return false;
		}

		ResourceKey<Level> orbitDimension = AdAstraSpaceElevatorTravelCompat.findOrbitDimension(launchOrigin.dimension());
		if (orbitDimension == null || !orbitDimension.equals(orbitLevel.dimension())) {
			return false;
		}

		ServerLevel groundLevel = player.server.getLevel(launchOrigin.dimension());
		if (groundLevel == null) {
			return false;
		}

		groundLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(launchOrigin.pos()), 1, launchOrigin.pos());
		buildGroundBase(groundLevel, launchOrigin.pos());
		clearLastLaunchOrigin(player);
		return true;
	}

	// 读取玩家持久化数据中的发射原点
	@Nullable
	private static LaunchOrigin getLastLaunchOrigin(ServerPlayer player) {
		CompoundTag rootTag = player.getPersistentData().getCompound(ROOT_TAG);
		if (!rootTag.contains(LAST_LAUNCH_TAG, Tag.TAG_COMPOUND)) {
			return null;
		}

		CompoundTag launchOriginTag = rootTag.getCompound(LAST_LAUNCH_TAG);
		String dimensionId = launchOriginTag.getString("Dimension");
		if (dimensionId.isEmpty()) {
			return null;
		}

		ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimensionId));
		if (AdAstraSpaceElevatorTravelCompat.findOrbitDimension(dimension) == null) {
			return null;
		}

		return new LaunchOrigin(
				dimension,
				new BlockPos(
						launchOriginTag.getInt("X"),
						launchOriginTag.getInt("Y"),
						launchOriginTag.getInt("Z")
				)
		);
	}

	// 在发射原点铺设地面基站与基座控制台
	private static void buildGroundBase(ServerLevel level, BlockPos centerPos) {
		ResourceLocation structureId = Cmi.loadResource("space_elevator_base");
		StructureTemplate template = level.getStructureManager().get(structureId).orElse(null);
		BlockPos structureOrigin = centerPos.offset(STRUCTURE_OFFSET);
		if (template != null) {
			ensureStructureChunks(level, structureOrigin, template.getSize());
		}
		PlaceBlockInWorld.placeStructure(level, structureOrigin.getX(), structureOrigin.getY(), structureOrigin.getZ(), structureId);
		BlockPos consolePos = centerPos.offset(GROUND_CONSOLE_OFFSET);
		level.setBlockAndUpdate(consolePos, SpaceElevatorBlocks.SPACE_ELEVATOR_BASE_CONSOLE.getDefaultState());
		SpaceElevatorBaseConsoleBlock.deployStructure(level, consolePos);
	}

	// 按结构包围盒为全部区块加票, 避免跨区块放置缺块
	private static void ensureStructureChunks(ServerLevel level, BlockPos origin, Vec3i size) {
		int minChunkX = origin.getX() >> 4;
		int minChunkZ = origin.getZ() >> 4;
		int maxChunkX = (origin.getX() + size.getX() - 1) >> 4;
		int maxChunkZ = (origin.getZ() + size.getZ() - 1) >> 4;
		for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
			for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
				ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
				level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunkPos, 1, origin);
				level.getChunk(chunkX, chunkZ);
			}
		}
	}

	private record LaunchOrigin(ResourceKey<Level> dimension, BlockPos pos) {
	}
}
