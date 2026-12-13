package dev.celestiacraft.cmi.client.block;

import dev.celestiacraft.cmi.Cmi;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SpriteShifter;

public class CmiSpriteShiftEntry {
	public static SpriteShiftEntry SAND_PAPER_BELT;
	public static SpriteShiftEntry RED_SAND_PAPER_BELT;
	public static SpriteShiftEntry DIAMOND_SAND_PAPER_BELT;

	// 客户端 setup 阶段登记纹理偏移, 避免构造期访问渲染单例
	public static void init() {
		if (SAND_PAPER_BELT != null) {
			return;
		}

		SAND_PAPER_BELT = addShift(
				"mechanical_belt_grinder/sand_paper",
				"mechanical_belt_grinder/sand_paper_scroll"
		);

		RED_SAND_PAPER_BELT = addShift(
				"mechanical_belt_grinder/red_sand_paper",
				"mechanical_belt_grinder/red_sand_paper_scroll"
		);

		DIAMOND_SAND_PAPER_BELT = addShift(
				"mechanical_belt_grinder/diamond_sand_paper",
				"mechanical_belt_grinder/diamond_sand_paper_scroll"
		);
	}

	// 按原图与卷动图登记一组纹理偏移
	private static SpriteShiftEntry addShift(String originalLocation, String targetLocation) {
		return SpriteShifter.get(
				Cmi.loadResource("block/" + originalLocation),
				Cmi.loadResource("block/" + targetLocation)
		);
	}
}