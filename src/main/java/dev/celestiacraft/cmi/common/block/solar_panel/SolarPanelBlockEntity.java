package dev.celestiacraft.cmi.common.block.solar_panel;

import java.util.EnumSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import dev.celestiacraft.cmi.common.block.solar_panel.array.SolarPanelArray;
import dev.celestiacraft.cmi.common.block.solar_panel.array.SolarPanelArrayManager;
import dev.celestiacraft.cmi.common.block.solar_panel.capability.SolarPanelEnergyContainer;
import dev.celestiacraft.cmi.common.block.solar_panel.capability.SolarPanelEnergyHolder;
import dev.celestiacraft.cmi.config.common.SolarPanelConfig;
import dev.celestiacraft.cmi.tags.CmiItemTags;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.math.FloatingLong;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.tile.base.SubstanceType;
import mekanism.common.tile.base.WrenchResult;
import mekanism.common.util.CableUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public class SolarPanelBlockEntity extends TileEntitySolarGenerator {
	private static final String NBT_STORED_ENERGY = "StoredEnergy";

	private SolarPanelEnergyContainer energyContainer;
	private FloatingLong lastProductionAmount = FloatingLong.ZERO;
	private FloatingLong loadedEnergy;

	public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
		super(SolarPanelBlocks.SOLAR_PANEL, pos, state, SolarPanelConfig::getProduction);
	}

	@Override
	@Nullable
	protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
		return null;
	}

	@Override
	protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
		energyContainer = new SolarPanelEnergyContainer(this);
		return new SolarPanelEnergyHolder(this);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		SolarPanelArrayManager.INSTANCE.onPanelLoaded(this);
	}

	@Override
	public void setRemoved() {
		SolarPanelArrayManager.INSTANCE.onPanelRemoved(this);
		super.setRemoved();
	}

	@Override
	public void onNeighborChange(Block block, BlockPos neighborPos) {
		super.onNeighborChange(block, neighborPos);
		SolarPanelArrayManager.INSTANCE.requestRebuild(getLevel());
	}

	@Override
	protected void onUpdateServer() {
		if (solarCheck == null) {
			recheckSettings();
		}
		SolarPanelArrayManager.INSTANCE.tick(getLevel());
		SolarPanelArray array = energyContainer.getArray();
		boolean working = array != null && array.isRectangular();
		setActive(working);
		if (!working) {
			lastProductionAmount = FloatingLong.ZERO;
			return;
		}
		boolean seeSun = checkCanSeeSun();
		if (seeSun && MekanismUtils.canFunction(this) && !energyContainer.getNeeded().isZero()) {
			FloatingLong production = getProduction();
			FloatingLong rejected = energyContainer.insert(production, Action.EXECUTE, AutomationType.INTERNAL);
			lastProductionAmount = production.subtract(rejected);
		} else {
			lastProductionAmount = FloatingLong.ZERO;
		}
		emitEnergy();
	}

	// 向已开启的输出面向外输电
	private void emitEnergy() {
		Set<Direction> sides = getOutputSides();
		if (sides.isEmpty() || energyContainer.isEmpty()) {
			return;
		}
		SolarPanelArray array = energyContainer.getArray();
		FloatingLong maxOutput = getMaxOutput();
		if (array != null) {
			maxOutput = maxOutput.multiply(array.getPanelCount());
		}
		CableUtils.emit(sides, energyContainer, this, maxOutput);
	}

	@Override
	protected boolean checkCanSeeSun() {
		Level level = getLevel();
		if (level == null) {
			return false;
		}
		if (isOrbitDimension(level)) {
			return level.canSeeSky(worldPosition);
		}
		return super.checkCanSeeSun();
	}

	@Override
	public FloatingLong getProduction() {
		Level level = getLevel();
		if (level == null || solarCheck == null) {
			return FloatingLong.ZERO;
		}
		if (isOrbitDimension(level)) {
			if (!level.canSeeSky(worldPosition)) {
				return FloatingLong.ZERO;
			}
			return getConfiguredMax();
		}
		if (!solarCheck.canSeeSun()) {
			return FloatingLong.ZERO;
		}
		float multiplier = solarCheck.getPeakMultiplier();
		if (level.isRaining() || level.isThundering()) {
			multiplier = multiplier * SolarPanelConfig.getRainPenalty();
		}
		return getConfiguredMax().multiply(getBrightnessMultiplier(level) * multiplier);
	}

	@Override
	protected void recheckSettings() {
		Level level = getLevel();
		if (level == null) {
			return;
		}
		solarCheck = new SolarCheck(level, worldPosition);
		float peak = solarCheck.getPeakMultiplier();
		if (isOrbitDimension(level)) {
			peak = 1.0F;
		}
		updateMaxOutputRaw(getConfiguredMax().multiply(peak));
	}

	@Override
	protected FloatingLong getConfiguredMax() {
		return SolarPanelConfig.getProduction();
	}

	@Override
	public FloatingLong getProductionRate() {
		return lastProductionAmount;
	}

	@Override
	public boolean persists(SubstanceType type) {
		if (type == SubstanceType.ENERGY) {
			return false;
		}
		return super.persists(type);
	}

	@Override
	public WrenchResult tryWrench(BlockState state, Player player, InteractionHand hand, BlockHitResult rayTrace) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown() || !stack.is(CmiItemTags.WRENCH)) {
			return super.tryWrench(state, player, hand, rayTrace);
		}
		Direction side = rayTrace.getDirection();
		if (side.getAxis().isVertical()) {
			side = player.getDirection().getOpposite();
		}
		Level level = getLevel();
		if (level == null) {
			return WrenchResult.PASS;
		}
		BooleanProperty property = SolarPanelPortState.property(side);
		BlockState newState = state.setValue(property, !state.getValue(property));
		level.setBlockAndUpdate(worldPosition, newState);
		return WrenchResult.SUCCESS;
	}

	@Override
	public void load(CompoundTag nbt) {
		super.load(nbt);
		loadedEnergy = null;
		if (nbt.contains(NBT_STORED_ENERGY)) {
			loadedEnergy = FloatingLong.parseFloatingLong(nbt.getString(NBT_STORED_ENERGY));
		}
	}

	@Override
	public void saveAdditional(CompoundTag nbt) {
		super.saveAdditional(nbt);
		nbt.putString(NBT_STORED_ENERGY, String.valueOf(energyContainer.getEnergy()));
	}

	// 供能力槽读取的能量容器
	public SolarPanelEnergyContainer getPanelEnergyContainer() {
		return energyContainer;
	}

	// 绑定所属组网
	public void bindArray(SolarPanelArray array) {
		energyContainer.bindArray(array);
	}

	// 解除组网绑定
	public void unbindArray() {
		energyContainer.unbindArray();
	}

	// 存档中读出的能量, 供组网重建使用
	@Nullable
	public FloatingLong getLoadedEnergy() {
		return loadedEnergy;
	}

	public void clearLoadedEnergy() {
		loadedEnergy = null;
	}

	// 当前组网, 未组网时为 null
	@Nullable
	public SolarPanelArray getArray() {
		return energyContainer.getArray();
	}

	public FloatingLong getStoredEnergy() {
		return energyContainer.getEnergy();
	}

	public FloatingLong getMaxStoredEnergy() {
		return energyContainer.getMaxEnergy();
	}

	public Set<Direction> getOutputSides() {
		EnumSet<Direction> result = EnumSet.noneOf(Direction.class);
		BlockState state = getBlockState();
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BooleanProperty property = SolarPanelPortState.property(direction);
			if (state.hasProperty(property) && state.getValue(property)) {
				result.add(direction);
			}
		}
		return result;
	}

	public boolean isOutputSide(Direction direction) {
		if (!direction.getAxis().isHorizontal()) {
			return false;
		}
		BlockState state = getBlockState();
		BooleanProperty property = SolarPanelPortState.property(direction);
		if (!state.hasProperty(property)) {
			return false;
		}
		return state.getValue(property);
	}

	// 判断维度是否按轨道处理
	public boolean isOrbitDimension(Level level) {
		ResourceLocation dimension = level.dimension().location();
		for (String id : SolarPanelConfig.getOrbitDimensions()) {
			if (dimension.toString().equals(id)) {
				return true;
			}
		}
		String keyword = SolarPanelConfig.getOrbitKeyword();
		if (keyword.isEmpty()) {
			return false;
		}
		if (dimension.getPath().contains(keyword)) {
			return true;
		}
		if (level.dimensionType().effectsLocation().getPath().contains(keyword)) {
			return true;
		}
		return getBiomePath(level).contains(keyword);
	}

	// 取当前位置生物群系路径
	private String getBiomePath(Level level) {
		return level.getBiome(worldPosition).unwrap().left().map((key) -> {
			return key.location().getPath();
		}).orElse("");
	}
}
