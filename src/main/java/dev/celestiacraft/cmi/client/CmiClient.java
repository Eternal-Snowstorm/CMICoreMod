package dev.celestiacraft.cmi.client;

import dev.celestiacraft.cmi.client.block.CmiBlockPartialModel;
import dev.celestiacraft.cmi.client.block.CmiSpriteShiftEntry;
import dev.celestiacraft.cmi.client.overlay.DivingBacktankAirOverlay;
import dev.celestiacraft.cmi.client.overlay.NetherBacktankAirOverlay;
import dev.celestiacraft.cmi.client.overlay.SpaceElevatorConstructionOverlay;
import dev.celestiacraft.cmi.client.overlay.SpaceElevatorFlightOverlay;
import dev.celestiacraft.cmi.client.ponder.CmiPonderPlugin;
import dev.celestiacraft.cmi.client.render.SpaceElevatorHudRenderer;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.block.general_astronautic_platform.render.GeneralAstronauticPlatformRenderer;
import dev.celestiacraft.cmi.common.block.metal_cogwheel.MetalCogWheelPartial;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelBlocks;
import dev.celestiacraft.cmi.common.block.solar_panel.SolarPanelRenderer;
import dev.celestiacraft.cmi.common.block.space_elevator_base_console.render.SpaceElevatorBaseConsoleRenderer;
import dev.celestiacraft.cmi.common.block.space_elevator_top.SpaceElevatorTopRenderer;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketRenderer;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketTier;
import dev.celestiacraft.cmi.common.entity.coin_projectile.CoinProjectileRenderer;
import dev.celestiacraft.cmi.common.entity.dev.qi_month.QiMonthRenderer;
import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorRenderer;
import dev.celestiacraft.cmi.common.item.tool.DigitalLocator;
import dev.celestiacraft.cmi.common.register.CmiBlockEntity;
import dev.celestiacraft.cmi.common.register.CmiEntity;
import dev.celestiacraft.cmi.common.register.CmiItem;
import dev.celestiacraft.cmi.compat.thermal.render.ThermalDynamoRenderer;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Cmi.MODID, value = Dist.CLIENT)
public class CmiClient {
	public static void onCmiClient(IEventBus bus) {
		PonderIndex.addPlugin(new CmiPonderPlugin());

		bus.addListener(CmiClient::onClientSetup);
		bus.addListener(CmiClient::onRegisterRenderers);
		bus.addListener(CmiClient::onRegisterAdditionalModels);
		bus.addListener(SpaceElevatorHudRenderer::registerShaders);
		bus.addListener(NetherBacktankAirOverlay::register);
		bus.addListener(DivingBacktankAirOverlay::register);
		bus.addListener(SpaceElevatorFlightOverlay::register);
		bus.addListener(SpaceElevatorConstructionOverlay::register);
	}

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			CmiBlockPartialModel.init();
			CmiSpriteShiftEntry.init();

			MetalCogWheelPartial.register();

			ItemProperties.register(CmiItem.DIGITAL_LOCATOR.get(), Cmi.loadResource("bound"),
					(stack, level, entity, seed) -> {
						return DigitalLocator.isRecorded(stack) ? 1.0F : 0.0F;
					});

			EntityRenderers.register(CmiEntity.COIN_PROJECTILE.get(), CoinProjectileRenderer::new);
			EntityRenderers.register(CmiEntity.QI_MONTH.get(), QiMonthRenderer::new);
			EntityRenderers.register(CmiEntity.SPACE_ELEVATOR.get(), SpaceElevatorRenderer::new);
			for (CargoRocketTier tier : CargoRocketTier.values()) {
				EntityRenderers.register(CmiEntity.cargoRocket(tier).get(), CargoRocketRenderer::new);
			}

		});
	}

	@SubscribeEvent
	public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
		event.register(SolarPanelRenderer.PORT_MODEL);
		dev.celestiacraft.cmi.Cmi.LOGGER.info("[SolarPanel] registered additional model {}", SolarPanelRenderer.PORT_MODEL);
	}

	@SubscribeEvent
	public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(CmiBlockEntity.SPACE_ELEVATOR_BASE_CONSOLE.get(), (context) -> {
			return new SpaceElevatorBaseConsoleRenderer();
		});
		event.registerBlockEntityRenderer(CmiBlockEntity.SPACE_ELEVATOR_TOP.get(), (context) -> {
			return new SpaceElevatorTopRenderer();
		});
		event.registerBlockEntityRenderer(SolarPanelBlocks.SOLAR_PANEL_TILE.get(), (context) -> {
			return new SolarPanelRenderer();
		});
		event.registerBlockEntityRenderer(CmiBlockEntity.GENERAL_ASTRONAUTIC_PLATFORM.get(), (context) -> {
			return new GeneralAstronauticPlatformRenderer();
		});

		// Thermal 发电机的活塞臂
		ThermalDynamoRenderer.registerRenderers(event);
	}
}
