package dev.celestiacraft.cmi.datagen.language.type;

import dev.celestiacraft.cmi.datagen.language.LanguageGenerate;

public class GuiLanguage extends LanguageGenerate {
	public static void addLang() {
		addCustomLang(
				"gui.cmi.space_elevator_base.title",
				"Build Base",
				"建立地基"
		);
		addCustomLang(
				"gui.cmi.space_elevator_base.cost",
				"Hover Build to preview the required materials",
				"悬停在建造按钮上查看所需材料"
		);
		addCustomLang(
				"gui.cmi.space_elevator_base.confirm",
				"Build the ground base on this planet?",
				"是否在该行星建立基站?"
		);
		addCustomLang(
				"gui.cmi.space_elevator_base.build",
				"Build",
				"建造"
		);
		addCustomLang(
				"gui.cmi.space_elevator_base.cancel",
				"Cancel",
				"取消"
		);

		addCustomLang(
				"text.cmi.space_elevator_base.already_built",
				"This space station already has a ground base and docking station.",
				"这个空间站已经建立过地面基站和对接站了"
		);
		addCustomLang(
				"text.cmi.space_elevator_base.need_earth_launch",
				"Launch from this planet again before building the ground base.",
				"需要先从该行星表面发射, 才能建立地面基站"
		);
		addCustomLang(
				"text.cmi.space_elevator_base.not_enough_materials",
				"Not enough materials to build the ground base.",
				"材料不足, 无法建立地面基站"
		);
		addCustomLang(
				"text.cmi.space_elevator_base.invalid_launch_position",
				"The current launch position cannot build a ground base.",
				"当前起飞位置无法建立地面基站"
		);
		addCustomLang(
				"text.cmi.space_elevator_base.success",
				"Ground base and docking station built successfully.",
				"地面基站和对接站已建立成功"
		);

		addCustomLang(
				"gui.cmi.space_elevator.title",
				"Space Elevator",
				"太空电梯"
		);
		addCustomLang(
				"gui.cmi.space_elevator.header.materials",
				"Required Materials",
				"建造所需材料"
		);
		addCustomLang(
				"gui.cmi.space_elevator.progress",
				"Construction Readiness",
				"建造就绪度"
		);
		addCustomLang(
				"gui.cmi.space_elevator.status.deployed",
				"DEPLOYED",
				"已部署"
		);
		addCustomLang(
				"gui.cmi.space_elevator.status.ready",
				"READY",
				"可建造"
		);
		addCustomLang(
				"gui.cmi.space_elevator.status.missing",
				"MISSING",
				"缺少材料"
		);
		addCustomLang(
				"gui.cmi.space_elevator.status.no_recipe",
				"NO RECIPE",
				"无配方"
		);
		addCustomLang(
				"gui.cmi.space_elevator.footer.deployed",
				"Anchor link online. Elevator entity is already deployed.",
				"锚点链路在线, 太空电梯实体已经部署完成. "
		);
		addCustomLang(
				"gui.cmi.space_elevator.footer.ready",
				"Materials stored. Hold right click to build.",
				"材料已存入, 长按右键即可建造. "
		);
		addCustomLang(
				"gui.cmi.space_elevator.footer.holding",
				"Material reassembly in progress. Keep holding right click until the build finishes.",
				"材料重组中, 保持按住右键直到加载完成. "
		);
		addCustomLang(
				"gui.cmi.space_elevator.footer.missing",
				"Right click to store materials. Fill the list, then hold right click to build.",
				"右键存材料, 补齐后长按右键建造. "
		);
		addCustomLang(
				"gui.cmi.space_elevator.footer.no_recipe",
				"No space elevator construction recipe is loaded for this dimension.",
				"当前维度没有加载太空电梯建造配方. "
		);
		addCustomLang(
				"gui.cmi.space_elevator.material.unknown",
				"Unknown Material",
				"未知材料"
		);

		addCustomLang(
				"text.cmi.space_elevator.success",
				"Space elevator deployed successfully.",
				"太空电梯部署成功. "
		);
		addCustomLang(
				"text.cmi.space_elevator.already_present",
				"This ground anchor already has a space elevator entity.",
				"这个地面锚点已经存在太空电梯实体. "
		);
		addCustomLang(
				"text.cmi.space_elevator.already_in_orbit",
				"The linked space elevator is still docked at the orbital station.",
				"关联的太空电梯还停在轨道空间站. "
		);
		addCustomLang(
				"text.cmi.space_elevator.not_enough_materials",
				"Not enough stored materials to deploy the space elevator.",
				"已存入材料不足, 无法部署太空电梯. "
		);
		addCustomLang(
				"text.cmi.space_elevator.invalid_anchor",
				"This glowing iron pillar is not a valid space elevator anchor.",
				"这个发光铁柱不是有效的太空电梯锚点. "
		);
		addCustomLang(
				"text.cmi.space_elevator.no_link",
				"This elevator is not linked to a space station terminal yet.",
				"这个太空电梯尚未连接到空间站终端. "
		);
		addCustomLang(
				"text.cmi.space_elevator.no_recipe",
				"No space elevator construction recipe is loaded for this dimension.",
				"当前维度没有加载太空电梯建造配方. "
		);
		addCustomLang(
				"text.cmi.space_elevator.spawn_failed",
				"The space elevator entity could not be created on the server.",
				"服务器未能成功创建太空电梯实体. "
		);
		addCustomLang(
				"text.cmi.space_elevator.summon_failed",
				"The elevator at the other end cannot be summoned here.",
				"对端电梯当前无法被召唤到这里. "
		);
		addCustomLang(
				"text.cmi.space_elevator.summon_busy",
				"The elevator at the other end is busy right now.",
				"对端电梯正在运行中, 请稍后再试. "
		);
		addCustomLang(
				"text.cmi.space_elevator.too_far",
				"You are too far away from the anchor to deploy the space elevator.",
				"你距离锚点太远, 无法部署太空电梯. "
		);
		addCustomLang(
				"text.cmi.space_elevator.store_success",
				"Stored available construction materials in the anchor.",
				"已将可用建造材料存入锚点. "
		);
		addCustomLang(
				"text.cmi.space_elevator.store_complete",
				"Materials stored. Hold right click to build.",
				"材料已存入, 长按右键即可建造. "
		);
		addCustomLang(
				"text.cmi.space_elevator.store_nothing",
				"No matching construction materials were found in your inventory.",
				"背包中没有可存入的匹配建造材料. "
		);
		addCustomLang(
				"gui.cmi.space_elevator.progress.holding",
				"Building...",
				"正在建造..."
		);
		addCustomLang(
				"text.cmi.space_elevator.no_console",
				"No space elevator base console was found near the anchor.",
				"附近未找到太空电梯基座控制台. "
		);
		addCustomLang(
				"text.cmi.space_elevator.not_enough_energy",
				"The base console does not have enough energy to launch.",
				"基座控制台能量不足, 无法发射. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.not_launch_pad",
				"The rocket can only be placed on a general astronautic platform.",
				"火箭只能放置在通用航天平台上. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.base_has_elevator",
				"A space elevator is occupying this platform.",
				"该平台已被太空电梯占用. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.base_has_rocket",
				"This platform already has a rocket on it.",
				"该平台上已经停放了一枚火箭. "
		);
		addCustomLang(
				"text.cmi.general_astronautic_platform.rocket_exists",
				"This platform already has a rocket on it.",
				"该平台上已经停放了一枚火箭. "
		);
		addCustomLang(
				"text.cmi.digital_locator.recorded",
				"Platform recorded.",
				"已录入航天平台坐标. "
		);
		addCustomLang(
				"text.cmi.digital_locator.same_platform",
				"This platform is already recorded.",
				"该平台已经录入过了. "
		);
		addCustomLang(
				"text.cmi.digital_locator.bound",
				"Platforms bound.",
				"已绑定航天平台. "
		);
		addCustomLang(
				"text.cmi.digital_locator.source_missing",
				"The recorded platform no longer exists.",
				"录入的航天平台已不存在. "
		);
		addCustomLang(
				"text.cmi.digital_locator.no_rocket",
				"There is no rocket on this platform, the route was not written.",
				"该平台上没有火箭, 未写入航线. "
		);
		addCustomLang(
				"text.cmi.digital_locator.cleared",
				"Recorded platform cleared.",
				"已清除录入的航天平台坐标. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.no_binding",
				"This platform is not bound to another platform.",
				"该航天平台尚未绑定其他航天平台. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.no_route",
				"This rocket has no route target.",
				"该火箭尚未登记航线目标. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.no_dimension",
				"The bound dimension is no longer available.",
				"绑定的目标维度已不存在. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.no_platform",
				"The bound platform no longer exists.",
				"绑定的航天平台已不存在. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.occupied",
				"The bound platform already has a rocket on it.",
				"绑定的航天平台上已停有火箭. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.no_fuel",
				"Not enough fuel to launch.",
				"燃料不足, 无法发射. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.too_low_tier",
				"This rocket tier cannot reach the bound platform.",
				"该火箭等级无法到达绑定的航天平台. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.wrong_fuel",
				"The fuel in the tank does not match this rocket tier.",
				"燃料罐中的燃料与本火箭等级不匹配. "
		);
		addCustomLang(
				"text.cmi.cargo_rocket.spawn_failed",
				"Failed to deliver the rocket to the bound platform.",
				"无法将火箭投送至绑定的航天平台. "
		);
		addCustomLang(
				"entity.cmi.space_elevator.cargo",
				"Space Elevator Cargo",
				"太空电梯货舱"
		);
		addCustomLang(
				"gui.cmi.space_elevator.unload",
				"Unload",
				"卸货"
		);
		addCustomLang(
				"gui.cmi.space_elevator.unload.tooltip",
				"Unload cargo items and fluids into the base console's output ports (only while docked on the ground)",
				"将货舱中的物品和流体卸到地基终端的输出接口（仅在地面停靠时可用）"
		);
		addCustomLang(
				"gui.cmi.space_elevator.auto_unload",
				"Auto Unload",
				"自动卸货"
		);
		addCustomLang(
				"gui.cmi.space_elevator.auto_unload.tooltip",
				"Automatically unload cargo whenever the elevator returns from orbit and docks on the ground",
				"开启后, 电梯每次从太空返回并在地面停稳时自动卸货"
		);
		addCustomLang(
				"gui.cmi.cargo_rocket.cargo",
				"Cargo",
				"货舱"
		);
		addCustomLang(
				"gui.cmi.cargo_rocket.fuel",
				"Fuel",
				"燃料"
		);
		addCustomLang(
				"gui.cmi.mystic_pomelo.missing_file",
				"Missing nebula/cmi/value.txt",
				"未找到 nebula/cmi/value.txt"
		);
		addCustomLang(
				"jade.tip.cmi.coke_oven.heat",
				"Heat: %1$s / %2$s",
				"炉温: %1$s / %2$s 度"
		);
		addCustomLang(
				"jade.tip.cmi.coke_oven.parallel",
				"Parallel: %1$s / %2$s",
				"并行: %1$s / %2$s"
		);
		addCustomLang(
				"jade.tip.cmi.coke_oven.runs",
				"Completed: %1$s",
				"已完成: %1$s 次"
		);
		addCustomLang(
				"jade.tip.cmi.coke_oven.time",
				"Remaining: %1$s s",
				"剩余时间: %1$s 秒"
		);
		addCustomLang(
				"jade.tip.cmi.space_elevator.cargo_fluid",
				"Cargo Fluid: %1$s %2$s / %3$s mB",
				"货舱流体: %1$s %2$s / %3$s mB"
		);
		addCustomLang(
				"jade.tip.cmi.space_elevator.cargo_fluid.empty",
				"Cargo Fluid: empty (0 / %1$s mB)",
				"货舱流体: 空 (0 / %1$s mB)"
		);
	}
}
