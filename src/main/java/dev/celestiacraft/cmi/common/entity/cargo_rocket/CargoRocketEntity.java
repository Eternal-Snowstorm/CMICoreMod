package dev.celestiacraft.cmi.common.entity.cargo_rocket;

import java.util.UUID;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;

import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.api.client.CmiLang;
import dev.celestiacraft.cmi.client.entity.CargoRocketClientHandler;
import dev.celestiacraft.cmi.client.gui.CargoRocketCargoUI;
import dev.celestiacraft.cmi.client.gui.CargoRocketUIFactory;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.GeneralAstronauticPlatformBlock;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.GeneralAstronauticPlatformBlockEntity;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.PlatformBindingHandler;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.PlatformDockTable;
import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorChunkLoader;
import dev.celestiacraft.cmi.common.feature.cargo.CargoItemContainer;
import dev.celestiacraft.cmi.compat.adastra.SpaceElevatorConstructionHandler;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.api.planets.PlanetApi;
import earth.terrarium.adastra.common.config.AdAstraConfig;
import earth.terrarium.adastra.common.registry.ModDamageSources;
import earth.terrarium.adastra.common.registry.ModSoundEvents;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;

public class CargoRocketEntity extends Entity implements GeoEntity, IUIHolder {
	private static final String TAG_CARGO = "CargoItems";
	private static final String TAG_FUEL = "FuelTank";
	private static final String TAG_DESTINATION = "Destination";
	private static final String TAG_ROUTE_TARGET = "RouteTarget";
	private static final String TAG_HOME = "Home";
	private static final String TAG_DOCK_ID = "DockId";
	private static final String TAG_PHASE = "FlightPhase";
	private static final String TAG_SPEED = "FlightSpeed";
	private static final String TAG_COUNTDOWN = "LaunchCountdown";
	private static final EntityDataAccessor<Integer> DATA_FLIGHT_PHASE = SynchedEntityData.defineId(CargoRocketEntity.class, EntityDataSerializers.INT);
	private static final double ASCENT_ACCELERATION = 0.005D;
	private static final double MAX_FLIGHT_SPEED = 1.0D;
	private static final double DESCENT_BRAKE_DISTANCE = 100.0D;
	private static final double MIN_DESCENT_SPEED = 0.05D;
	private static final double NOTIFY_RADIUS = 32.0D;
	private static final int BURN_SECONDS = 10;
	private static final float BURN_DAMAGE = 10.0F;
	private static final int NORMAL_LAUNCH_FUEL = 3000;
	private static final int EFFICIENT_LAUNCH_FUEL = 1000;
	private static final int LAUNCH_COUNTDOWN_TICKS = 200;

	@Getter
	private final CargoRocketTier tier;
	private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
	@Getter
	private final CargoItemContainer cargoItems;
	@Getter
	private final FluidTank fuelTank;
	private LazyOptional<IItemHandler> cargoItemsCap = LazyOptional.empty();
	private LazyOptional<IFluidHandler> fuelTankCap = LazyOptional.empty();
	private RocketFlightPhase flightPhase = RocketFlightPhase.IDLE;
	private double flightSpeed;
	private boolean flightSoundStarted;
	private boolean landingVerified;
	private int countdownTicks;
	private int lerpSteps;
	private double lerpX;
	private double lerpY;
	private double lerpZ;
	private float lerpYRot;
	private float lerpXRot;
	@Nullable
	private GlobalPos destination;
	// 下一目的地, 落地后与 home 互换
	@Getter
	@Setter
	@Nullable
	private GlobalPos routeTarget;
	// 当前停靠平台
	@Getter
	@Setter
	@Nullable
	private GlobalPos home;
	@Getter
	private UUID dockId = UUID.randomUUID();
	private boolean handingOver;
	@Nullable
	private String sourceTicketId;
	@Nullable
	private BlockPos sourceTicketPos;
	@Nullable
	private ServerLevel sourceTicketLevel;
	@Nullable
	private String destinationTicketId;
	@Nullable
	private BlockPos destinationTicketPos;
	@Nullable
	private ServerLevel destinationTicketLevel;

	public CargoRocketEntity(EntityType<?> type, Level level, CargoRocketTier tier) {
		super(type, level);
		this.tier = tier;
		cargoItems = new CargoItemContainer(tier.cargoSlots());
		fuelTank = new FluidTank(tier.fuelCapacity(), stack -> RocketFuel.isRocketFuel(stack, tier.level()));
		noCulling = true;
		rebuildCaps();
	}

	public boolean isFueled() {
		return fuelTank.getFluidAmount() >= fuelTank.getCapacity();
	}

	// 红石触发: 校验目标平台, 占位与燃料后进入点火倒计时
	public RocketLaunchResult launch(@NotNull GlobalPos target, @Nullable GlobalPos source) {
		if (!(level() instanceof ServerLevel serverLevel)) {
			return RocketLaunchResult.NOT_SERVER;
		}
		if (isFlying()) {
			return RocketLaunchResult.BUSY;
		}
		if (!canReach(target)) {
			return RocketLaunchResult.TOO_LOW_TIER;
		}
		if (!hasTierFuel()) {
			return RocketLaunchResult.WRONG_FUEL;
		}
		RocketLaunchResult targetState = prepareTarget(target);
		if (targetState != RocketLaunchResult.SUCCESS) {
			return targetState;
		}
		PlatformDockTable dock = PlatformDockTable.get(serverLevel.getServer());
		if (!dock.tryLaunch(source, target, dockId)) {
			releaseDestinationChunk(target);
			return RocketLaunchResult.OCCUPIED;
		}
		if (!consumeLaunchFuel()) {
			dock.releaseAll(dockId);
			releaseDestinationChunk(target);
			return RocketLaunchResult.NO_FUEL;
		}
		home = source;
		destination = target;
		countdownTicks = LAUNCH_COUNTDOWN_TICKS;
		flightSpeed = 0.0D;
		landingVerified = false;
		holdSourceTicket(serverLevel);
		setPhase(RocketFlightPhase.COUNTDOWN);
		serverLevel.playSound(null, blockPosition(), ModSoundEvents.ROCKET_LAUNCH.get(), SoundSource.AMBIENT, 10.0F, 1.0F);
		Cmi.LOGGER.info("[货运火箭] 发射: 维度={} 起点={} 目标维度={} 目标平台={}",
				serverLevel.dimension().location(), blockPosition(), target.dimension().location(), target.pos());
		return RocketLaunchResult.SUCCESS;
	}

	// 目标平台需存在且无停放火箭, 未加载时强制加载其所在区块
	private RocketLaunchResult prepareTarget(GlobalPos target) {
		if (level().getServer() == null) {
			return RocketLaunchResult.NOT_SERVER;
		}
		ServerLevel targetLevel = level().getServer().getLevel(target.dimension());
		if (targetLevel == null) {
			return RocketLaunchResult.NO_DIMENSION;
		}
		BlockPos targetPos = target.pos();
		loadTargetChunk(targetLevel, targetPos);
		if (!(targetLevel.getBlockState(targetPos).getBlock() instanceof GeneralAstronauticPlatformBlock)) {
			releaseTargetChunk(targetLevel, targetPos);
			return RocketLaunchResult.NO_PLATFORM;
		}
		if (SpaceElevatorConstructionHandler.hasRocketOnPlatform(targetLevel, targetPos)) {
			releaseTargetChunk(targetLevel, targetPos);
			return RocketLaunchResult.OCCUPIED;
		}
		return RocketLaunchResult.SUCCESS;
	}

	public boolean isFlying() {
		return flightPhase != RocketFlightPhase.IDLE;
	}

	public RocketFlightPhase getFlightPhase() {
		return flightPhase;
	}

	// 上升与下降段播放飞行循环音, 倒计时不播放
	public boolean isRocketSoundActive() {
		return flightPhase == RocketFlightPhase.ASCENDING || flightPhase == RocketFlightPhase.DESCENDING;
	}

	public boolean isFlightSoundStarted() {
		return flightSoundStarted;
	}

	public void setFlightSoundStarted(boolean started) {
		flightSoundStarted = started;
	}

	// 同步飞行阶段并关闭碰撞, 避免被平台与地形挡住
	private void setPhase(RocketFlightPhase phase) {
		flightPhase = phase;
		entityData.set(DATA_FLIGHT_PHASE, phase.ordinal());
		noPhysics = phase != RocketFlightPhase.IDLE;
	}

	@Override
	public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_FLIGHT_PHASE.equals(key)) {
			flightPhase = RocketFlightPhase.byOrdinal(entityData.get(DATA_FLIGHT_PHASE));
			noPhysics = flightPhase != RocketFlightPhase.IDLE;
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			tickClientLerp();
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CargoRocketClientHandler.tickRocket(this));
			return;
		}
		tickFlight();
	}

	// 服务端位置包到达时缓动到目标位置, 使飞行画面平滑
	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
		if (teleport) {
			setPos(x, y, z);
			setRot(yRot, xRot);
			lerpSteps = 0;
			return;
		}
		lerpX = x;
		lerpY = y;
		lerpZ = z;
		lerpYRot = yRot;
		lerpXRot = xRot;
		lerpSteps = Math.max(1, steps);
	}

	private void tickClientLerp() {
		if (lerpSteps <= 0) {
			return;
		}
		double x = getX() + (lerpX - getX()) / lerpSteps;
		double y = getY() + (lerpY - getY()) / lerpSteps;
		double z = getZ() + (lerpZ - getZ()) / lerpSteps;
		float yRot = getYRot() + Mth.wrapDegrees(lerpYRot - getYRot()) / lerpSteps;
		float xRot = getXRot() + (lerpXRot - getXRot()) / lerpSteps;
		lerpSteps--;
		setPos(x, y, z);
		setRot(yRot, xRot);
	}

	// 服务端推进飞行阶段
	private void tickFlight() {
		switch (flightPhase) {
			case COUNTDOWN -> {
				tickCountdown();
			}
			case ASCENDING -> {
				tickAscending();
			}
			case DESCENDING -> {
				tickDescending();
			}
			default -> {
			}
		}
	}

	// 点火倒计时: 平台冒烟, 结束后进入上升段
	private void tickCountdown() {
		if (countdownTicks > 0) {
			countdownTicks--;
		}
		if (countdownTicks <= 0) {
			setPhase(RocketFlightPhase.ASCENDING);
		}
	}

	private void tickAscending() {
		burnEntitiesUnderRocket();
		if (flightSpeed < MAX_FLIGHT_SPEED) {
			flightSpeed = Math.min(MAX_FLIGHT_SPEED, flightSpeed + ASCENT_ACCELERATION);
		}
		setDeltaMovement(0.0D, flightSpeed, 0.0D);
		move(MoverType.SELF, getDeltaMovement());
		if (getY() >= AdAstraConfig.atmosphereLeave) {
			transferToDestination();
		}
	}

	// 越过传送高度后迁移到目标维度并转入下降段
	private void transferToDestination() {
		if (!(level() instanceof ServerLevel sourceLevel) || destination == null) {
			finishLanding();
			return;
		}
		ServerLevel targetLevel = sourceLevel.getServer().getLevel(destination.dimension());
		if (targetLevel == null) {
			abortFlight(RocketLaunchResult.NO_DIMENSION);
			return;
		}
		BlockPos targetPos = destination.pos();
		loadTargetChunk(targetLevel, targetPos);
		Entity created = getType().create(targetLevel);
		if (!(created instanceof CargoRocketEntity transferred)) {
			abortFlight(RocketLaunchResult.NO_DIMENSION);
			return;
		}
		CompoundTag tag = saveWithoutId(new CompoundTag());
		tag.putString(TAG_PHASE, RocketFlightPhase.DESCENDING.name());
		tag.putDouble(TAG_SPEED, MAX_FLIGHT_SPEED);
		transferred.load(tag);
		// 源实体仍在世界中, 沿用其 UUID 会因重复而被实体存储拒收, 必须换新
		transferred.setUUID(UUID.randomUUID());
		// 与 Ad Astra 返回舱生成高度一致, 自传送高度开始下降
		transferred.setPos(targetPos.getX() + 0.5D, AdAstraConfig.atmosphereLeave, targetPos.getZ() + 0.5D);
		transferred.setYRot(getYRot());
		transferred.setPhase(RocketFlightPhase.DESCENDING);
		transferred.holdDestinationTicket(targetLevel, targetPos);
		if (!targetLevel.addFreshEntity(transferred)) {
			transferred.releaseDestinationTicket();
			transferred.discard();
			setPos(targetPos.getX() + 0.5D, AdAstraConfig.atmosphereLeave, targetPos.getZ() + 0.5D);
			abortFlight(RocketLaunchResult.SPAWN_FAILED);
			return;
		}
		Cmi.LOGGER.info("[货运火箭] 跨维度: {} -> {} 目标平台={}",
				sourceLevel.dimension().location(), targetLevel.dimension().location(), targetPos);
		releaseSourceTicket();
		// 交接给目标维度实体, 源台占位在此释放
		handingOver = true;
		PlatformDockTable.get(sourceLevel.getServer()).releaseSource(home, dockId);
		discard();
	}

	// 目标区块需加载到实体 tick 等级, 否则下降中的火箭不会移动
	private static void loadTargetChunk(ServerLevel level, BlockPos pos) {
		ChunkPos chunkPos = new ChunkPos(pos);
		level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunkPos, 2, pos);
		level.getChunk(chunkPos.x, chunkPos.z);
	}

	// 释放强制加载票据, 落地或放弃飞行后调用
	private static void releaseTargetChunk(ServerLevel level, BlockPos pos) {
		ChunkPos chunkPos = new ChunkPos(pos);
		level.getChunkSource().removeRegionTicket(TicketType.PORTAL, chunkPos, 2, pos);
	}

	// 申请发射台区块票据, 覆盖倒计时与上升阶段
	private void holdSourceTicket(ServerLevel level) {
		if (sourceTicketId != null) {
			return;
		}
		sourceTicketLevel = level;
		sourceTicketPos = blockPosition().immutable();
		sourceTicketId = SpaceElevatorChunkLoader.hold(level, sourceTicketPos);
		SpaceElevatorChunkLoader.holdFlightChunk(level, sourceTicketPos);
	}

	// 释放发射台区块票据
	private void releaseSourceTicket() {
		if (sourceTicketId == null || sourceTicketPos == null || sourceTicketLevel == null) {
			return;
		}
		SpaceElevatorChunkLoader.release(sourceTicketLevel, sourceTicketPos, sourceTicketId);
		SpaceElevatorChunkLoader.releaseFlightChunk(sourceTicketLevel, sourceTicketPos);
		sourceTicketId = null;
		sourceTicketPos = null;
		sourceTicketLevel = null;
	}

	// 申请降落平台区块票据, 覆盖下降阶段
	private void holdDestinationTicket(ServerLevel level, BlockPos pos) {
		if (destinationTicketId != null) {
			return;
		}
		destinationTicketLevel = level;
		destinationTicketPos = pos.immutable();
		destinationTicketId = SpaceElevatorChunkLoader.hold(level, destinationTicketPos);
		SpaceElevatorChunkLoader.holdFlightChunk(level, destinationTicketPos);
	}

	// 释放降落平台区块票据
	private void releaseDestinationTicket() {
		if (destinationTicketId == null || destinationTicketPos == null || destinationTicketLevel == null) {
			return;
		}
		SpaceElevatorChunkLoader.release(destinationTicketLevel, destinationTicketPos, destinationTicketId);
		SpaceElevatorChunkLoader.releaseFlightChunk(destinationTicketLevel, destinationTicketPos);
		destinationTicketId = null;
		destinationTicketPos = null;
		destinationTicketLevel = null;
	}

	// 飞行中票据丢失时重建, 由服务端 tick 兜底调用
	public void ensureFlightChunks() {
		if (!(level() instanceof ServerLevel serverLevel) || !isFlying()) {
			return;
		}
		if (flightPhase == RocketFlightPhase.DESCENDING) {
			if (destinationTicketId != null) {
				return;
			}
			BlockPos target = destination != null ? destination.pos() : blockPosition();
			holdDestinationTicket(serverLevel, target);
			return;
		}
		if (sourceTicketId != null) {
			return;
		}
		BlockPos anchor = sourceTicketPos != null ? sourceTicketPos : blockPosition();
		sourceTicketLevel = serverLevel;
		sourceTicketPos = anchor.immutable();
		sourceTicketId = SpaceElevatorChunkLoader.hold(serverLevel, sourceTicketPos);
		SpaceElevatorChunkLoader.holdFlightChunk(serverLevel, sourceTicketPos);
	}

	// 进入世界时登记票据兜底
	@Override
	public void onAddedToWorld() {
		super.onAddedToWorld();
		if (!level().isClientSide()) {
			SpaceElevatorChunkLoader.trackRocket(this);
		}
	}

	// 移除时注销并释放所有票据与占位
	@Override
	public void remove(@NotNull RemovalReason reason) {
		SpaceElevatorChunkLoader.untrackRocket(this);
		releaseSourceTicket();
		releaseDestinationTicket();
		if (!handingOver && level() instanceof ServerLevel serverLevel) {
			PlatformDockTable.get(serverLevel.getServer()).releaseAll(dockId);
		}
		super.remove(reason);
	}

	private void releaseDestinationChunk(@Nullable GlobalPos target) {
		if (target == null || level().getServer() == null) {
			return;
		}
		ServerLevel targetLevel = level().getServer().getLevel(target.dimension());
		if (targetLevel == null) {
			return;
		}
		releaseTargetChunk(targetLevel, target.pos());
	}

	private void tickDescending() {
		if (!landingVerified) {
			landingVerified = true;
			if (!verifyLandingTarget()) {
				return;
			}
		}
		burnEntitiesUnderRocket();
		double targetY = getLandingY();
		double remaining = getY() - targetY;
		if (remaining <= 0.0D) {
			finishLanding();
			return;
		}
		double speed = descentSpeed(remaining);
		if (remaining <= speed) {
			finishLanding();
			return;
		}
		setDeltaMovement(0.0D, -speed, 0.0D);
		move(MoverType.SELF, getDeltaMovement());
	}

	private static double descentSpeed(double remaining) {
		if (remaining >= DESCENT_BRAKE_DISTANCE) {
			return MAX_FLIGHT_SPEED;
		}
		double speed = MAX_FLIGHT_SPEED * (remaining / DESCENT_BRAKE_DISTANCE);
		return Math.max(MIN_DESCENT_SPEED, speed);
	}

	private double getLandingY() {
		if (destination == null) {
			return getY();
		}
		return SpaceElevatorConstructionHandler.platformSurfaceY(destination.pos());
	}

	// 对齐平台顶面上一格, 启动平台存储代理后回到待机
	private void finishLanding() {
		setDeltaMovement(Vec3.ZERO);
		setPhase(RocketFlightPhase.IDLE);
		flightSpeed = 0.0D;
		countdownTicks = 0;
		landingVerified = false;
		releaseSourceTicket();
		releaseDestinationTicket();
		releaseDestinationChunk(destination);
		if (destination != null) {
			BlockPos targetPos = destination.pos();
			setPos(targetPos.getX() + 0.5D, getLandingY(), targetPos.getZ() + 0.5D);
			Cmi.LOGGER.info("[货运火箭] 落地: 维度={} 平台={}", level().dimension().location(), targetPos);
			if (level() instanceof ServerLevel serverLevel) {
				SpaceElevatorChunkLoader.forceLoadForArrival(serverLevel, targetPos);
			}
		}
		startStorageProxy();
		destination = null;
	}

	// 降落前确认目标平台仍在, 被破坏时仅提示并照常着陆
	private boolean verifyLandingTarget() {
		if (destination == null || !(level() instanceof ServerLevel serverLevel)) {
			abortFlight(RocketLaunchResult.NO_DIMENSION);
			return false;
		}
		BlockPos targetPos = destination.pos();
		if (!(serverLevel.getBlockState(targetPos).getBlock() instanceof GeneralAstronauticPlatformBlock)) {
			notifyNearbyPlayers(RocketLaunchResult.NO_PLATFORM);
			PlatformDockTable.get(serverLevel.getServer()).release(destination, dockId);
			return true;
		}
		CargoRocketEntity occupant = SpaceElevatorConstructionHandler.findRocketOnPlatform(serverLevel, targetPos);
		if (occupant != null && occupant != this) {
			abortFlight(RocketLaunchResult.OCCUPIED);
			return false;
		}
		if (!PlatformDockTable.get(serverLevel.getServer()).confirmLanding(destination, dockId)) {
			abortFlight(RocketLaunchResult.OCCUPIED);
			return false;
		}
		// 落地后交换登记: 所在平台转正, 目标转为来处
		routeTarget = home;
		home = destination;
		return true;
	}

	// 放弃本次飞行, 货物散落到当前位置
	private void abortFlight(RocketLaunchResult reason) {
		notifyNearbyPlayers(reason);
		Cmi.LOGGER.warn("[货运火箭] 放弃飞行: 原因={} 维度={} 位置={}",
				reason, level().dimension().location(), blockPosition());
		releaseSourceTicket();
		releaseDestinationTicket();
		releaseDestinationChunk(destination);
		if (destination != null && level() instanceof ServerLevel serverLevel && serverLevel.dimension().equals(destination.dimension())) {
			SpaceElevatorChunkLoader.forceLoadForArrival(serverLevel, destination.pos());
		}
		dropCargo();
		setPhase(RocketFlightPhase.IDLE);
		flightSpeed = 0.0D;
		countdownTicks = 0;
		landingVerified = false;
		destination = null;
		discard();
	}

	// 向火箭附近玩家发送失败原因
	private void notifyNearbyPlayers(RocketLaunchResult reason) {
		if (!reason.shouldNotify()) {
			return;
		}
		Component message = CmiLang.textDirect(reason.messageKey());
		for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(NOTIFY_RADIUS))) {
			player.displayClientMessage(message, true);
		}
	}

	// 停靠后激活目标平台存储代理, 货物经由平台端口访问
	private void startStorageProxy() {
		GeneralAstronauticPlatformBlockEntity platform = resolvePlatform(level(), destination);
		if (platform == null) {
			return;
		}
		platform.refreshStorageProxy();
		platform.beginLandingLoad();
	}

	@Nullable
	private static GeneralAstronauticPlatformBlockEntity resolvePlatform(Level level, @Nullable GlobalPos pos) {
		if (pos == null || !(level instanceof ServerLevel serverLevel)) {
			return null;
		}
		if (!serverLevel.dimension().equals(pos.dimension())) {
			return null;
		}
		BlockPos platformPos = pos.pos();
		if (!serverLevel.isLoaded(platformPos)) {
			return null;
		}
		if (!(serverLevel.getBlockEntity(platformPos) instanceof GeneralAstronauticPlatformBlockEntity platform)) {
			return null;
		}
		return platform;
	}

	// 与 Ad Astra 客运火箭一致: 灼烧箭体下方实体
	private void burnEntitiesUnderRocket() {
		AABB area = getBoundingBox().inflate(2.0D, 30.0D, 2.0D).move(0.0D, -37.0D, 0.0D);
		for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, area)) {
			if (this.equals(target) || this.equals(target.getVehicle())) {
				continue;
			}
			target.setSecondsOnFire(BURN_SECONDS);
			target.hurt(ModDamageSources.create(level(), ModDamageSources.ROCKET_FLAMES), BURN_DAMAGE);
		}
	}

	// 罐内燃料必须属于自身等级
	private boolean hasTierFuel() {
		return RocketFuel.isRocketFuel(fuelTank.getFluid(), tier.level());
	}

	// 燃料达到 3000 mB 普通或 1000 mB 高效才可发射
	private boolean consumeLaunchFuel() {
		FluidStack fuel = fuelTank.getFluid();
		if (fuel.isEmpty()) {
			return false;
		}
		int required = RocketFuel.isEfficientFuel(fuel.getFluid()) ? EFFICIENT_LAUNCH_FUEL : NORMAL_LAUNCH_FUEL;
		if (fuel.getAmount() < required) {
			return false;
		}
		fuelTank.drain(required, IFluidHandler.FluidAction.EXECUTE);
		return true;
	}

	// 跨维度时按 Ad Astra 等级规则判断能否到达
	private boolean canReach(GlobalPos target) {
		if (target.dimension().equals(level().dimension())) {
			return true;
		}
		Planet planet = PlanetApi.API.getPlanet(target.dimension());
		if (planet == null) {
			return true;
		}
		return tier.level() >= planet.tier();
	}

	@Override
	public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			CargoRocketUIFactory.INSTANCE.openUI(this, serverPlayer);
			return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
		registrar.add(new AnimationController<>(this, "controller", 0, this::predicate));
	}

	private <T extends GeoAnimatable> PlayState predicate(AnimationState<T> state) {
		return PlayState.STOP;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(DATA_FLIGHT_PHASE, RocketFlightPhase.IDLE.ordinal());
	}

	@Override
	protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
		cargoItems.fromTag(tag.getList(TAG_CARGO, Tag.TAG_COMPOUND));
		fuelTank.readFromNBT(tag.getCompound(TAG_FUEL));
		destination = tag.contains(TAG_DESTINATION, Tag.TAG_COMPOUND) ? PlatformBindingHandler.read(tag, TAG_DESTINATION) : null;
		routeTarget = tag.contains(TAG_ROUTE_TARGET, Tag.TAG_COMPOUND) ? PlatformBindingHandler.read(tag, TAG_ROUTE_TARGET) : null;
		home = tag.contains(TAG_HOME, Tag.TAG_COMPOUND) ? PlatformBindingHandler.read(tag, TAG_HOME) : null;
		if (tag.hasUUID(TAG_DOCK_ID)) {
			dockId = tag.getUUID(TAG_DOCK_ID);
		}
		flightPhase = parsePhase(tag.getString(TAG_PHASE));
		flightSpeed = tag.getDouble(TAG_SPEED);
		countdownTicks = tag.getInt(TAG_COUNTDOWN);
		setPhase(flightPhase);
	}

	@Override
	protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
		tag.put(TAG_CARGO, cargoItems.createTag());
		tag.put(TAG_FUEL, fuelTank.writeToNBT(new CompoundTag()));
		if (destination != null) {
			PlatformBindingHandler.write(tag, TAG_DESTINATION, destination);
		}
		if (routeTarget != null) {
			PlatformBindingHandler.write(tag, TAG_ROUTE_TARGET, routeTarget);
		}
		if (home != null) {
			PlatformBindingHandler.write(tag, TAG_HOME, home);
		}
		tag.putUUID(TAG_DOCK_ID, dockId);
		tag.putString(TAG_PHASE, flightPhase.name());
		tag.putDouble(TAG_SPEED, flightSpeed);
		tag.putInt(TAG_COUNTDOWN, countdownTicks);
	}

	private static RocketFlightPhase parsePhase(String name) {
		for (RocketFlightPhase value : RocketFlightPhase.values()) {
			if (value.name().equals(name)) {
				return value;
			}
		}
		return RocketFlightPhase.IDLE;
	}

	private void rebuildCaps() {
		cargoItemsCap = LazyOptional.of(() -> new InvWrapper(cargoItems));
		fuelTankCap = LazyOptional.of(() -> fuelTank);
	}

	@Override
	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) {
			return cargoItemsCap.cast();
		}
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			return fuelTankCap.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		cargoItemsCap.invalidate();
		fuelTankCap.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		rebuildCaps();
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public boolean isNoGravity() {
		return true;
	}

	// 点火倒计时起免疫一切伤害与创造破坏, 落地后恢复
	@Override
	public boolean hurt(@NotNull DamageSource source, float amount) {
		if (level().isClientSide()) {
			return false;
		}
		if (isFlying()) {
			return false;
		}
		if (source.getEntity() instanceof Player player && player.isCreative()) {
			releaseDestinationChunk(destination);
			discard();
			return true;
		}
		return false;
	}

	@Override
	public ModularUI createUI(Player entityPlayer) {
		return CargoRocketCargoUI.create(this, entityPlayer);
	}

	@Override
	public boolean isInvalid() {
		return isRemoved();
	}

	@Override
	public boolean isRemote() {
		return level().isClientSide();
	}

	@Override
	public void markAsDirty() {
	}

	public void dropCargo() {
		if (level().isClientSide()) {
			return;
		}
		for (int i = 0; i < cargoItems.getContainerSize(); i++) {
			ItemStack stack = cargoItems.getItem(i);
			if (!stack.isEmpty()) {
				spawnAtLocation(stack);
			}
		}
		cargoItems.clearContent();
	}

	public boolean hasFuel() {
		return !fuelTank.isEmpty();
	}

	public FluidStack getFuel() {
		return fuelTank.getFluid();
	}
}
