package dev.celestiacraft.cmi.common.register.block;

import com.simibubi.create.AllTags;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.api.client.ItemModelGen;
import dev.celestiacraft.cmi.common.block.accelerator.AcceleratorBlock;
import dev.celestiacraft.cmi.common.block.accelerator.AcceleratorItem;
import dev.celestiacraft.cmi.common.block.accelerator_motor.AcceleratorMotorBlock;
import dev.celestiacraft.cmi.common.block.accelerator_motor.AcceleratorMotorItem;
import dev.celestiacraft.cmi.common.block.belt_grinder.BeltGrinderBlock;
import dev.celestiacraft.cmi.common.block.geothermal_generator.GGBlock;
import dev.celestiacraft.cmi.common.block.geothermal_generator.GGItem;
import dev.celestiacraft.cmi.common.block.void_dust_collector.VoidDustCollectorBlock;
import dev.celestiacraft.cmi.common.block.void_dust_collector.VoidDustCollectorItem;
import dev.celestiacraft.cmi.common.register.CmiCreativeTabs;
import dev.celestiacraft.cmi.compat.create.CmiStress;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.common.Tags;

public class MachineBlocks {
	public static final BlockEntry<AcceleratorMotorBlock> ACCELERATOR_MOTOR;
	public static final BlockEntry<VoidDustCollectorBlock> VOID_DUST_COLLECTOR;
	public static final BlockEntry<BeltGrinderBlock> BELT_GRINDER;
	public static final BlockEntry<AcceleratorBlock> ACCELERATOR;
	public static final BlockEntry<GGBlock> GEOTHERMAL_GENERATOR;

	static {
		ACCELERATOR = Cmi.REGISTRATE.block("accelerator", AcceleratorBlock::new)
				.item(AcceleratorItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.withModel("block/accelerator"))
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(Tags.Blocks.NEEDS_WOOD_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(AcceleratorBlock.genBlockState())
				.register();

		ACCELERATOR_MOTOR = Cmi.REGISTRATE.block("accelerator_motor", AcceleratorMotorBlock::new)
				.initialProperties(SharedProperties::stone)
				.transform(CmiStress.setCapacity(0))
				.onRegister(BlockStressValues.setGeneratorSpeed(256, true))
				.item(AcceleratorMotorItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.withModel("block/accelerator_motor/item"))
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(Tags.Blocks.NEEDS_WOOD_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(AcceleratorMotorBlock.genBlockState())
				.register();

		VOID_DUST_COLLECTOR = Cmi.REGISTRATE.block("void_dust_collector", VoidDustCollectorBlock::new)
				.item(VoidDustCollectorItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.withModel("block/void_dust_collector/off"))
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(BlockTags.NEEDS_STONE_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(VoidDustCollectorBlock.genBlockState())
				.register();

		BELT_GRINDER = Cmi.REGISTRATE.block("mechanical_belt_grinder", BeltGrinderBlock::new)
				.initialProperties(SharedProperties::stone)
				.transform(CmiStress.setImpact(8.0))
				.item()
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.withModel("block/mechanical_belt_grinder/item"))
				.build()
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.tag(Tags.Blocks.NEEDS_WOOD_TOOL)
				.tag(AllTags.AllBlockTags.WRENCH_PICKUP.tag)
				.blockstate(BeltGrinderBlock.genBlockState())
				.register();

		GEOTHERMAL_GENERATOR = Cmi.REGISTRATE.block("geothermal_generator", GGBlock::new)
				.item(GGItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.withModel("block/geothermal_generator/off"))
				.build()
				.blockstate(GGBlock.genBlockState())
				.register();
	}

	public static void register() {
		Cmi.LOGGER.info("{} Machine Blocks Registered!", Cmi.NAME);
	}
}