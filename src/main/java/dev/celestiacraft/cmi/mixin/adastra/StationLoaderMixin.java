package dev.celestiacraft.cmi.mixin.adastra;

import earth.terrarium.adastra.common.utils.radio.StationLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StationLoader.class)
public class StationLoaderMixin {
	@Inject(method = "init", at = @At("HEAD"), cancellable = true, remap = false)
	private static void cmi$skipRemoteStations(CallbackInfo info) {
		info.cancel();
	}
}