package dev.celestiacraft.cmi.common.entity.space_elevator;

import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.simibubi.create.AllTags;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.client.entity.SpaceElevatorClientEvents;
import dev.celestiacraft.cmi.client.gui.SpaceElevatorCargoUI;
import dev.celestiacraft.cmi.client.gui.SpaceElevatorUIFactory;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.SpaceElevatorBaseConsoleBlockEntity;
import dev.celestiacraft.cmi.common.feature.cargo.CargoItemContainer;
import dev.celestiacraft.cmi.common.register.CmiEntity;
import dev.celestiacraft.cmi.compat.adastra.AdAstraSpaceElevatorTravelCompat;
import dev.celestiacraft.cmi.compat.adastra.SpaceElevatorConstructionHandler;
import dev.celestiacraft.cmi.compat.adastra.SpaceElevatorLinkHandler;
import earth.terrarium.adastra.common.config.AdAstraConfig;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

import java.util.ArrayList;
import java.util.List;

public class SpaceElevatorEntity extends Entity implements GeoEntity, IUIHolder {
	private static final EntityDataAccessor<BlockPos> ANCHOR_POS = SynchedEntityData.defineId(SpaceElevatorEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Boolean> HAS_ANCHOR = SynchedEntityData.defineId(SpaceElevatorEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> TRANSPORT_STATE = SynchedEntityData.defineId(SpaceElevatorEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TRANSPORT_TICKS = SynchedEntityData.defineId(SpaceElevatorEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> AWAITING_UNLOAD = SynchedEntityData.defineId(SpaceElevatorEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> AUTO_UNLOAD = SynchedEntityData.defineId(SpaceElevatorEntity.class, EntityDataSerializers.BOOLEAN);

	private static final int STATE_IDLE = 0;
	private static final int STATE_COUNTDOWN_UP = 1;
	private static final int STATE_DEPART_UP = 2;
	private static final int STATE_ARRIVE_ORBIT = 3;
	private static final int STATE_COUNTDOWN_DOWN = 4;
	private static final int STATE_DEPART_DOWN = 5;
	private static final int STATE_ARRIVE_GROUND = 6;

	private static final double ORBIT_EXIT_Y_OFFSET = 4.02D;
	private static final int COUNTDOWN_TICKS = Rocket.COUNTDOWN_LENGTH;
	private static final double GROUND_ASCENT_BLOCKS_PER_TICK = 192.0D / 180.0D;
	private static final double ORBIT_APPROACH_DISTANCE = 96.0D;
	private static final int ORBIT_APPROACH_TICKS = 120;
	private static final double ORBIT_DESCENT_DISTANCE = 168.0D;
	private static final int ORBIT_DESCENT_TICKS = 160;
	private static final double GROUND_APPROACH_BLOCKS_PER_TICK = 104.0D / 124.0D;
	private static final double SEARCH_RADIUS = 2.5D;
	private static final double SEARCH_HEIGHT = 12.0D;
	private static final double CONFLICT_SEARCH_RADIUS = 3.5D;
	private static final double CONFLICT_SEARCH_HEIGHT = 256.0D;
	public static final int CARGO_ITEM_SLOTS = 60;
	public static final int CARGO_FLUID_CAPACITY = 64_000;
	public static final int MAX_PASSENGERS = 4;
	private static final double LAUNCH_FEEDBACK_RADIUS = 16.0D;
	private static final double SEAT_HALF_WIDTH = 0.25D;
	private static final double SEAT_HALF_LENGTH = 0.45D;
	private static final double SEAT_Y_OFFSET = -0.5D;
	private static final int WRENCH_STRIKE_REQUIRED = 5;
	private static final int WRENCH_STRIKE_WINDOW_TICKS = 60;

	private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
	private boolean startedTravelSound;
	private int lerpSteps;
	private double lerpX;
	private double lerpY;
	private double lerpZ;
	private double lerpYRot;
	private double lerpXRot;

	@Nullable
	private ResourceKey<Level> pendingDestinationDimension;
	@Nullable
	private BlockPos pendingDestinationAnchor;
	private boolean transferringToCounterpart;
	private int wrenchStrikeCount;
	private long lastWrenchStrikeTick;
	private boolean anchorChunksHeld;
	private boolean anchorNeighborsHeld;

	private final CargoItemContainer cargoItems = new CargoItemContainer(CARGO_ITEM_SLOTS);
	@Getter
	private final FluidTank cargoFluid = new FluidTank(CARGO_FLUID_CAPACITY) {
		@Override
		protected void onContentsChanged() {
			onCargoChanged();
		}
	};
	private LazyOptional<IItemHandler> cargoItemsCap = LazyOptional.empty();
	private LazyOptional<IFluidHandler> cargoFluidCap = LazyOptional.empty();

	public SpaceElevatorEntity(EntityType<? extends Entity> type, Level level) {
		super(type, level);
		noCulling = true;
		rebuildCargoCaps();
		cargoItems.addListener(container -> onCargoChanged());
	}

	public void setAnchor(BlockPos anchorPos) {
		setAnchor(anchorPos, true);
	}

	private void setAnchor(BlockPos anchorPos, boolean snapNow) {
		entityData.set(ANCHOR_POS, anchorPos.immutable());
		entityData.set(HAS_ANCHOR, true);
		if (snapNow) {
			snapToAnchor();
		}
	}

	public boolean hasAnchor() {
		return entityData.get(HAS_ANCHOR);
	}

	public BlockPos getAnchor() {
		return entityData.get(ANCHOR_POS);
	}

	public boolean isAnchoredTo(BlockPos pos) {
		return hasAnchor() && getAnchor().equals(pos);
	}

	public boolean requestLaunch(ServerPlayer player) {
		return beginLaunch(player, true);
	}

	// 红石信号触发的无人发射
	public boolean requestLaunchByRedstone() {
		return beginLaunch(null, false);
	}

	// 玩家触发时校验驾驶员, 红石触发时允许无人
	private boolean beginLaunch(@Nullable ServerPlayer initiator, boolean requireDriver) {
		if (!hasAnchor() || isTransporting() || !(level() instanceof ServerLevel serverLevel)) {
			return false;
		}
		if (requireDriver && getFirstPassenger() != initiator) {
			return false;
		}

		AdAstraSpaceElevatorTravelCompat.TravelTarget target = isOrbitSide()
				? AdAstraSpaceElevatorTravelCompat.resolveGroundTarget(serverLevel, getAnchor())
				: AdAstraSpaceElevatorTravelCompat.resolveOrbitTarget(serverLevel, getAnchor());
		if (target == null) {
			notifyLaunchFailure(initiator, "text.cmi.space_elevator.no_link");
			return false;
		}

		// 上行与下行都由地面基座供能, 轨道端只负责放行
		ServerLevel groundLevel = isOrbitSide() ? target.level() : serverLevel;
		BlockPos groundAnchor = isOrbitSide() ? target.targetAnchor() : getAnchor();
		SpaceElevatorChunkLoader.loadCenterHard(groundLevel, groundAnchor);
		IElevatorEnergyAnchor energySource = SpaceElevatorAnchors.findEnergySource(groundLevel, groundAnchor);
		if (energySource == null) {
			notifyLaunchFailure(initiator, "text.cmi.space_elevator.no_console");
			return false;
		}
		int launchCost = SpaceElevatorAnchors.getLaunchEnergyCost(energySource);
		if (SpaceElevatorAnchors.getEnergyStored(energySource) < launchCost) {
			notifyLaunchFailure(initiator, "text.cmi.space_elevator.not_enough_energy");
			return false;
		}

		SpaceElevatorChunkLoader.loadCenterHard(target.level(), target.targetAnchor());
		SpaceElevatorEntity counterpart = findElevator(target.level(), target.targetAnchor());
		if (counterpart != null && (counterpart.isTransporting() || !counterpart.getPassengers().isEmpty())) {
			notifyLaunchFailure(initiator, "text.cmi.space_elevator.spawn_failed");
			return false;
		}

		if (!SpaceElevatorAnchors.consumeLaunchEnergy(energySource)) {
			notifyLaunchFailure(initiator, "text.cmi.space_elevator.not_enough_energy");
			return false;
		}

		pendingDestinationDimension = target.level().dimension();
		pendingDestinationAnchor = target.targetAnchor().immutable();
		if (isOrbitSide()) {
			SpaceElevatorAnchors.onElevatorDeparting(serverLevel, getAnchor());
		}
		beginState(isOrbitSide() ? STATE_DEPART_DOWN : STATE_DEPART_UP);
		ensureAnchorChunks();
		Cmi.LOGGER.info("[太空电梯] 出发: 维度={} 锚点={} 目标维度={} 目标锚点={}",
				serverLevel.dimension().location(), getAnchor(), target.level().dimension().location(), target.targetAnchor());
		return true;
	}

	// 失败提示优先发给触发者, 红石触发时发给附近玩家
	private void notifyLaunchFailure(@Nullable ServerPlayer initiator, String translationKey) {
		if (initiator != null) {
			initiator.displayClientMessage(Component.translatable(translationKey), false);
			return;
		}
		if (!(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		AABB bounds = AABB.ofSize(Vec3.atCenterOf(getAnchor()), LAUNCH_FEEDBACK_RADIUS * 2.0D, LAUNCH_FEEDBACK_RADIUS * 2.0D, LAUNCH_FEEDBACK_RADIUS * 2.0D);
		for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, bounds)) {
			player.displayClientMessage(Component.translatable(translationKey), false);
		}
	}

	// 未加载时不判定锚点, 避免把区块拉回常驻
	private boolean isAnchorStillValid() {
		if (!(level() instanceof ServerLevel serverLevel)) {
			return SpaceElevatorAnchors.isValidAnchor(level(), getAnchor());
		}
		ChunkPos chunkPos = new ChunkPos(getAnchor());
		if (serverLevel.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z) == null) {
			return true;
		}
		return SpaceElevatorAnchors.isValidAnchor(serverLevel, getAnchor());
	}

	@Override
	public void tick() {
		super.tick();

		if (level().isClientSide()) {
			tickClientLerp();
			if (!isTransporting() && hasAnchor() && lerpSteps <= 0) {
				setDeltaMovement(Vec3.ZERO);
				snapToAnchor();
			}
			spawnCableParticlesClient();
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> {
				return () -> {
					SpaceElevatorClientEvents.tickTravelSound(this);
				};
			});
			return;
		}

		holdAnchorChunks();
		if (hasAnchor() && !isTransporting() && !isAnchorStillValid()) {
			discard();
			return;
		}

		if (hasAnchor() && tickCount % 10 == 0) {
			resolveAnchorConflict();
			if (!isAlive()) {
				return;
			}
		}

		if (isTransporting()) {
			tickTransport(false);
		} else if (hasAnchor()) {
			setDeltaMovement(Vec3.ZERO);
			snapToAnchor();
		}
	}

	private void tickClientLerp() {
		if (lerpSteps <= 0) {
			return;
		}

		double x = getX() + (lerpX - getX()) / lerpSteps;
		double y = getY() + (lerpY - getY()) / lerpSteps;
		double z = getZ() + (lerpZ - getZ()) / lerpSteps;
		float yRot = getYRot() + (float) Mth.wrapDegrees(lerpYRot - getYRot()) / lerpSteps;
		float xRot = getXRot() + (float) (lerpXRot - getXRot()) / lerpSteps;
		lerpSteps--;
		setPos(x, y, z);
		setRot(yRot, xRot);
	}

	private void tickTransport(boolean clientSide) {
		switch (getTransportState()) {
			case STATE_COUNTDOWN_UP ->
					tickCountdown(clientSide, STATE_DEPART_UP);
			case STATE_DEPART_UP ->
					tickDeparture(clientSide, getDockY(), getGroundTransferY(), getGroundDepartureTicks());
			case STATE_ARRIVE_ORBIT ->
					tickArrival(clientSide, getDockY() - ORBIT_APPROACH_DISTANCE, getDockY(), ORBIT_APPROACH_TICKS);
			case STATE_COUNTDOWN_DOWN ->
					tickCountdown(clientSide, STATE_DEPART_DOWN);
			case STATE_DEPART_DOWN ->
					tickDeparture(clientSide, getDockY(), getDockY() - ORBIT_DESCENT_DISTANCE, ORBIT_DESCENT_TICKS);
			case STATE_ARRIVE_GROUND ->
					tickArrival(clientSide, getGroundTransferY(), getDockY(), getGroundArrivalTicks());
			default -> {
			}
		}
	}

	// 点火倒计时阶段推进, 到点切换到对应的出发状态
	private void tickCountdown(boolean clientSide, int departureState) {
		if (clientSide) {
			return;
		}
		setTransportTicks(getTransportTicks() + 1);
		if (getTransportTicks() < COUNTDOWN_TICKS) {
			return;
		}
		beginState(departureState);
	}

	private void tickDeparture(boolean clientSide, double startY, double targetY, int duration) {
		moveAlongPath(startY, targetY, duration);
		if (clientSide) {
			return;
		}
		setTransportTicks(getTransportTicks() + 1);
		if (getTransportTicks() < duration) {
			return;
		}

		if (getTransportState() == STATE_DEPART_UP) {
			transferPassengerToOrbit();
		} else {
			transferPassengerToGround();
		}
	}

	private void tickArrival(boolean clientSide, double startY, double targetY, int duration) {
		moveAlongPath(startY, targetY, duration);
		if (clientSide) {
			return;
		}
		setTransportTicks(getTransportTicks() + 1);
		if (getTransportTicks() >= duration) {
			finishArrival();
		}
	}

	private void moveAlongPath(double startY, double targetY, int duration) {
		double deltaY = (targetY - startY) / duration;
		setDeltaMovement(0.0D, deltaY, 0.0D);
		move(MoverType.SELF, getDeltaMovement());
		if (getTransportTicks() + 1 >= duration) {
			setDeltaMovement(Vec3.ZERO);
		}
	}

	private void resolveAnchorConflict() {
		if (!(level() instanceof ServerLevel serverLevel) || !hasAnchor()) {
			return;
		}

		Vec3 center = Vec3.atCenterOf(getAnchor());
		AABB bounds = AABB.ofSize(center, CONFLICT_SEARCH_RADIUS * 2.0D, CONFLICT_SEARCH_HEIGHT, CONFLICT_SEARCH_RADIUS * 2.0D);
		List<SpaceElevatorEntity> elevators = serverLevel.getEntitiesOfClass(SpaceElevatorEntity.class, bounds, entity -> entity.isAlive() && entity.isAnchoredTo(getAnchor()));
		if (elevators.size() <= 1) {
			return;
		}

		SpaceElevatorEntity keep = elevators.get(0);
		for (SpaceElevatorEntity elevator : elevators) {
			if (shouldReplaceKeeper(keep, elevator)) {
				keep = elevator;
			}
		}
		keep.holdAnchorChunks();

		for (SpaceElevatorEntity elevator : elevators) {
			if (elevator == keep) {
				continue;
			}
			for (Entity passenger : new ArrayList<>(elevator.getPassengers())) {
				passenger.stopRiding();
			}
			elevator.discard();
		}

		if (keep != this) {
			discard();
		}
	}

	private static boolean shouldReplaceKeeper(SpaceElevatorEntity current, SpaceElevatorEntity candidate) {
		if (candidate.isTransporting() != current.isTransporting()) {
			return candidate.isTransporting();
		}
		boolean candHas = candidate.getFirstPassenger() != null;
		boolean currHas = current.getFirstPassenger() != null;
		if (candHas != currHas) {
			return candHas;
		}
		return candidate.getId() < current.getId();
	}

	private void transferPassengerToOrbit() {
		transferToDestination(STATE_ARRIVE_ORBIT, true);
	}

	private void transferPassengerToGround() {
		transferToDestination(STATE_ARRIVE_GROUND, false);
	}

	// 按原计划把电梯本体与乘客送到目标维度
	private void transferToDestination(int arrivalState, boolean toOrbit) {
		if (!(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		if (pendingDestinationDimension == null || pendingDestinationAnchor == null) {
			notifyPassengers("text.cmi.space_elevator.no_link");
			Cmi.LOGGER.warn("[太空电梯] 跨维度失败: 缺少目的地 维度={} 锚点={}",
					serverLevel.dimension().location(), getAnchor());
			resetToAnchor();
			return;
		}
		ServerLevel targetLevel = serverLevel.getServer().getLevel(pendingDestinationDimension);
		if (targetLevel == null) {
			notifyPassengers("text.cmi.space_elevator.no_link");
			Cmi.LOGGER.warn("[太空电梯] 跨维度失败: 目标维度不存在 {}",
					pendingDestinationDimension.location());
			resetToAnchor();
			return;
		}
		SpaceElevatorEntity counterpart = findOrCreateElevator(targetLevel, pendingDestinationAnchor, arrivalState);
		if (counterpart == null) {
			notifyPassengers("text.cmi.space_elevator.spawn_failed");
			Cmi.LOGGER.warn("[太空电梯] 跨维度失败: 目标端占用或创建失败 维度={} 锚点={}",
					targetLevel.dimension().location(), pendingDestinationAnchor);
			resetToAnchor();
			return;
		}
		Cmi.LOGGER.info("[太空电梯] 跨维度: {} -> {} 锚点={}",
				serverLevel.dimension().location(), targetLevel.dimension().location(), pendingDestinationAnchor);
		transferCargoTo(counterpart);
		if (!toOrbit) {
			counterpart.setAwaitingUnload(counterpart.hasCargo());
		}
		transferringToCounterpart = true;
		movePassengersToCounterpart(targetLevel, counterpart);
		clearTransport(false);
		SpaceElevatorChunkLoader.releaseFlightAnchor(serverLevel, getAnchor());
		discard();
	}

	// 把全体乘客搬到目标维度的同型电梯
	private void movePassengersToCounterpart(ServerLevel targetLevel, SpaceElevatorEntity counterpart) {
		List<Entity> passengers = new ArrayList<>(getPassengers());
		for (Entity passenger : passengers) {
			passenger.stopRiding();
			if (passenger instanceof ServerPlayer player) {
				player.teleportTo(targetLevel, counterpart.getX(), counterpart.getY() - 0.5D, counterpart.getZ(), player.getYRot(), player.getXRot());
			}
			passenger.startRiding(counterpart, true);
		}
	}

	// 向全体乘客广播同一条提示
	private void notifyPassengers(String translationKey) {
		for (Entity passenger : getPassengers()) {
			if (passenger instanceof ServerPlayer player) {
				player.displayClientMessage(Component.translatable(translationKey), false);
			}
		}
	}

	private void transferCargoTo(SpaceElevatorEntity target) {
		if (target == this) {
			return;
		}
		for (int i = 0; i < cargoItems.getContainerSize(); i++) {
			ItemStack stack = cargoItems.getItem(i);
			target.cargoItems.setItem(i, stack.copy());
			cargoItems.setItem(i, ItemStack.EMPTY);
		}
		FluidStack fluid = cargoFluid.getFluid().copy();
		target.cargoFluid.setFluid(fluid);
		cargoFluid.setFluid(FluidStack.EMPTY);
		target.setAutoUnload(isAutoUnload());
	}

	private void finishArrival() {
		snapToAnchor();
		List<Entity> passengers = new ArrayList<>(getPassengers());
		if (!passengers.isEmpty()) {
			Vec3 exitPos = findExitPosition();
			for (Entity passenger : passengers) {
				passenger.stopRiding();
				if (passenger instanceof ServerPlayer player) {
					player.teleportTo((ServerLevel) level(), exitPos.x, exitPos.y, exitPos.z, player.getYRot(), player.getXRot());
				}
			}
		}
		if (isOrbitSide() && level() instanceof ServerLevel serverLevel) {
			SpaceElevatorAnchors.onElevatorArrived(serverLevel, getAnchor());
		}
		Cmi.LOGGER.info("[太空电梯] 到达: 维度={} 锚点={}", level().dimension().location(), getAnchor());
		clearTransport();
		holdAnchorChunks();
	}

	private Vec3 findExitPosition() {
		if (!hasAnchor()) {
			return new Vec3(getX(), getY() + 0.15D, getZ());
		}
		if (isOrbitSide()) {
			return new Vec3(getAnchor().getX() + 0.5D, getAnchor().getY() + ORBIT_EXIT_Y_OFFSET, getAnchor().getZ() + 0.5D);
		}

		List<BlockPos> candidates = new ArrayList<>();
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			candidates.add(getAnchor().relative(direction));
		}
		candidates.add(getAnchor());

		for (BlockPos floorPos : candidates) {
			if (hasStandingRoom(floorPos)) {
				return new Vec3(floorPos.getX() + 0.5D, floorPos.getY() + 1.02D, floorPos.getZ() + 0.5D);
			}
		}
		return new Vec3(getX(), getY() + 0.15D, getZ());
	}

	private boolean hasStandingRoom(BlockPos pos) {
		BlockState state = level().getBlockState(pos);
		if (state.getCollisionShape(level(), pos).isEmpty()) {
			return false;
		}

		BlockPos bodyPos = pos.above();
		BlockPos headPos = pos.above(2);
		return level().getBlockState(bodyPos)
				.getCollisionShape(level(), bodyPos)
				.isEmpty()
				&& level().getBlockState(headPos)
				.getCollisionShape(level(), headPos)
				.isEmpty();
	}

	private void spawnCableParticlesClient() {
		int state = getTransportState();
		if (state == STATE_IDLE || tickCount % 2 != 0) {
			return;
		}

		Level level = level();
		for (int cableIndex = 0; cableIndex < SpaceElevatorCableGeometry.cableCount(); cableIndex++) {
			Vec3 offset = SpaceElevatorCableGeometry.cableOffset(cableIndex);
			level.addParticle(
					ParticleTypes.ELECTRIC_SPARK,
					getX() + offset.x,
					getY() + offset.y,
					getZ() + offset.z,
					Mth.nextDouble(level.random, -0.02D, 0.02D),
					Mth.nextDouble(level.random, -0.01D, 0.03D),
					Mth.nextDouble(level.random, -0.02D, 0.02D)
			);
		}
	}

	public boolean isTravelSoundStarted() {
		return startedTravelSound;
	}

	public void setTravelSoundStarted(boolean started) {
		startedTravelSound = started;
	}

	public boolean isFlightSoundActive() {
		int state = getTransportState();
		return state == STATE_DEPART_UP
				|| state == STATE_ARRIVE_ORBIT
				|| state == STATE_DEPART_DOWN
				|| state == STATE_ARRIVE_GROUND;
	}

	public boolean shouldRenderLaunchHud() {
		int state = getTransportState();
		return state == STATE_COUNTDOWN_UP
				|| state == STATE_DEPART_UP
				|| state == STATE_COUNTDOWN_DOWN
				|| state == STATE_DEPART_DOWN
				|| state == STATE_ARRIVE_GROUND;
	}

	public boolean isLaunchCountdownActive() {
		int state = getTransportState();
		return state == STATE_COUNTDOWN_UP || state == STATE_COUNTDOWN_DOWN;
	}

	public int getLaunchCountdownSeconds() {
		return Mth.ceil(Math.max(0, COUNTDOWN_TICKS - getTransportTicks()) / 20.0F);
	}

	public float getLaunchHudProgress() {
		return switch (getTransportState()) {
			case STATE_COUNTDOWN_UP -> getGroundHudProgress(getDockY());
			case STATE_DEPART_UP, STATE_ARRIVE_GROUND -> getGroundHudProgress(getY());
			case STATE_COUNTDOWN_DOWN, STATE_DEPART_DOWN -> 1.0F;
			default -> 0.0F;
		};
	}

	private float getGroundHudProgress(double currentY) {
		double minY = 100.0D;
		double maxY = getGroundTransferY();
		if (maxY <= minY) {
			return 0.0F;
		}
		return (float) ((Mth.clamp(currentY, minY, maxY) - minY) / (maxY - minY));
	}

	// 把运输状态转换为可读名称
	private static String describeState(int state) {
		return switch (state) {
			case STATE_IDLE -> "IDLE";
			case STATE_COUNTDOWN_UP -> "COUNTDOWN_UP";
			case STATE_DEPART_UP -> "DEPART_UP";
			case STATE_ARRIVE_ORBIT -> "ARRIVE_ORBIT";
			case STATE_COUNTDOWN_DOWN -> "COUNTDOWN_DOWN";
			case STATE_DEPART_DOWN -> "DEPART_DOWN";
			case STATE_ARRIVE_GROUND -> "ARRIVE_GROUND";
			default -> "UNKNOWN(" + state + ")";
		};
	}

	// 供外部日志读取当前运输状态名称
	public String describeCurrentState() {
		return describeState(getTransportState());
	}

	// 描述实体自身区块的加载状态
	private String describeSelfChunk() {
		if (!(level() instanceof ServerLevel serverLevel)) {
			return "客户端";
		}
		return SpaceElevatorChunkLoader.describeAnchorState(serverLevel, blockPosition());
	}

	private void beginState(int state) {
		int previousState = getTransportState();
		entityData.set(TRANSPORT_STATE, state);
		setTransportTicks(0);
		applyStateStartPosition(state);
		holdAnchorChunks();
		syncConsoleDisplayState();
	}

	private void applyStateStartPosition(int state) {
		if (!hasAnchor()) {
			return;
		}
		switch (state) {
			case STATE_COUNTDOWN_UP, STATE_COUNTDOWN_DOWN, STATE_IDLE -> snapToAnchor();
			case STATE_DEPART_UP, STATE_DEPART_DOWN -> setPos(getDockX(), getDockY(), getDockZ());
			case STATE_ARRIVE_ORBIT -> setPos(getDockX(), getDockY() - ORBIT_APPROACH_DISTANCE, getDockZ());
			case STATE_ARRIVE_GROUND -> setPos(getDockX(), getGroundTransferY(), getDockZ());
			default -> {
			}
		}
	}

	private void clearTransport() {
		clearTransport(true);
	}

	// 清空运输状态, 可选择是否写入控制台显示
	private void clearTransport(boolean syncDisplay) {
		entityData.set(TRANSPORT_STATE, STATE_IDLE);
		setTransportTicks(0);
		pendingDestinationDimension = null;
		pendingDestinationAnchor = null;
		releaseFlightHold();
		if (syncDisplay) {
			syncConsoleDisplayState();
		}
	}

	private void resetToAnchor() {
		clearTransport();
		holdAnchorChunks();
		if (hasAnchor()) {
			snapToAnchor();
		}
	}

	private int getTransportState() {
		return entityData.get(TRANSPORT_STATE);
	}

	private int getTransportTicks() {
		return entityData.get(TRANSPORT_TICKS);
	}

	private void setTransportTicks(int ticks) {
		entityData.set(TRANSPORT_TICKS, ticks);
	}

	private boolean isTransporting() {
		return getTransportState() != STATE_IDLE;
	}

	public boolean isCurrentlyTransporting() {
		return isTransporting();
	}

	public SpaceElevatorConsoleDisplayState getConsoleDisplayState() {
		return switch (getTransportState()) {
			case STATE_COUNTDOWN_UP, STATE_COUNTDOWN_DOWN -> SpaceElevatorConsoleDisplayState.COUNTDOWN;
			case STATE_DEPART_UP -> SpaceElevatorConsoleDisplayState.ASCENDING;
			case STATE_DEPART_DOWN, STATE_ARRIVE_ORBIT, STATE_ARRIVE_GROUND -> SpaceElevatorConsoleDisplayState.APPROACHING_STATION;
			case STATE_IDLE ->
					isOrbitSide() ? SpaceElevatorConsoleDisplayState.DOCKED : SpaceElevatorConsoleDisplayState.READY;
			default -> SpaceElevatorConsoleDisplayState.READY;
		};
	}

	private void syncConsoleDisplayState() {
		if (level() instanceof ServerLevel serverLevel && hasAnchor()) {
			SpaceElevatorLinkHandler.markElevatorDisplayState(serverLevel, getAnchor(), getConsoleDisplayState());
		}
	}

	private boolean isOrbitSide() {
		return AdAstraSpaceElevatorTravelCompat.isOrbitDimension(level().dimension());
	}

	private double getDockX() {
		return getAnchor().getX() + 0.5D;
	}

	private double getDockY() {
		double dockYOffset = isOrbitSide()
				? SpaceElevatorCableGeometry.ORBIT_DOCK_Y_OFFSET
				: SpaceElevatorCableGeometry.GROUND_DOCK_Y_OFFSET;
		return getAnchor().getY() + dockYOffset;
	}

	private double getDockZ() {
		return getAnchor().getZ() + 0.5D;
	}

	private double getGroundTransferY() {
		return Math.max(getDockY(), AdAstraConfig.atmosphereLeave);
	}

	private int getGroundDepartureTicks() {
		return Math.max(1, Mth.ceil((getGroundTransferY() - getDockY()) / GROUND_ASCENT_BLOCKS_PER_TICK));
	}

	private int getGroundArrivalTicks() {
		return Math.max(1, Mth.ceil((getGroundTransferY() - getDockY()) / GROUND_APPROACH_BLOCKS_PER_TICK));
	}

	private void snapToAnchor() {
		if (!hasAnchor()) {
			return;
		}
		setPos(getDockX(), getDockY(), getDockZ());
	}

	// 实体进入世界时重建锚点票据并同步控制台显示
	@Override
	public void onAddedToWorld() {
		super.onAddedToWorld();
		holdAnchorChunks();
		if (level() instanceof ServerLevel serverLevel) {
			SpaceElevatorChunkLoader.track(this);
			if (hasAnchor()) {
				SpaceElevatorFlightRegistry.track(serverLevel, getAnchor());
			}
		}
		syncConsoleDisplayState();
	}

	// 实体停止 tick 时只清本地标记, 票据由索引继续保活
	@Override
	public void onRemovedFromWorld() {
		super.onRemovedFromWorld();
		anchorChunksHeld = false;
		anchorNeighborsHeld = false;
	}

	// 按运输状态持锚点票据: 常态中心单区块, 飞行时弱加载周围八区块
	public void holdAnchorChunks() {
		if (!hasAnchor() || !(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean withNeighbors = isTransporting();
		if (withNeighbors) {
			SpaceElevatorFlightRegistry.trackFlight(serverLevel, getAnchor());
			SpaceElevatorChunkLoader.holdFlightChunk(serverLevel, getAnchor());
		}
		if (anchorChunksHeld && anchorNeighborsHeld == withNeighbors) {
			return;
		}
		if (anchorChunksHeld) {
			SpaceElevatorChunkLoader.releaseAnchor(serverLevel, getAnchor());
		}
		SpaceElevatorFlightRegistry.track(serverLevel, getAnchor());
		SpaceElevatorChunkLoader.holdAnchor(serverLevel, getAnchor(), withNeighbors);
		anchorChunksHeld = true;
		anchorNeighborsHeld = withNeighbors;
	}

	// 供 20 tick 兜底调用的等价入口
	public void ensureAnchorChunks() {
		holdAnchorChunks();
	}

	// 释放飞行期强制加载与飞行中锚点登记
	private void releaseFlightHold() {
		if (!hasAnchor() || !(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		SpaceElevatorChunkLoader.releaseFlightChunk(serverLevel, getAnchor());
		SpaceElevatorFlightRegistry.untrackFlight(serverLevel, getAnchor());
	}

	// 释放锚点保活票据并清本地标记
	private void releaseAnchorChunks() {
		if (hasAnchor() && level() instanceof ServerLevel serverLevel) {
			SpaceElevatorChunkLoader.releaseAnchor(serverLevel, getAnchor());
		}
		anchorChunksHeld = false;
		anchorNeighborsHeld = false;
	}

	@Nullable
	private static SpaceElevatorEntity findOrCreateElevator(ServerLevel level, BlockPos anchorPos, int arrivalState) {
		SpaceElevatorChunkLoader.loadCenterHard(level, anchorPos);
		SpaceElevatorEntity result = findElevator(level, anchorPos);
		if (result != null && (result.isTransporting() || !result.getPassengers().isEmpty())) {
			return null;
		}
		boolean created = false;
		if (result == null) {
			result = CmiEntity.SPACE_ELEVATOR.get().create(level);
			if (result == null) {
				return null;
			}
			result.setAnchor(anchorPos);
			result.beginState(arrivalState);
			result.holdAnchorChunks();
			SpaceElevatorChunkLoader.loadCenter(level, anchorPos);
			level.addFreshEntity(result);
		} else {
			result.beginState(arrivalState);
			result.holdAnchorChunks();
			SpaceElevatorChunkLoader.loadCenter(level, anchorPos);
		}
		SpaceElevatorLinkHandler.markElevatorPresent(level, anchorPos, true);
		SpaceElevatorChunkLoader.forceLoadForArrival(level, anchorPos);
		return result;
	}

	// 拆除时统一走完整清理, 归位与跨维度转移保持原语义
	@Override
	public void remove(@NotNull RemovalReason reason) {
		SpaceElevatorChunkLoader.untrack(this);
		releaseAnchorChunks();
		releaseFlightHold();
		if (level().isClientSide() || !hasAnchor() || !reason.shouldDestroy() || transferringToCounterpart) {
			super.remove(reason);
			return;
		}

		ServerLevel serverLevel = (ServerLevel) level();
		BlockPos anchorPos = getAnchor();
		ejectPassengers();
		super.remove(reason);
		if (findElevator(serverLevel, anchorPos) == null) {
			SpaceElevatorLinkHandler.markElevatorPresent(serverLevel, anchorPos, false);
			SpaceElevatorChunkLoader.releaseFlightAnchor(serverLevel, anchorPos);
		}
	}

	// 让所有乘员在移除前离舱, 避免乘客实体卡在已消失的电梯上
	public void ejectPassengers() {
		if (getPassengers().isEmpty()) {
			return;
		}
		for (Entity passenger : List.copyOf(getPassengers())) {
			passenger.stopRiding();
		}
	}

	@Nullable
	private static SpaceElevatorEntity findElevator(Level level, BlockPos anchorPos) {
		Vec3 center = Vec3.atCenterOf(anchorPos);
		AABB bounds = AABB.ofSize(center, SEARCH_RADIUS * 2.0D, SEARCH_HEIGHT, SEARCH_RADIUS * 2.0D);
		return level.getEntitiesOfClass(SpaceElevatorEntity.class, bounds, (entity) -> {
					return entity.isAlive() && entity.isAnchoredTo(anchorPos);
				})
				.stream()
				.findFirst()
				.orElse(null);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
		registrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
	}

	private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> state) {
		state.getController().setAnimation(RawAnimation.begin().then("idle", Animation.LoopType.LOOP));
		return PlayState.CONTINUE;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(ANCHOR_POS, BlockPos.ZERO);
		entityData.define(HAS_ANCHOR, false);
		entityData.define(TRANSPORT_STATE, STATE_IDLE);
		entityData.define(TRANSPORT_TICKS, 0);
		entityData.define(AWAITING_UNLOAD, false);
		entityData.define(AUTO_UNLOAD, false);
	}

	@Override
	protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
		if (tag.contains("AnchorPos")) {
			setAnchor(BlockPos.of(tag.getLong("AnchorPos")), false);
		}
		if (tag.contains("CargoItems", Tag.TAG_LIST)) {
			loadCargoItems(tag.getList("CargoItems", Tag.TAG_COMPOUND));
		}
		if (tag.contains("CargoFluid")) {
			cargoFluid.readFromNBT(tag.getCompound("CargoFluid"));
		}
		setAwaitingUnload(tag.getBoolean("AwaitingUnload"));
		setAutoUnload(tag.getBoolean("AutoUnload"));
		transferringToCounterpart = tag.getBoolean("TransferringToCounterpart");
		readTransportState(tag);
	}

	// 恢复运输状态与目标, 旧存档无该字段时归位
	private void readTransportState(CompoundTag tag) {
		if (!tag.contains("TransportState", Tag.TAG_INT)) {
			clearTransport();
			return;
		}
		entityData.set(TRANSPORT_STATE, tag.getInt("TransportState"));
		setTransportTicks(tag.getInt("TransportTicks"));
		if (tag.contains("DestinationDimension", Tag.TAG_STRING)) {
			pendingDestinationDimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("DestinationDimension")));
		} else {
			pendingDestinationDimension = null;
		}
		if (tag.contains("DestinationAnchor", Tag.TAG_LONG)) {
			pendingDestinationAnchor = BlockPos.of(tag.getLong("DestinationAnchor")).immutable();
		} else {
			pendingDestinationAnchor = null;
		}
	}

	@Override
	protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
		if (hasAnchor()) {
			tag.putLong("AnchorPos", getAnchor().asLong());
		}
		tag.put("CargoItems", saveCargoItems());
		tag.put("CargoFluid", cargoFluid.writeToNBT(new CompoundTag()));
		tag.putBoolean("AwaitingUnload", isAwaitingUnload());
		tag.putBoolean("AutoUnload", isAutoUnload());
		if (transferringToCounterpart) {
			tag.putBoolean("TransferringToCounterpart", true);
		}
		tag.putInt("TransportState", getTransportState());
		tag.putInt("TransportTicks", getTransportTicks());
		if (pendingDestinationDimension != null) {
			tag.putString("DestinationDimension", pendingDestinationDimension.location().toString());
		}
		if (pendingDestinationAnchor != null) {
			tag.putLong("DestinationAnchor", pendingDestinationAnchor.asLong());
		}
	}

	public Container getCargoItems() {
		return cargoItems;
	}

	public boolean isAwaitingUnload() {
		return entityData.get(AWAITING_UNLOAD);
	}

	private void setAwaitingUnload(boolean awaitingUnload) {
		entityData.set(AWAITING_UNLOAD, awaitingUnload);
	}

	public boolean isAutoUnload() {
		return entityData.get(AUTO_UNLOAD);
	}

	public void setAutoUnload(boolean autoUnload) {
		entityData.set(AUTO_UNLOAD, autoUnload);
	}

	boolean shouldRenderUnloadHint() {
		return isAwaitingUnload() && !isAutoUnload() && !isTransporting();
	}

	public void unloadCargo() {
		if (!hasAnchor() || !(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		SpaceElevatorBaseConsoleBlockEntity console = SpaceElevatorConstructionHandler.getConsole(serverLevel, getAnchor());
		if (console != null) {
			console.unloadElevatorCargo(serverLevel, this);
		}
	}

	private boolean hasCargo() {
		return !cargoItems.isEmpty() || !cargoFluid.isEmpty();
	}

	private void onCargoChanged() {
		if (!level().isClientSide() && isAwaitingUnload() && !hasCargo()) {
			setAwaitingUnload(false);
		}
	}

	private ListTag saveCargoItems() {
		ListTag list = new ListTag();
		for (int i = 0; i < cargoItems.getContainerSize(); i++) {
			ItemStack stack = cargoItems.getItem(i);
			if (stack.isEmpty()) continue;
			CompoundTag entry = new CompoundTag();
			entry.putByte("Slot", (byte) i);
			stack.save(entry);
			list.add(entry);
		}
		return list;
	}

	private void loadCargoItems(ListTag list) {
		for (int i = 0; i < cargoItems.getContainerSize(); i++) {
			cargoItems.setItem(i, ItemStack.EMPTY);
		}
		boolean hasSlotIndex = false;
		for (int i = 0; i < list.size(); i++) {
			if (list.getCompound(i).contains("Slot", Tag.TAG_BYTE)) {
				hasSlotIndex = true;
				break;
			}
		}
		if (hasSlotIndex) {
			for (int i = 0; i < list.size(); i++) {
				CompoundTag entry = list.getCompound(i);
				int slot = entry.getByte("Slot") & 0xFF;
				ItemStack stack = ItemStack.of(entry);
				if (!stack.isEmpty() && slot < cargoItems.getContainerSize()) {
					cargoItems.setItem(slot, stack);
				}
			}
		} else {
			cargoItems.fromTag(list);
		}
	}

	private void rebuildCargoCaps() {
		cargoItemsCap = LazyOptional.of(() -> new InvWrapper(cargoItems));
		cargoFluidCap = LazyOptional.of(() -> cargoFluid);
	}

	@Override
	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) {
			return cargoItemsCap.cast();
		}
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			return cargoFluidCap.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		cargoItemsCap.invalidate();
		cargoFluidCap.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		rebuildCargoCaps();
	}

	@Override
	public ModularUI createUI(Player entityPlayer) {
		return SpaceElevatorCargoUI.create(this, entityPlayer);
	}

	@Override
	public boolean isInvalid() {
		return isRemoved();
	}

	@Override
	public boolean isRemote() {
		Level level = level();
		return level.isClientSide;
	}

	@Override
	public void markAsDirty() {

	}

	@Override
	public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (TRANSPORT_STATE.equals(key)) {
			lerpSteps = 0;
		}
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int lerpSteps, boolean teleport) {
		lerpX = x;
		lerpY = y;
		lerpZ = z;
		lerpYRot = yRot;
		lerpXRot = xRot;
		this.lerpSteps = lerpSteps;
	}

	// 仅允许玩家乘坐, 最多四人
	@Override
	protected boolean canAddPassenger(@NotNull Entity entity) {
		if (!(entity instanceof Player)) {
			return false;
		}
		return getPassengers().size() < MAX_PASSENGERS;
	}

	@Override
	public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player.isShiftKeyDown()) {
			ItemStack held = player.getItemInHand(hand);
			if (!cargoFluid.isEmpty() && FluidUtil.getFluidHandler(held).isPresent()) {
				if (level().isClientSide()) {
					return InteractionResult.SUCCESS;
				}
				return tryDrainContainer(player, hand);
			}
			if (level().isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				SpaceElevatorUIFactory.INSTANCE.openUI(this, serverPlayer);
				return InteractionResult.CONSUME;
			}
			return InteractionResult.PASS;
		}
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (isTransporting() || player.isPassenger()) {
			return InteractionResult.FAIL;
		}
		return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.FAIL;
	}

	private InteractionResult tryDrainContainer(Player player, InteractionHand hand) {
		if (cargoFluid.isEmpty()) {
			return InteractionResult.FAIL;
		}
		ItemStack held = player.getItemInHand(hand);
		IItemHandler inventory = new InvWrapper(player.getInventory());
		FluidActionResult result = FluidUtil.tryFillContainerAndStow(
				held,
				cargoFluid,
				inventory,
				Integer.MAX_VALUE,
				player,
				true
		);
		if (!result.isSuccess()) {
			return InteractionResult.FAIL;
		}
		player.setItemInHand(hand, result.getResult());
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean isNoGravity() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return super.isPushable();
	}

	// 只认扳手击打累积, 其余伤害一律无效
	@Override
	public boolean hurt(@NotNull DamageSource source, float amount) {
		if (source.getEntity() instanceof ServerPlayer player && player.getMainHandItem().is(AllTags.AllItemTags.WRENCH.tag)) {
			handleWrenchStrike();
		}
		return false;
	}

	// 按时间窗累计击打次数, 满额即摧毁电梯
	private void handleWrenchStrike() {
		if (level().isClientSide()) {
			return;
		}

		long now = level().getGameTime();
		if (now - lastWrenchStrikeTick > WRENCH_STRIKE_WINDOW_TICKS) {
			wrenchStrikeCount = 0;
		}
		lastWrenchStrikeTick = now;
		wrenchStrikeCount++;
		if (wrenchStrikeCount < WRENCH_STRIKE_REQUIRED) {
			playWrenchStrikeFeedback();
			return;
		}

		wrenchStrikeCount = 0;
		destroyElevator();
	}

	// 播放击打音效与火花, 音高随击打次数递增
	private void playWrenchStrikeFeedback() {
		float pitch = 0.9F + wrenchStrikeCount * 0.12F;
		level().playSound(null, blockPosition(), SoundEvents.STONE_HIT, SoundSource.NEUTRAL, 0.7F, pitch);
		if (level() instanceof ServerLevel server) {
			server.sendParticles(
					ParticleTypes.CRIT,
					getX(),
					getY() + 1.0D,
					getZ(),
					6,
					0.45D,
					0.45D,
					0.45D,
					0.05D
			);
		}
	}

	// 按废弃原因移除, 清理流程交给 remove
	private void destroyElevator() {
		level().playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.NEUTRAL, 1.0F, 0.7F);
		if (level() instanceof ServerLevel server) {
			server.sendParticles(
					ParticleTypes.END_ROD,
					getX(),
					getY() + 1.0D,
					getZ(),
					40,
					0.8D,
					1.2D,
					0.8D,
					0.04D
			);
		}
		remove(RemovalReason.DISCARDED);
	}

	// 声明对任何伤害来源免疫
	@Override
	public boolean isInvulnerableTo(@NotNull DamageSource source) {
		return true;
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public @NotNull Vec3 getDismountLocationForPassenger(@NotNull LivingEntity passenger) {
		return findExitPosition();
	}

	// 按 2x2 席位把乘客放到舱内对应位置
	@Override
	public void positionRider(@NotNull Entity passenger, @NotNull MoveFunction function) {
		if (!hasPassenger(passenger)) {
			return;
		}
		int index = getPassengers().indexOf(passenger);
		if (index < 0) {
			return;
		}
		double localX = index % 2 == 0 ? -SEAT_HALF_WIDTH : SEAT_HALF_WIDTH;
		double localZ = index < 2 ? -SEAT_HALF_LENGTH : SEAT_HALF_LENGTH;
		double yaw = Math.toRadians(getYRot());
		double worldX = getX() + localX * StrictMath.cos(yaw) - localZ * StrictMath.sin(yaw);
		double worldZ = getZ() + localX * StrictMath.sin(yaw) + localZ * StrictMath.cos(yaw);
		function.accept(passenger, worldX, getY() + SEAT_Y_OFFSET, worldZ);
	}
}
