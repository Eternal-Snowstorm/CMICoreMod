package dev.celestiacraft.cmi.compat.adastra;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.api.planets.PlanetApi;
import earth.terrarium.adastra.common.planets.AdAstraData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public class AdAstraSpaceElevatorTravelCompat {
	private static final int GROUND_BASE_LINK_RADIUS = 16;

	// 判断维度是否为任一行星记录的轨道维度
	public static boolean isOrbitDimension(ResourceKey<Level> dimension) {
		return findSurfaceDimension(dimension) != null;
	}

	// 由地面维度取对应轨道维度
	@Nullable
	public static ResourceKey<Level> findOrbitDimension(ResourceKey<Level> surfaceDimension) {
		Planet planet = PlanetApi.API.getPlanet(surfaceDimension);
		if (planet == null) {
			return null;
		}
		Optional<ResourceKey<Level>> orbitDimension = planet.orbit();
		if (orbitDimension.isEmpty()) {
			return null;
		}
		return orbitDimension.get();
	}

	// 由轨道维度反查对应地面维度
	@Nullable
	public static ResourceKey<Level> findSurfaceDimension(ResourceKey<Level> orbitDimension) {
		for (Planet planet : AdAstraData.planets().values()) {
			Optional<ResourceKey<Level>> orbit = planet.orbit();
			if (orbit.isEmpty()) {
				continue;
			}
			if (orbit.get().equals(orbitDimension)) {
				return planet.dimension();
			}
		}
		return null;
	}

	// 取地面维度对应的轨道服务端世界
	@Nullable
	public static ServerLevel getOrbitLevel(ServerLevel groundLevel) {
		ResourceKey<Level> orbitDimension = findOrbitDimension(groundLevel.dimension());
		if (orbitDimension == null) {
			return null;
		}
		return groundLevel.getServer().getLevel(orbitDimension);
	}

	// 取轨道维度对应的地面服务端世界
	@Nullable
	public static ServerLevel getSurfaceLevel(ServerLevel orbitLevel) {
		ResourceKey<Level> surfaceDimension = findSurfaceDimension(orbitLevel.dimension());
		if (surfaceDimension == null) {
			return null;
		}
		return orbitLevel.getServer().getLevel(surfaceDimension);
	}

	// 在地面锚点建好后补全与轨道站台的绑定
	public static void bindConstructedGroundAnchor(ServerLevel groundLevel, BlockPos groundAnchor) {
		ServerLevel orbitLevel = getOrbitLevel(groundLevel);
		if (orbitLevel == null) {
			return;
		}

		SpaceElevatorLinkHandler.LinkTarget exact = SpaceElevatorLinkHandler.findByGroundAnchor(orbitLevel, groundLevel.dimension(), groundAnchor);
		if (exact != null) {
			return;
		}

		SpaceElevatorLinkHandler.LinkTarget nearest = SpaceElevatorLinkHandler.findNearestByGroundBase(orbitLevel, groundLevel.dimension(), groundAnchor, GROUND_BASE_LINK_RADIUS);
		if (nearest != null) {
			SpaceElevatorLinkHandler.setGroundAnchor(orbitLevel, nearest.stationPos(), groundAnchor);
		}
	}

	// 按地面维度解析对应的轨道站台目标
	@Nullable
	public static TravelTarget resolveOrbitTarget(ServerLevel groundLevel, BlockPos groundAnchor) {
		ServerLevel orbitLevel = getOrbitLevel(groundLevel);
		if (orbitLevel == null) {
			return null;
		}

		SpaceElevatorLinkHandler.LinkTarget exact = SpaceElevatorLinkHandler.findByGroundAnchor(orbitLevel, groundLevel.dimension(), groundAnchor);
		if (exact != null) {
			return new TravelTarget(orbitLevel, exact.stationPos(), toOrbitDockAnchor(exact.orbitAnchor()));
		}

		bindConstructedGroundAnchor(groundLevel, groundAnchor);
		SpaceElevatorLinkHandler.LinkTarget rebound = SpaceElevatorLinkHandler.findByGroundAnchor(orbitLevel, groundLevel.dimension(), groundAnchor);
		if (rebound == null) {
			return null;
		}

		return new TravelTarget(orbitLevel, rebound.stationPos(), toOrbitDockAnchor(rebound.orbitAnchor()));
	}

	// 按轨道站台解析对应的地面锚点目标
	@Nullable
	public static TravelTarget resolveGroundTarget(ServerLevel orbitLevel, BlockPos orbitDockAnchor) {
		SpaceElevatorLinkHandler.LinkTarget link = SpaceElevatorLinkHandler.findByOrbitDockAnchor(orbitLevel, orbitDockAnchor);
		if (link == null || link.groundDimension() == null || link.groundAnchor() == null) {
			return null;
		}

		ServerLevel groundLevel = orbitLevel.getServer().getLevel(link.groundDimension());
		if (groundLevel == null) {
			return null;
		}

		return new TravelTarget(groundLevel, link.stationPos(), link.groundAnchor());
	}

	public static BlockPos toOrbitDockAnchor(BlockPos orbitAnchor) {
		return orbitAnchor;
	}

	public record TravelTarget(ServerLevel level, ChunkPos stationPos, BlockPos targetAnchor) {
	}
}
