package dev.celestiacraft.cmi.mixin.immersiveengineering;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ImmersiveEngineering.ThreadContributorSpecialsDownloader.class, remap = false)
public class ContributorSpecialsMixin {
	@Inject(method = "run", at = @At("HEAD"), cancellable = true)
	private void cmi$skipContributorSpecials(CallbackInfo info) {
		info.cancel();
	}
}