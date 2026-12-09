package dev.celestiacraft.cmi.compat.adastra;

import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllTags;

import dev.celestiacraft.cmi.common.block.general_astronautic_platform.GeneralAstronauticPlatformBlock;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.io.IoPortShape;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.io.SpaceElevatorIoPortBlock;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.SpaceElevatorBaseConsoleBlockEntity;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.structure.SpaceElevatorBaseStructure;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketEntity;
import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorChunkLoader;
import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorEntity;
import dev.celestiacraft.cmi.common.recipe.space_elevator_construction.FluidIngredientEntry;
import dev.celestiacraft.cmi.common.recipe.space_elevator_construction.SpaceElevatorConstructionRecipe;
import dev.celestiacraft.cmi.common.register.block.SpaceElevatorBlocks;
import dev.celestiacraft.cmi.common.register.CmiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;

public class SpaceElevatorConstructionHandler {
	private static final double MAX_USE_DISTANCE_SQR = 64.0D;
	private static final double EXISTING_ELEVATOR_RADIUS = 4.0D;
	private static final double GROUND_BASE_LINK_RADIUS = 16.0D;
	public static final double PLATFORM_SURFACE_OFFSET = 2.0D + 1.0D / 16.0D;
	public static final int SUMMON_TIMEOUT_TICKS = 10;
	private static final double ROCKET_DETECTION_HALF_WIDTH = 2.5D;
	private static final double ROCKET_DETECTION_HEIGHT = 8.0D;

	public static boolean isWrench(ItemStack stack) {
		return stack.is(AllTags.AllItemTags.WRENCH.tag);
	}

	public static boolean isAnchorBlock(Level level, BlockPos pos) {
		return level.getBlockState(pos).is(SpaceElevatorBlocks.SPACE_ELEVATOR_BASE_CONSOLE.get());
	}

	@Nullable
	public static BlockPos resolveAnchorPos(Level level, BlockPos clickedPos) {
		BlockState state = level.getBlockState(clickedPos);
		if (!(state.getBlock() instanceof SpaceElevatorIoPortBlock)
				|| state.getValue(SpaceElevatorIoPortBlock.SHAPE) != IoPortShape.SCREEN_CENTER) {
			return null;
		}
		BlockPos controller = clickedPos.subtract(SpaceElevatorBaseStructure.CENTER_SCREEN_OFFSET);
		return isAnchorBlock(level, controller) ? controller : null;
	}

	@Nullable
	public static BlockPos resolveLaunchPadAnchor(Level level, BlockPos clickedPos) {
		return GeneralAstronauticPlatformBlock.findPlatform(level, clickedPos);
	}

	public static boolean hasRocketOnPlatform(Level level, BlockPos platformPos) {
		return findRocketOnPlatform(level, platformPos) != null;
	}

	// 平台顶面高度, 放置与停靠共用同一计算
	public static double platformSurfaceY(BlockPos platformPos) {
		return platformPos.getY() + PLATFORM_SURFACE_OFFSET;
	}

	// 查找停放在平台顶面的火箭实体
	@Nullable
	public static CargoRocketEntity findRocketOnPlatform(Level level, BlockPos platformPos) {
		double surfaceY = platformSurfaceY(platformPos);
		AABB bounds = new AABB(
				platformPos.getX() + 0.5D - ROCKET_DETECTION_HALF_WIDTH,
				surfaceY,
				platformPos.getZ() + 0.5D - ROCKET_DETECTION_HALF_WIDTH,
				platformPos.getX() + 0.5D + ROCKET_DETECTION_HALF_WIDTH,
				surfaceY + ROCKET_DETECTION_HEIGHT,
				platformPos.getZ() + 0.5D + ROCKET_DETECTION_HALF_WIDTH
		);
		List<CargoRocketEntity> rockets = level.getEntitiesOfClass(CargoRocketEntity.class, bounds, CargoRocketEntity::isAlive);
		if (rockets.isEmpty()) {
			return null;
		}
		return rockets.get(0);
	}

	public static boolean isWithinUseRange(Player player, BlockPos pos) {
		return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= MAX_USE_DISTANCE_SQR;
	}

	@Nullable
	public static SpaceElevatorConstructionRecipe getRecipe(Level level) {
		return SpaceElevatorConstructionRecipe.getRecipe(level);
	}

	public static int[] getStoredCounts(ServerLevel level, BlockPos anchorPos, int ingredientCount) {
		SpaceElevatorBaseConsoleBlockEntity console = getConsole(level, anchorPos);
		SpaceElevatorConstructionRecipe recipe = getRecipe(level);
		if (console == null || recipe == null) {
			return new int[ingredientCount];
		}
		return countMaterials(console, recipe, ingredientCount);
	}

	public static int[] getStoredFluidAmounts(ServerLevel level, BlockPos anchorPos, int fluidIngredientCount) {
		SpaceElevatorBaseConsoleBlockEntity console = getConsole(level, anchorPos);
		SpaceElevatorConstructionRecipe recipe = getRecipe(level);
		if (console == null || recipe == null) {
			return new int[fluidIngredientCount];
		}
		return countFluids(console, recipe, fluidIngredientCount);
	}

	@Nullable
	public static SpaceElevatorBaseConsoleBlockEntity getConsole(Level level, BlockPos anchorPos) {
		BlockEntity be = level.getBlockEntity(anchorPos);
		return be instanceof SpaceElevatorBaseConsoleBlockEntity console ? console : null;
	}

	private static int[] countMaterials(SpaceElevatorBaseConsoleBlockEntity console, SpaceElevatorConstructionRecipe recipe, int ingredientCount) {
		int[] result = new int[ingredientCount];
		ItemStackHandler items = console.getInputItems();
		int slots = items.getSlots();
		int recipeSize = Math.min(ingredientCount, recipe.ingredients().size());
		for (int i = 0; i < recipeSize; i++) {
			SpaceElevatorConstructionRecipe.IngredientEntry entry = recipe.ingredients().get(i);
			int count = 0;
			for (int slot = 0; slot < slots; slot++) {
				ItemStack stack = items.getStackInSlot(slot);
				if (stack.isEmpty() || !entry.ingredient().test(stack)) {
					continue;
				}
				count += stack.getCount();
			}
			result[i] = count;
		}
		return result;
	}

	private static int[] countFluids(SpaceElevatorBaseConsoleBlockEntity console, SpaceElevatorConstructionRecipe recipe, int fluidIngredientCount) {
		int[] result = new int[fluidIngredientCount];
		FluidTank[] tanks = console.getInputFluids();
		int recipeSize = Math.min(fluidIngredientCount, recipe.fluidIngredients().size());
		for (int i = 0; i < recipeSize; i++) {
			FluidIngredientEntry entry = recipe.fluidIngredients().get(i);
			int amount = 0;
			for (FluidTank tank : tanks) {
				FluidStack stack = tank.getFluid();
				if (stack.isEmpty() || !entry.test(stack)) {
					continue;
				}
				amount += stack.getAmount();
			}
			result[i] = amount;
		}
		return result;
	}

	public static boolean hasAllMaterials(ServerLevel level, BlockPos anchorPos, SpaceElevatorConstructionRecipe recipe) {
		SpaceElevatorBaseConsoleBlockEntity console = getConsole(level, anchorPos);
		if (console == null) {
			return false;
		}
		int[] itemCounts = countMaterials(console, recipe, recipe.ingredients().size());
		for (int i = 0; i < recipe.ingredients().size(); i++) {
			if (itemCounts[i] < recipe.ingredients().get(i).count()) {
				return false;
			}
		}
		int[] fluidCounts = countFluids(console, recipe, recipe.fluidIngredients().size());
		for (int i = 0; i < recipe.fluidIngredients().size(); i++) {
			if (fluidCounts[i] < recipe.fluidIngredients().get(i).amount()) {
				return false;
			}
		}
		return true;
	}

	private static void consumeMaterials(SpaceElevatorBaseConsoleBlockEntity console, SpaceElevatorConstructionRecipe recipe) {
		ItemStackHandler items = console.getInputItems();
		for (SpaceElevatorConstructionRecipe.IngredientEntry entry : recipe.ingredients()) {
			int remaining = entry.count();
			for (int slot = 0; slot < items.getSlots() && remaining > 0; slot++) {
				ItemStack stack = items.getStackInSlot(slot);
				if (stack.isEmpty() || !entry.ingredient().test(stack)) {
					continue;
				}
				int take = Math.min(remaining, stack.getCount());
				items.extractItem(slot, take, false);
				remaining -= take;
			}
		}
		FluidTank[] tanks = console.getInputFluids();
		for (FluidIngredientEntry entry : recipe.fluidIngredients()) {
			int remaining = entry.amount();
			for (FluidTank tank : tanks) {
				if (remaining <= 0) {
					break;
				}
				FluidStack stack = tank.getFluid();
				if (stack.isEmpty() || !entry.test(stack)) {
					continue;
				}
				int take = Math.min(remaining, stack.getAmount());
				FluidStack drainTarget = new FluidStack(stack, take);
				FluidStack drained = tank.drain(drainTarget, IFluidHandler.FluidAction.EXECUTE);
				remaining -= drained.getAmount();
			}
		}
	}

	public static boolean hasNearbyElevator(Level level, BlockPos anchorPos) {
		return getNearbyElevator(level, anchorPos) != null;
	}

	public static boolean hasOrbitalCounterpart(ServerLevel groundLevel, BlockPos groundAnchor) {
		ServerLevel orbitLevel = AdAstraSpaceElevatorTravelCompat.getOrbitLevel(groundLevel);
		if (orbitLevel == null) {
			return false;
		}
		SpaceElevatorLinkHandler.LinkTarget link = SpaceElevatorLinkHandler.findByGroundAnchor(
				orbitLevel, groundLevel.dimension(), groundAnchor);
		if (link == null || link.orbitAnchor() == null) {
			link = SpaceElevatorLinkHandler.findNearestByGroundBase(orbitLevel, groundLevel.dimension(), groundAnchor, GROUND_BASE_LINK_RADIUS);
			if (link == null || link.orbitAnchor() == null) {
				return false;
			}
			SpaceElevatorLinkHandler.setGroundAnchor(orbitLevel, link.stationPos(), groundAnchor);
		}
		if (SpaceElevatorLinkHandler.isElevatorPresent(orbitLevel, link.stationPos())) {
			return true;
		}
		BlockPos orbitAnchor = link.orbitAnchor();
		ChunkPos chunkPos = new ChunkPos(orbitAnchor);
		orbitLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, chunkPos, 1, orbitAnchor);
		orbitLevel.getChunk(chunkPos.x, chunkPos.z);
		AABB bounds = AABB.ofSize(Vec3.atCenterOf(orbitAnchor), 8.0D, 16.0D, 8.0D);
		boolean found = !orbitLevel.getEntitiesOfClass(SpaceElevatorEntity.class, bounds,
				entity -> entity.isAlive() && entity.isAnchoredTo(orbitAnchor)).isEmpty();
		if (found) {
			SpaceElevatorLinkHandler.setElevatorPresent(orbitLevel, link.stationPos(), true);
		}
		return found;
	}

	// 本地无电梯时解析对端锚点并强加载, 等待实体加入世界
	@Nullable
	public static SummonRequest prepareSummon(ServerLevel level, BlockPos anchorPos) {
		if (getNearbyElevator(level, anchorPos) != null) {
			SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤跳过: 本地已有电梯 维度={} 锚点={}", level.dimension().location(), anchorPos);
			return null;
		}

		ServerLevel counterpartLevel = null;
		BlockPos counterpartAnchor = null;
		if (AdAstraSpaceElevatorTravelCompat.isOrbitDimension(level.dimension())) {
			SpaceElevatorLinkHandler.LinkTarget link = SpaceElevatorLinkHandler.findByOrbitDockAnchor(level, anchorPos);
			if (link == null) {
				link = SpaceElevatorLinkHandler.findByOrbitAnchor(level, anchorPos);
			}
			if (link == null || link.groundDimension() == null || link.groundAnchor() == null) {
				SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤失败: 轨道端没有可用的地面链路 维度={} 锚点={}", level.dimension().location(), anchorPos);
				return null;
			}
			counterpartLevel = level.getServer().getLevel(link.groundDimension());
			counterpartAnchor = link.groundAnchor();
		} else {
			counterpartLevel = AdAstraSpaceElevatorTravelCompat.getOrbitLevel(level);
			if (counterpartLevel == null) {
				return null;
			}
			SpaceElevatorLinkHandler.LinkTarget link = SpaceElevatorLinkHandler.findByGroundAnchor(counterpartLevel, level.dimension(), anchorPos);
			if (link == null) {
				link = SpaceElevatorLinkHandler.findNearestByGroundBase(counterpartLevel, level.dimension(), anchorPos, GROUND_BASE_LINK_RADIUS);
			}
			if (link == null || link.orbitAnchor() == null) {
				SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤失败: 地面端没有可用的轨道链路 维度={} 锚点={}", level.dimension().location(), anchorPos);
				return null;
			}
			SpaceElevatorLinkHandler.setGroundAnchor(counterpartLevel, link.stationPos(), anchorPos);
			counterpartAnchor = link.orbitAnchor();
		}

		if (counterpartLevel == null || counterpartAnchor == null) {
			SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤失败: 对端维度或锚点不可用");
			return null;
		}

		String ticketId = UUID.randomUUID().toString();
		SpaceElevatorChunkLoader.hold(counterpartLevel, counterpartAnchor, ticketId);
		SpaceElevatorChunkLoader.loadCenter(counterpartLevel, counterpartAnchor);
		SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤开始: 对端维度={} 对端锚点={} 临时票据={} {}", counterpartLevel.dimension().location(), counterpartAnchor, ticketId, SpaceElevatorChunkLoader.describeAnchorState(counterpartLevel, counterpartAnchor));
		return new SummonRequest(counterpartLevel, counterpartAnchor, ticketId);
	}

	// 释放召唤请求持有的临时加载票据
	public static void finishSummon(SummonRequest request) {
		SpaceElevatorChunkLoader.release(request.level(), request.anchor(), request.ticketId());
		SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤结束: 对端维度={} 对端锚点={} 临时票据={} {}", request.level().dimension().location(), request.anchor(), request.ticketId(), SpaceElevatorChunkLoader.describeAnchorState(request.level(), request.anchor()));
	}

	// 对端电梯被加载后触发发射, 发射后由电梯自行持有加载票据
	public static boolean tryCompleteSummon(SummonRequest request) {
		ServerLevel counterpartLevel = request.level();
		BlockPos counterpartAnchor = request.anchor();
		SpaceElevatorChunkLoader.loadCenter(counterpartLevel, counterpartAnchor);
		SpaceElevatorEntity counterpart = getNearbyElevator(counterpartLevel, counterpartAnchor);
		if (counterpart == null) {
			SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤等待: 对端暂无电梯 维度={} 锚点={} {}", counterpartLevel.dimension().location(), counterpartAnchor, SpaceElevatorChunkLoader.describeAnchorState(counterpartLevel, counterpartAnchor));
			return false;
		}
		if (counterpart.isCurrentlyTransporting() || !counterpart.getPassengers().isEmpty()) {
			SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤失败: 对端电梯忙碌 状态={} 乘客={} {}", counterpart.describeCurrentState(), counterpart.getPassengers().size(), SpaceElevatorChunkLoader.describeAnchorState(counterpartLevel, counterpartAnchor));
			return false;
		}
		boolean launched = counterpart.requestLaunchByRedstone();
		if (launched) {
			counterpart.holdAnchorChunks();
		}
		SpaceElevatorChunkLoader.log("[SpaceElevator] 召唤触发: 对端维度={} 锚点={} 结果={} 状态={} {}", counterpartLevel.dimension().location(), counterpartAnchor, launched, counterpart.describeCurrentState(), SpaceElevatorChunkLoader.describeAnchorState(counterpartLevel, counterpartAnchor));
		return launched;
	}

	@Nullable
	public static SpaceElevatorEntity getNearbyElevator(Level level, BlockPos anchorPos) {
		Vec3 center = Vec3.atCenterOf(anchorPos);
		AABB bounds = AABB.ofSize(center, EXISTING_ELEVATOR_RADIUS * 2.0D, 8.0D, EXISTING_ELEVATOR_RADIUS * 2.0D);
		return level.getEntitiesOfClass(SpaceElevatorEntity.class, bounds, entity -> entity.isAlive() && entity.isAnchoredTo(anchorPos))
				.stream()
				.findFirst()
				.orElse(null);
	}

	public static ConstructResult tryConstruct(ServerPlayer player, BlockPos anchorPos) {
		ServerLevel level = player.serverLevel();
		if (!isWithinUseRange(player, anchorPos)) {
			return ConstructResult.TOO_FAR;
		}
		if (!isAnchorBlock(level, anchorPos)) {
			return ConstructResult.INVALID_ANCHOR;
		}

		SpaceElevatorConstructionRecipe recipe = getRecipe(level);
		if (recipe == null) {
			return ConstructResult.NO_RECIPE;
		}
		if (hasNearbyElevator(level, anchorPos)) {
			return ConstructResult.ALREADY_PRESENT;
		}
		if (hasOrbitalCounterpart(level, anchorPos)) {
			return ConstructResult.ALREADY_IN_ORBIT;
		}
		boolean creativeBypass = player.isCreative() || player.isSpectator();
		if (!creativeBypass && !hasAllMaterials(level, anchorPos, recipe)) {
			return ConstructResult.NOT_ENOUGH_MATERIALS;
		}

		if (!spawnElevator(level, anchorPos)) {
			return ConstructResult.SPAWN_FAILED;
		}
		AdAstraSpaceElevatorTravelCompat.bindConstructedGroundAnchor(level, anchorPos);
		SpaceElevatorLinkHandler.markElevatorPresent(level, anchorPos, true);
		if (!creativeBypass) {
			SpaceElevatorBaseConsoleBlockEntity console = getConsole(level, anchorPos);
			if (console != null) {
				consumeMaterials(console, recipe);
			}
		}
		playFeedback(level, anchorPos);
		return ConstructResult.SUCCESS;
	}

	private static boolean spawnElevator(ServerLevel level, BlockPos anchorPos) {
		SpaceElevatorEntity elevator = CmiEntity.SPACE_ELEVATOR.get().create(level);
		if (elevator == null) {
			return false;
		}

		elevator.setAnchor(anchorPos);
		elevator.setYRot(180.0F);
		elevator.setYBodyRot(180.0F);
		level.addFreshEntity(elevator);
		return true;
	}

	private static void playFeedback(ServerLevel level, BlockPos anchorPos) {
		level.playSound(null, anchorPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9F, 1.3F);
		level.sendParticles(ParticleTypes.END_ROD, anchorPos.getX() + 0.5D, anchorPos.getY() + 1.05D, anchorPos.getZ() + 0.5D, 24, 0.55D, 0.8D, 0.55D, 0.02D);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, anchorPos.getX() + 0.5D, anchorPos.getY() + 1.15D, anchorPos.getZ() + 0.5D, 12, 0.35D, 0.35D, 0.35D, 0.01D);
	}

	// 一次召唤请求, 记录对端世界, 锚点与临时票据句柄
	public record SummonRequest(ServerLevel level, BlockPos anchor, String ticketId) {
	}

	public enum ConstructResult {
		SUCCESS("text.cmi.space_elevator.success"),
		ALREADY_PRESENT("text.cmi.space_elevator.already_present"),
		ALREADY_IN_ORBIT("text.cmi.space_elevator.already_in_orbit"),
		NOT_ENOUGH_MATERIALS("text.cmi.space_elevator.not_enough_materials"),
		INVALID_ANCHOR("text.cmi.space_elevator.invalid_anchor"),
		NO_RECIPE("text.cmi.space_elevator.no_recipe"),
		SPAWN_FAILED("text.cmi.space_elevator.spawn_failed"),
		TOO_FAR("text.cmi.space_elevator.too_far");

		private final String translationKey;

		ConstructResult(String translationKey) {
			this.translationKey = translationKey;
		}

		public String translationKey() {
			return translationKey;
		}
	}
}
