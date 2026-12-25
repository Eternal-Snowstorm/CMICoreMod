package dev.celestiacraft.cmi.common.register;

import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.api.client.ItemModelGen;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketTier;
import dev.celestiacraft.cmi.common.item.*;
import dev.celestiacraft.cmi.common.item.tool.DigitalLocator;
import dev.celestiacraft.cmi.common.item.tool.MetalDetector;
import dev.celestiacraft.cmi.common.item.tool.crafting_table.HandheleCraftingTableItem;
import dev.celestiacraft.cmi.common.register.item.TConTools;
import dev.celestiacraft.cmi.tags.CmiItemTags;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.Tags;

import java.util.EnumMap;
import java.util.Map;

public class CmiItem {
	private static final Map<CargoRocketTier, ItemEntry<CargoRocketItem>> CARGO_ROCKETS =
			new EnumMap<>(CargoRocketTier.class);

	public static final ItemEntry<TestBrushItem> TEST_BRUSH;
	public static final ItemEntry<MysticPomeloItem> MYSTIC_POMELO;
	public static final ItemEntry<SimpleBatteryItem> SIMPLE_BATTERY;
	public static final ItemEntry<ForgeSpawnEggItem> QI_MONTH_EGG;
	public static final ItemEntry<InitialItemKitItem> INITIAL_ITEM_KIT;
	public static final ItemEntry<HandheleCraftingTableItem> HANDHELE_CRAFTING_TABLE;
	public static final ItemEntry<NutritionSyringeItem> NUTRITION_SYRINGE;
	public static final ItemEntry<MetalDetector> METAL_DETECTOR;
	public static final ItemEntry<DigitalLocator> DIGITAL_LOCATOR;

	public static ItemEntry<CargoRocketItem> cargoRocket(CargoRocketTier tier) {
		return CARGO_ROCKETS.get(tier);
	}

	static {
		for (CargoRocketTier tier : CargoRocketTier.values()) {
			ItemEntry<CargoRocketItem> entry = Cmi.REGISTRATE.item(tier.registryName(), (properties) -> {
						return new CargoRocketItem(tier, () -> {
							return CmiEntity.cargoRocket(tier).get();
						}, properties);
					})
					.model(NonNullBiConsumer.noop())
					.register();
			CARGO_ROCKETS.put(tier, entry);
		}

		METAL_DETECTOR = Cmi.REGISTRATE.item("metal_detector", MetalDetector::new)
				.tab(CmiCreativeTabs.CMI)
				.tag(Tags.Items.TOOLS)
				.model(ItemModelGen.handheld("item/tool/metal_detector"))
				.recipe((context, provider) -> {
					ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, context.get())
							.pattern(" AA")
							.pattern(" BA")
							.pattern("B  ")
							.define('A', Tags.Items.GEMS_DIAMOND)
							.define('B', Tags.Items.RODS_WOODEN)
							.unlockedBy("diamond", RegistrateRecipeProvider.has(Tags.Items.GEMS_DIAMOND))
							.save(provider, Cmi.loadResource("minecraft/crafting/shaped/" + context.getName()));
				})
				.register();
		DIGITAL_LOCATOR = Cmi.REGISTRATE.item("digital_locator", DigitalLocator::new)
				.tab(CmiCreativeTabs.CMI)
				.model(NonNullBiConsumer.noop())
				.register();
		TEST_BRUSH = Cmi.REGISTRATE.item("test_brush", TestBrushItem::new)
				.register();
		NUTRITION_SYRINGE = Cmi.REGISTRATE.item("nutrition_syringe", NutritionSyringeItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(NonNullBiConsumer.noop())
				.register();
		MYSTIC_POMELO = Cmi.REGISTRATE.item("mystic_pomelo", MysticPomeloItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.generated("item/mystic_pomelo"))
				.register();
		SIMPLE_BATTERY = Cmi.REGISTRATE.item("simple_battery", SimpleBatteryItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.generated("item/simple_battery"))
				.register();
		INITIAL_ITEM_KIT = Cmi.REGISTRATE.item("initial_item_kit", InitialItemKitItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(NonNullBiConsumer.noop())
				.register();
		HANDHELE_CRAFTING_TABLE = Cmi.REGISTRATE.item("handheld_crafting_table", HandheleCraftingTableItem::new)
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.handheld("item/tool/handheld_crafting_table"))
				.recipe((context, provider) -> {
					ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, context.get())
							.requires(CmiItemTags.WORKBENCHES)
							.unlockedBy("crafting_table", RegistrateRecipeProvider.has(CmiItemTags.WORKBENCHES))
							.save(provider, Cmi.loadResource("minecraft/crafting/shapeless/" + context.getName()));
				})
				.register();
		QI_MONTH_EGG = Cmi.REGISTRATE.item("qi_month_spawn_egg", (properties) -> {
					return new ForgeSpawnEggItem(
							CmiEntity.QI_MONTH,
							0x2E2E2E,
							0x8A8A8A,
							properties
					);
				})
				.tab(CmiCreativeTabs.CMI)
				.model(ItemModelGen.withModel(ResourceLocation.withDefaultNamespace("item/template_spawn_egg")))
				.register();
	}

	public static void register() {
		TConTools.register();
		Cmi.LOGGER.info("{} Items Registered!", Cmi.NAME);
	}
}