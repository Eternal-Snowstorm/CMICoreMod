package dev.celestiacraft.cmi.common.block.space_elevator_top;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import dev.celestiacraft.cmi.common.block.space_elevator_base_console.io.IoPortType;
import dev.celestiacraft.cmi.common.block.space_elevator_io.ISpaceElevatorIoHost;
import dev.celestiacraft.cmi.common.block.space_elevator_top.io.TopInputFluidHandler;
import dev.celestiacraft.cmi.common.block.space_elevator_top.io.TopInputItemHandler;
import dev.celestiacraft.cmi.common.block.space_elevator_top.io.TopOutputFluidHandler;
import dev.celestiacraft.cmi.common.block.space_elevator_top.io.TopOutputItemHandler;
import dev.celestiacraft.cmi.common.entity.space_elevator.IElevatorEnergyAnchor;
import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorEntity;
import dev.celestiacraft.cmi.compat.adastra.SpaceElevatorConstructionHandler;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SpaceElevatorTopBlockEntity extends BlockEntity implements GeoBlockEntity, IElevatorEnergyAnchor, ISpaceElevatorIoHost {
	public static final int ENERGY_CAPACITY = 10_000_000;
	public static final int ENERGY_MAX_RECEIVE = 50_000;
	public static final int LAUNCH_ENERGY_COST = 1_000_000;

	public static final String DOOR_CONTROLLER = "door_controller";
	public static final String ANIM_CLOSE_DOOR = "close_door";
	public static final String ANIM_OPEN_DOOR = "open_door";

	private static final double SUMMON_FEEDBACK_RADIUS = 16.0D;

	private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation CLOSE_DOOR_ANIM = RawAnimation.begin().thenPlayAndHold(ANIM_CLOSE_DOOR);
	private static final RawAnimation OPEN_DOOR_ANIM = RawAnimation.begin().thenPlayAndHold(ANIM_OPEN_DOOR);

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	private final EnergyStorage energy = new EnergyStorage(ENERGY_CAPACITY, ENERGY_MAX_RECEIVE, Integer.MAX_VALUE, 0) {
		@Override
		public int receiveEnergy(int maxReceive, boolean simulate) {
			int received = super.receiveEnergy(maxReceive, simulate);
			if (received > 0 && !simulate) {
				setChanged();
				if (level != null && !level.isClientSide()) {
					level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
				}
			}
			return received;
		}
	};

	/*
	 * 内部消耗需要 extractEnergy 真正扣电, 所以上面放开了 maxExtract;
	 * 这一层用于对外屏蔽抽取, 邻居依然抽不出能量
	 */
	private final IEnergyStorage externalEnergy = new IEnergyStorage() {
		@Override
		public int receiveEnergy(int maxReceive, boolean simulate) {
			return energy.receiveEnergy(maxReceive, simulate);
		}

		@Override
		public int extractEnergy(int maxExtract, boolean simulate) {
			return 0;
		}

		@Override
		public int getEnergyStored() {
			return energy.getEnergyStored();
		}

		@Override
		public int getMaxEnergyStored() {
			return energy.getMaxEnergyStored();
		}

		@Override
		public boolean canExtract() {
			return false;
		}

		@Override
		public boolean canReceive() {
			return true;
		}
	};

	@Getter
	private LazyOptional<IEnergyStorage> energyCap = LazyOptional.empty();

	private LazyOptional<IItemHandler> inputItemCap = LazyOptional.empty();
	private LazyOptional<IItemHandler> outputItemCap = LazyOptional.empty();
	private LazyOptional<IFluidHandler> inputFluidCap = LazyOptional.empty();
	private LazyOptional<IFluidHandler> outputFluidCap = LazyOptional.empty();

	private boolean doorClosed = false;
	private boolean lastRedstonePowered;
	@Nullable
	private SpaceElevatorConstructionHandler.SummonRequest pendingSummon;
	private int summonWaitTicks;
	private int statusLogTicks;

	public SpaceElevatorTopBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		rebuildCaps();
	}

	// 方块实体移除时释放未完成的召唤票据
	@Override
	public void setRemoved() {
		if (pendingSummon != null) {
			SpaceElevatorConstructionHandler.finishSummon(pendingSummon);
			pendingSummon = null;
		}
		super.setRemoved();
	}

	private void rebuildCaps() {
		energyCap = LazyOptional.of(() -> externalEnergy);
		inputItemCap = LazyOptional.of(() -> new TopInputItemHandler(this));
		outputItemCap = LazyOptional.of(() -> new TopOutputItemHandler(this));
		inputFluidCap = LazyOptional.of(() -> new TopInputFluidHandler(this));
		outputFluidCap = LazyOptional.of(() -> new TopOutputFluidHandler(this));
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		energyCap.invalidate();
		inputItemCap.invalidate();
		outputItemCap.invalidate();
		inputFluidCap.invalidate();
		outputFluidCap.invalidate();
		energyCap = LazyOptional.empty();
		inputItemCap = LazyOptional.empty();
		outputItemCap = LazyOptional.empty();
		inputFluidCap = LazyOptional.empty();
		outputFluidCap = LazyOptional.empty();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		rebuildCaps();
	}

	// 能力缓存为空时重建, 供端口方块在任意时机查询
	public void ensureCaps() {
		if (energyCap.isPresent()) {
			return;
		}
		rebuildCaps();
	}

	// 查找锚定在当前设备上的太空电梯实体
	@Nullable
	public SpaceElevatorEntity findElevator() {
		if (level == null) {
			return null;
		}
		return SpaceElevatorConstructionHandler.getNearbyElevator(level, worldPosition);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, SpaceElevatorTopBlockEntity entity) {
		if (!(level instanceof ServerLevel)) {
			return;
		}
		entity.tickRedstone();
		entity.statusLogTicks++;
		if (entity.statusLogTicks % 200 == 0) {
			entity.logTerminalState();
		}
	}

	// 定期记录终端侧的电梯与区块状态
	private void logTerminalState() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		SpaceElevatorEntity elevator = findElevator();
		String elevatorState = elevator == null ? "无" : elevator.describeCurrentState();
		boolean transporting = elevator != null && elevator.isCurrentlyTransporting();
	}

	// 终端本体或四角端口出现红石上升沿时发射或召唤电梯
	private void tickRedstone() {
		boolean powered = hasRedstoneSignal();
		if (powered && !lastRedstonePowered) {
			handleRedstoneTrigger();
		}
		lastRedstonePowered = powered;
		tickSummon();
	}

	// 本地有电梯时直接发射, 否则开始召唤
	private void handleRedstoneTrigger() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		SpaceElevatorEntity elevator = findElevator();
		if (elevator != null) {
			elevator.requestLaunchByRedstone();
			return;
		}
		beginSummon(serverLevel);
	}

	// 开始召唤时强加载对端锚点, 等待电梯实体加入世界
	private void beginSummon(ServerLevel serverLevel) {
		pendingSummon = SpaceElevatorConstructionHandler.prepareSummon(serverLevel, worldPosition);
		if (pendingSummon == null) {
			notifySummonFailure(serverLevel);
			return;
		}
		summonWaitTicks = SpaceElevatorConstructionHandler.SUMMON_TIMEOUT_TICKS;
	}

	// 等待对端电梯加载完成后触发召唤
	private void tickSummon() {
		if (pendingSummon == null) {
			return;
		}
		SpaceElevatorConstructionHandler.SummonResult result = SpaceElevatorConstructionHandler.tryCompleteSummon(pendingSummon);
		if (result == SpaceElevatorConstructionHandler.SummonResult.BUSY) {
			SpaceElevatorConstructionHandler.finishSummon(pendingSummon);
			pendingSummon = null;
			if (level instanceof ServerLevel serverLevel) {
				notifySummonBusy(serverLevel);
			}
			return;
		}
		summonWaitTicks--;
		boolean launched = result == SpaceElevatorConstructionHandler.SummonResult.LAUNCHED;
		if (launched || summonWaitTicks <= 0) {
			SpaceElevatorConstructionHandler.finishSummon(pendingSummon);
			pendingSummon = null;
			if (!launched && level instanceof ServerLevel serverLevel) {
				notifySummonFailure(serverLevel);
			}
		}
	}

	// 召唤失败时提示范围内的玩家
	private void notifySummonFailure(ServerLevel serverLevel) {
		AABB bounds = AABB.ofSize(Vec3.atCenterOf(worldPosition), SUMMON_FEEDBACK_RADIUS * 2.0D, SUMMON_FEEDBACK_RADIUS * 2.0D, SUMMON_FEEDBACK_RADIUS * 2.0D);
		for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, bounds)) {
			player.displayClientMessage(Component.translatable("text.cmi.space_elevator.summon_failed"), true);
		}
	}

	// 对端电梯忙碌时提示范围内的玩家
	private void notifySummonBusy(ServerLevel serverLevel) {
		AABB bounds = AABB.ofSize(Vec3.atCenterOf(worldPosition), SUMMON_FEEDBACK_RADIUS * 2.0D, SUMMON_FEEDBACK_RADIUS * 2.0D, SUMMON_FEEDBACK_RADIUS * 2.0D);
		for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, bounds)) {
			player.displayClientMessage(Component.translatable("text.cmi.space_elevator.summon_busy"), true);
		}
	}

	// 检查终端本体与四角端口周围的红石信号
	private boolean hasRedstoneSignal() {
		if (level == null) {
			return false;
		}
		if (level.getBestNeighborSignal(worldPosition) > 0) {
			return true;
		}
		for (Vec3i offset : SpaceElevatorTopBlock.IO_PORT_OFFSETS.keySet()) {
			if (level.getBestNeighborSignal(worldPosition.offset(offset)) > 0) {
				return true;
			}
		}
		return false;
	}

	// 按端口类型向端口方块暴露对应能力
	@Override
	public @NotNull LazyOptional<?> getIoCapability(@NotNull IoPortType type) {
		ensureCaps();
		if (type == IoPortType.INPUT_ITEM) {
			return inputItemCap;
		}
		if (type == IoPortType.OUTPUT_ITEM) {
			return outputItemCap;
		}
		if (type == IoPortType.INPUT_FLUID) {
			return inputFluidCap;
		}
		if (type == IoPortType.OUTPUT_FLUID) {
			return outputFluidCap;
		}
		return LazyOptional.empty();
	}

	@Override
	public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction direction) {
		ensureCaps();
		if (capability == ForgeCapabilities.ENERGY) {
			return energyCap.cast();
		}
		if (capability == ForgeCapabilities.ITEM_HANDLER) {
			return inputItemCap.cast();
		}
		if (capability == ForgeCapabilities.FLUID_HANDLER) {
			return inputFluidCap.cast();
		}
		return super.getCapability(capability, direction);
	}

	public int getEnergyStored() {
		return energy.getEnergyStored();
	}

	public int getEnergyCapacity() {
		return ENERGY_CAPACITY;
	}

	public boolean consumeEnergy(int amount) {
		if (energy.getEnergyStored() < amount) {
			return false;
		}
		energy.extractEnergy(amount, false);
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		}
		return true;
	}

	@Override
	public int getLaunchEnergyCost() {
		return LAUNCH_ENERGY_COST;
	}

	@Override
	public boolean consumeLaunchEnergy() {
		return consumeEnergy(LAUNCH_ENERGY_COST);
	}

	public void addEnergyForTesting(int amount) {
		energy.receiveEnergy(amount, false);
	}

	public void playCloseDoor() {
		if (level == null || level.isClientSide()) {
			return;
		}
		doorClosed = true;
		setChanged();
		triggerAnim(DOOR_CONTROLLER, ANIM_CLOSE_DOOR);
	}

	public void playOpenDoor() {
		if (level == null || level.isClientSide()) {
			return;
		}
		doorClosed = false;
		setChanged();
		triggerAnim(DOOR_CONTROLLER, ANIM_OPEN_DOOR);
	}

	@Override
	protected void saveAdditional(@NotNull CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Energy", energy.serializeNBT());
		tag.putBoolean("DoorClosed", doorClosed);
	}

	@Override
	public void load(@NotNull CompoundTag tag) {
		super.load(tag);
		if (tag.contains("Energy")) {
			energy.deserializeNBT(tag.get("Energy"));
		}
		doorClosed = tag.getBoolean("DoorClosed");
	}

	@Override
	public @NotNull CompoundTag getUpdateTag() {
		return saveWithoutMetadata();
	}

	@Override
	public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public @NotNull AABB getRenderBoundingBox() {
		return new AABB(worldPosition).inflate(6.0D, 12.0D, 6.0D);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "controller", 0, state -> {
			state.getController().setAnimation(IDLE_ANIM);
			return PlayState.CONTINUE;
		}));
		controllers.add(new AnimationController<>(this, DOOR_CONTROLLER, 0, state -> PlayState.STOP)
				.triggerableAnim(ANIM_CLOSE_DOOR, CLOSE_DOOR_ANIM)
				.triggerableAnim(ANIM_OPEN_DOOR, OPEN_DOOR_ANIM));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
