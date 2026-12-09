package dev.celestiacraft.cmi.common.feature.cargo;

import dev.celestiacraft.cmi.tags.CmiItemTags;
import net.minecraft.world.item.ItemStack;

public class CargoBlacklist {
	// 判定物品是否命中仓储黑名单标签
	public static boolean isBlacklisted(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		return stack.is(CmiItemTags.CARGO_BLACKLIST);
	}
}