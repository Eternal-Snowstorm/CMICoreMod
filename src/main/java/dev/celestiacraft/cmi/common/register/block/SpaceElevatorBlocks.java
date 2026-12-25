package dev.celestiacraft.cmi.common.register.block;

import com.simibubi.create.AllTags;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.GeneralAstronauticPlatformBlock;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.GeneralAstronauticPlatformBlockItem;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.io.AstronauticPlatformIoPortBlock;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.SpaceElevatorBaseConsoleBlock;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.SpaceElevatorBaseConsoleBlockItem;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.io.SpaceElevatorIoPortBlock;
import dev.celestiacraft.cmi.common.block.space_elevator_top.SpaceElevatorTopBlock;
import dev.celestiacraft.cmi.common.block.space_elevator_top.SpaceElevatorTopBlockItem;
import dev.celestiacraft.cmi.common.register.CmiCreativeTabs;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class SpaceElevatorBlocks {
	public static final BlockEntry<SpaceElevatorBaseConsoleBlock> SPACE_ELEVATOR_BASE_CONSOLE;
	public static final BlockEntry<SpaceElevatorIoPortBlock> SPACE_ELEVATOR_IO_PORT;
	public static final BlockEntry<SpaceElevatorTopBlock> SPACE_ELEVATOR_TOP;
	public static final BlockEntry<GeneralAstronauticPlatformBlock> GENERAL_ASTRONAUTIC_PLATFORM;
	public static final BlockEntry<AstronauticPlatformIoPortBlock> ASTRONAUTIC_PLATFORM_IO_PORT;

	static {
		SPACE_ELEVATOR_BASE_CONSOLE = Cmi.REGISTRATE.block("space_elevator_base_console", SpaceElevatorBaseConsoleBlock::new)
				.initialProperties(SharedProperties::stone)
				.properties(BlockBehaviour.Properties::noOcclusion)
				.item(SpaceElevatorBaseConsoleBlockItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(SpaceElevatorBaseConsoleBlockItem.genItemModel())
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(BlockTags.NEEDS_IRON_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(SpaceElevatorBaseConsoleBlock.genBlockState())
				.register();

		SPACE_ELEVATOR_IO_PORT = Cmi.REGISTRATE.block("space_elevator_io_port", SpaceElevatorIoPortBlock::new)
				.initialProperties(SharedProperties::stone)
				.blockstate(SpaceElevatorIoPortBlock.genBlockState())
				.item()
				.tab(CmiCreativeTabs.CMI)
				.build()
				.register();

		SPACE_ELEVATOR_TOP = Cmi.REGISTRATE.block("space_elevator_top", SpaceElevatorTopBlock::new)
				.initialProperties(SharedProperties::stone)
				.properties(BlockBehaviour.Properties::noOcclusion)
				.item(SpaceElevatorTopBlockItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(SpaceElevatorTopBlock.genItemModel())
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(BlockTags.NEEDS_IRON_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(SpaceElevatorTopBlock.genBlockState())
				.register();

		GENERAL_ASTRONAUTIC_PLATFORM = Cmi.REGISTRATE.block("general_astronautic_platform", GeneralAstronauticPlatformBlock::new)
				.initialProperties(SharedProperties::stone)
				.properties(BlockBehaviour.Properties::noOcclusion)
				.item(GeneralAstronauticPlatformBlockItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(GeneralAstronauticPlatformBlockItem.genItemModel())
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(BlockTags.NEEDS_IRON_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(GeneralAstronauticPlatformBlock.genBlockState())
				.register();

		ASTRONAUTIC_PLATFORM_IO_PORT = Cmi.REGISTRATE.block("astronautic_platform_io_port", AstronauticPlatformIoPortBlock::new)
				.initialProperties(SharedProperties::stone)
				.blockstate(SpaceElevatorIoPortBlock.genBlockState())
				.item()
				.tab(CmiCreativeTabs.CMI)
				.build()
				.register();
	}

	public static void register() {
		Cmi.LOGGER.info("{} Space Elevator Blocks Registered!", Cmi.NAME);
	}
}