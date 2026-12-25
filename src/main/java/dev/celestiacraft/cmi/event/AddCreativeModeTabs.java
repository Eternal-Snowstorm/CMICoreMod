package dev.celestiacraft.cmi.event;

import com.simibubi.create.AllItems;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlocks;
import dev.celestiacraft.cmi.common.register.CmiCreativeTabs;
import dev.celestiacraft.cmi.utils.ModResources;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD)
public class AddCreativeModeTabs {
	@SubscribeEvent
	public static void onCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
		ResourceKey<CreativeModeTab> key = event.getTabKey();

		if (key.equals(CmiCreativeTabs.MACHINES.getKey())) {
			event.accept(SolarPanelBlocks.SOLAR_PANEL.asItem());
		}

		if (key.equals(CmiCreativeTabs.MECHANISMS.getKey())) {
			event.accept(AllItems.PRECISION_MECHANISM.get());
			event.accept(ModResources.RESSTONE_MODULE.getItem());
		}
	}
}