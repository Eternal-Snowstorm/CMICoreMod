package dev.celestiacraft.cmi.datagen.language.type;

import dev.celestiacraft.cmi.datagen.language.LanguageGenerate;


public class OtherLanguage extends LanguageGenerate {
	public static void addLang() {
		addCustomLang(
				"description.cmi.solar_panel",
				"Generates energy from sunlight",
				"从阳光中产生能量"
		);
		addCustomLang(
				"jade.cmi.solar_panel.production",
				"Output: %1$s J/t (%2$s panels)",
				"当前产能: %1$s J/t (%2$s 块)"
		);
		addCustomLang(
				"jade.cmi.solar_panel.storage",
				"Storage: %1$s / %2$s J",
				"储能: %1$s / %2$s J"
		);
		addCustomLang(
				"jade.cmi.solar_panel.ports",
				"Ports: %1$s",
				"输出口: %1$s"
		);
		addLanguage(
				"message",
				"notFindItem",
				"Not Find Item!",
				"未找到物品!"
		);
		addCreativeTabLang(
				"mechanisms",
				"Cmi: Mechanisms",
				"构件与革新: 构件"
		);
		addCreativeTabLang(
				"machines",
				"Cmi: Machines",
				"构件与革新: 机器"
		);
		addCreativeTabLang(
				"ponder_io_block",
				"Cmi: PonderIOBlock",
				"构件与革新: 思索IO方块"
		);
		addCustomLang(
				"curios.identifier.mechanisms",
				"Mechanisms",
				"构件"
		);
		addLanguage(
				"multiblock.building",
				"water_pump",
				"Multiblock Water Pump Build",
				"多方块水井搭建"
		);
		addBiomeLanguage(
				"andesite_cave",
				"Andesite Cave",
				"安山岩洞窟"
		);
		addLanguage(
				"pattern",
				"mechanism",
				"Mechanism",
				"构件"
		);
		addLanguage(
				"config.jade",
				"plugin_cmi.common",
				"CMI",
				"CMI"
		);
		addLanguage(
				"info",
				"metal_detector.not",
				"No search for anything of value",
				"没有什么有用的东西"
		);
		addLanguage(
				"info",
				"metal_detector.have",
				"Searching on [%s, %s, %s] have %s",
				"在[%s, %s, %s]搜寻到%s"
		);
		addRecipeLang(
				"freezing",
				"Freezing",
				"冷冻"
		);
		addRecipeLang(
				"grinding",
				"Grinding",
				"打磨"
		);
		addRadialLang(
				"open_quest",
				"Open Quests",
				"打开任务书"
		);
		addRadialLang(
				"open_guide",
				"Open AE2 Guide",
				"打开AE2指南"
		);
		addRadialLang(
				"open_ponder",
				"Open Ponder",
				"打开思索索引"
		);
		addRadialLang(
				"wrench",
				"Pickup A Wrench",
				"拿起扳手"
		);
		addRadialLang(
				"net_tool",
				"Pickup A Network Tool",
				"拿起网络工具"
		);
		addRadialLang(
				"configurator",
				"Pickup A Configurator",
				"拿起配置器"
		);
		addCustomLang(
				"jade.cmi.cardboard_box.type",
				"Type: $1$s",
				"类型: $1$s"
		);
		addCustomLang(
				"cardboard_box.mekanism.block_entity.spawn_type",
				"Spawns: %1$s",
				"生成: %1$s"
		);
		addCustomLang(
				"recipe.condition.cmi:block_exist",
				"Block Exist",
				"方块存在"
		);
		addCustomLang(
				"recipe.condition.block_exist.tooltip",
				"Structure has at least 1 of [%s]",
				"结构中至少存在 1 个 [%s] 方块"
		);
	}
}
