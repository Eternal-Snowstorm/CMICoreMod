package dev.celestiacraft.cmi.event;

import com.simibubi.create.AllItems;
import dev.celestiacraft.cmi.api.register.block.MetalCogWheelRegister;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlocks;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketTier;
import dev.celestiacraft.cmi.common.register.block.IoDebugBlocks;
import dev.celestiacraft.cmi.common.register.block.MachineBlocks;
import dev.celestiacraft.cmi.common.register.block.OtherBlocks;
import dev.celestiacraft.cmi.common.register.block.SpaceElevatorBlocks;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.common.register.CmiCreativeTabs;
import dev.celestiacraft.cmi.common.register.CmiItem;
import dev.celestiacraft.cmi.utils.ModResources;
import dev.celestiacraft.libs.utils.TabUtils;
import dev.latvian.mods.kubejs.KubeJS;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD)
public class AddCreativeModeTabs {
	private static final ResourceKey<CreativeModeTab> KUBEJS_TAB = TabUtils.getTabKey(KubeJS.id("tab"));

	@SubscribeEvent
	public static void onCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
		ResourceKey<CreativeModeTab> key = event.getTabKey();

		if (key.equals(KUBEJS_TAB)) {
			List.of(
					OtherBlocks.NAHUATL_SCAFFOLD,
					OtherBlocks.BLAZEWOOD_SCAFFOLD,
					OtherBlocks.IRON_SCAFFOLD,
					SpaceElevatorBlocks.GENERAL_ASTRONAUTIC_PLATFORM,
					SpaceElevatorBlocks.SPACE_ELEVATOR_BASE_CONSOLE,
					SpaceElevatorBlocks.SPACE_ELEVATOR_TOP
			).forEach((block) -> {
				event.accept(block.asItem());
			});

			List.of(
					CmiItem.INITIAL_ITEM_KIT,
					CmiItem.HANDHELE_CRAFTING_TABLE,
					CmiItem.SIMPLE_BATTERY,
					CmiItem.METAL_DETECTOR,
					CmiItem.DIGITAL_LOCATOR
			).forEach((item) -> {
				event.accept(item.asItem());
			});

			MetalCogWheelRegister.COMMON_LIST.forEach((cogwheel) -> {
				event.accept(cogwheel.asItem());
			});

			for (CargoRocketTier tier : CargoRocketTier.values()) {
				event.accept(CmiItem.cargoRocket(tier).asItem());
			}
		}

		if (key.equals(CmiCreativeTabs.MACHINES.getKey())) {
			event.accept(SolarPanelBlocks.SOLAR_PANEL.asItem());
			List.of(
					WallBlocks.WATER_WELL,
					WallBlocks.LAVA_WELL,
					WallBlocks.BLAZING_BLOOD_WELL,
					MachineBlocks.ACCELERATOR,
					MachineBlocks.ACCELERATOR_MOTOR,
					MachineBlocks.VOID_DUST_COLLECTOR,
					MachineBlocks.BELT_GRINDER,
					MachineBlocks.GEOTHERMAL_GENERATOR
			).forEach((block) -> {
				event.accept(block.asItem());
			});
		}

		if (key.equals(CmiCreativeTabs.MECHANISMS.getKey())) {
			event.accept(AllItems.PRECISION_MECHANISM.get());
			event.accept(ModResources.RESSTONE_MODULE.getItem());
		}

		if (key.equals(CmiCreativeTabs.PONDER_IO_BLOCK.getKey())) {
			IoDebugBlocks.all().forEach((block) -> {
				event.accept(block.asItem());
			});
		}
	}
}
