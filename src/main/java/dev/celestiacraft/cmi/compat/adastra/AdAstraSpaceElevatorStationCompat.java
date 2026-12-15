package dev.celestiacraft.cmi.compat.adastra;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.GeneralAstronauticPlatformBlock;
import dev.celestiacraft.cmi.common.register.block.SpaceElevatorBlocks;
import dev.celestiacraft.cmi.event.PlaceBlockInWorld;
import earth.terrarium.adastra.common.recipes.SpaceStationRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class AdAstraSpaceElevatorStationCompat {
	private static final int SPACE_STATION_Y = 100;
	private static final int BASE_RADIUS = 3;
	private static final Vec3i ORBIT_TOP_OFFSET = new Vec3i(0, -8, 0);

	public static void decorateOrbitStation(ServerLevel level, ChunkPos stationChunk) {
		if (!AdAstraSpaceElevatorTravelCompat.isOrbitDimension(level.dimension())) {
			return;
		}

		SpaceStationRecipe recipe = SpaceStationRecipe.getSpaceStation(level, level.dimension()).orElse(null);
		if (recipe == null) {
			return;
		}

		StructureTemplate structure = level.getStructureManager().getOrCreate(recipe.structure());
		BlockPos stationOrigin = BlockPos.containing(
				stationChunk.getMiddleBlockX() - (structure.getSize().getX() / 2.0f),
				SPACE_STATION_Y,
				stationChunk.getMiddleBlockZ() - (structure.getSize().getZ() / 2.0f)
		);
		BlockPos anchorCenter = stationOrigin.offset(structure.getSize().getX() / 2, -1, structure.getSize().getZ() / 2);
		BlockPos topPos = anchorCenter.offset(ORBIT_TOP_OFFSET);
		buildElevatorTerminal(level, anchorCenter, topPos);
		buildCargoPlatform(level, stationOrigin, structure.getSize());
		SpaceElevatorLinkHandler.setOrbitAnchor(level, stationChunk, topPos);
	}

	private static void buildElevatorTerminal(ServerLevel level, BlockPos centerPos, BlockPos topPos) {
		PlaceBlockInWorld.placeStructure(level, centerPos.getX() - BASE_RADIUS, centerPos.getY() - 7, centerPos.getZ() - BASE_RADIUS, Cmi.loadResource("space_elevator_terminal"));
		level.setBlockAndUpdate(topPos, SpaceElevatorBlocks.SPACE_ELEVATOR_TOP.getDefaultState());
	}

	// 在空间站顶端放置货运平台结构并其上生成通用航天平台
	private static void buildCargoPlatform(ServerLevel level, BlockPos stationOrigin, Vec3i stationSize) {
		ResourceLocation structureId = Cmi.loadResource("cargo_rocket_platform");
		StructureTemplate template = level.getStructureManager().get(structureId).orElse(null);
		if (template == null) {
			return;
		}
		Vec3i size = template.getSize();
		int centerX = stationOrigin.getX() + stationSize.getX() / 2;
		int centerZ = stationOrigin.getZ() + stationSize.getZ() / 2;
		BlockPos origin = new BlockPos(
				centerX - size.getX() / 2,
				stationOrigin.getY() + stationSize.getY(),
				centerZ - size.getZ() / 2
		);
		ensureStructureChunks(level, origin, size);
		PlaceBlockInWorld.placeStructure(level, origin.getX(), origin.getY(), origin.getZ(), structureId);
		BlockPos platformPos = new BlockPos(centerX, origin.getY() + size.getY(), centerZ);
		GeneralAstronauticPlatformBlock.placeSite(level, platformPos);
	}

	// 结构跨区块时先加载全部涉及区块, 避免放置缺块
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
}
