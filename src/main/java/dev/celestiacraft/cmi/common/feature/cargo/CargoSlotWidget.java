package dev.celestiacraft.cmi.common.feature.cargo;

import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public class CargoSlotWidget extends SlotWidget {
	public CargoSlotWidget(Container container, int slotIndex, int x, int y, boolean canTake, boolean canPut) {
		super(container, slotIndex, x, y, canTake, canPut);
	}

	// 手动拖入前追加黑名单判定
	@Override
	public boolean canPutStack(ItemStack stack) {
		if (!super.canPutStack(stack)) {
			return false;
		}
		return !CargoBlacklist.isBlacklisted(stack);
	}
}