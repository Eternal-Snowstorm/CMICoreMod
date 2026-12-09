package dev.celestiacraft.cmi.common.feature.cargo;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;

public class CargoItemContainer extends SimpleContainer {
	public CargoItemContainer(int size) {
		super(size);
	}

	// 外部注入前判定, 黑名单物品不占槽位
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return !CargoBlacklist.isBlacklisted(stack);
	}
}