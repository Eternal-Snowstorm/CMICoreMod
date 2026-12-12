package dev.celestiacraft.cmi.mixin.adastra;

import dev.celestiacraft.cmi.tags.CmiItemTags;
import earth.terrarium.adastra.common.items.WrenchItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(WrenchItem.class)
public class WrenchItemMixin {
	@Inject(
			method = "useOn",
			at = @At("HEAD"),
			cancellable = true
	)
	private void cmi$useOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> returnable) {
		Player player = context.getPlayer();
		if (player == null) {
			return;
		}

		ItemStack stack = player.getMainHandItem();

		if (!stack.is(CmiItemTags.WRENCH)) {
			returnable.setReturnValue(InteractionResult.PASS);
		}
	}
}
