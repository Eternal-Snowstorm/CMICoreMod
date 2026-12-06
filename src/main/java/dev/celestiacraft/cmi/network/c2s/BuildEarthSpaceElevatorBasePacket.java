package dev.celestiacraft.cmi.network.c2s;

import java.util.function.Supplier;
import java.util.HashSet;
import java.util.Set;

import com.mojang.authlib.GameProfile;

import dev.celestiacraft.cmi.common.recipe.space_elevator_base.SpaceElevatorBaseRecipe;
import dev.celestiacraft.cmi.compat.adastra.AdAstraSpaceElevatorCompat;
import dev.celestiacraft.cmi.compat.adastra.AdAstraSpaceElevatorStationCompat;
import dev.celestiacraft.cmi.compat.adastra.AdAstraSpaceElevatorTravelCompat;
import dev.celestiacraft.cmi.compat.adastra.SpaceElevatorBaseHandler;
import dev.celestiacraft.cmi.compat.adastra.SpaceElevatorLinkHandler;
import dev.celestiacraft.cmi.network.CmiNetwork;
import dev.celestiacraft.cmi.network.s2c.SyncSpaceElevatorBaseStatePacket;
import earth.terrarium.adastra.common.compat.argonauts.ArgonautsIntegration;
import earth.terrarium.adastra.common.handlers.base.SpaceStation;
import earth.terrarium.adastra.common.handlers.SpaceStationHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public class BuildEarthSpaceElevatorBasePacket {
	private final ResourceKey<Level> dimension;
	private final ChunkPos spaceStationPos;

	public BuildEarthSpaceElevatorBasePacket(ResourceKey<Level> dimension, ChunkPos spaceStationPos) {
		this.dimension = dimension;
		this.spaceStationPos = spaceStationPos;
	}

	public static void encode(BuildEarthSpaceElevatorBasePacket packet, FriendlyByteBuf buf) {
		buf.writeResourceKey(packet.dimension);
		buf.writeChunkPos(packet.spaceStationPos);
	}

	public static BuildEarthSpaceElevatorBasePacket decode(FriendlyByteBuf buf) {
		return new BuildEarthSpaceElevatorBasePacket(buf.readResourceKey(net.minecraft.core.registries.Registries.DIMENSION), buf.readChunkPos());
	}

	public static void handle(BuildEarthSpaceElevatorBasePacket packet, Supplier<NetworkEvent.Context> supplier) {
		NetworkEvent.Context context = supplier.get();
		context.enqueueWork(() -> {
			ServerPlayer player = context.getSender();
			if (player == null) {
				return;
			}

			ResourceKey<Level> surfaceDimension = AdAstraSpaceElevatorTravelCompat.findSurfaceDimension(packet.dimension);
			if (surfaceDimension == null) {
				return;
			}

			ServerLevel orbitLevel = player.server.getLevel(packet.dimension);
			if (orbitLevel == null) {
				return;
			}

			if (!surfaceDimension.equals(player.serverLevel().dimension())) {
				notifyPlayer(player, "text.cmi.space_elevator_base.need_earth_launch");
				return;
			}

			if (!isAllowed(player, orbitLevel, packet.spaceStationPos)) {
				return;
			}

			if (SpaceElevatorBaseHandler.hasBuiltStructure(orbitLevel, packet.spaceStationPos)) {
				CmiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncSpaceElevatorBaseStatePacket(packet.dimension, packet.spaceStationPos, true));
				notifyPlayer(player, "text.cmi.space_elevator_base.already_built");
				return;
			}

			SpaceElevatorBaseRecipe recipe = SpaceElevatorBaseRecipe.getRecipe(orbitLevel, packet.dimension);
			if (recipe == null) {
				return;
			}

			if (!AdAstraSpaceElevatorCompat.hasValidLaunchOrigin(player)) {
				notifyPlayer(player, "text.cmi.space_elevator_base.need_earth_launch");
				return;
			}

			if (!SpaceElevatorBaseRecipe.hasIngredients(player, recipe)) {
				notifyPlayer(player, "text.cmi.space_elevator_base.not_enough_materials");
				return;
			}

			BlockPos groundBasePos = AdAstraSpaceElevatorCompat.getLastLaunchOriginPos(player);
			if (!AdAstraSpaceElevatorCompat.buildSurfaceBaseFromLastLaunch(player, orbitLevel)) {
				notifyPlayer(player, "text.cmi.space_elevator_base.invalid_launch_position");
				return;
			}

			SpaceElevatorBaseRecipe.consumeIngredients(player, recipe);
			SpaceElevatorBaseHandler.markBaseBuilt(orbitLevel, packet.spaceStationPos);
			AdAstraSpaceElevatorStationCompat.decorateOrbitStation(orbitLevel, packet.spaceStationPos);
			if (groundBasePos != null) {
				SpaceElevatorLinkHandler.setGroundBase(orbitLevel, packet.spaceStationPos, surfaceDimension, groundBasePos);
			}
			CmiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncSpaceElevatorBaseStatePacket(packet.dimension, packet.spaceStationPos, true));
			notifyPlayer(player, "text.cmi.space_elevator_base.success");
		});
		context.setPacketHandled(true);
	}

	private static void notifyPlayer(ServerPlayer player, String translationKey) {
		Component message = Component.translatable(translationKey);
		player.displayClientMessage(message, false);
	}

	private static boolean isAllowed(ServerPlayer player, ServerLevel level, ChunkPos targetPos) {
		Set<SpaceStation> stations = new HashSet<>(SpaceStationHandler.getOwnedSpaceStations(player, level));

		if (!ArgonautsIntegration.argonautsLoaded()) {
			return stations.stream().anyMatch(station -> station.position().equals(targetPos));
		}

		for (GameProfile member : ArgonautsIntegration.getClientPartyMembers(player.getUUID())) {
			stations.addAll(SpaceStationHandler.getOwnedSpaceStations(member.getId(), level));
		}
		for (GameProfile member : ArgonautsIntegration.getClientGuildMembers(player.getUUID())) {
			stations.addAll(SpaceStationHandler.getOwnedSpaceStations(member.getId(), level));
		}

		return stations.stream().anyMatch((station) -> {
			return station.position().equals(targetPos);
		});
	}
}
