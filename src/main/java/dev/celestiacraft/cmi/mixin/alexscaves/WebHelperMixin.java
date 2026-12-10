package dev.celestiacraft.cmi.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.misc.WebHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@Mixin(WebHelper.class)
public class WebHelperMixin {
	@Inject(method = "getURLContents", at = @At("HEAD"), cancellable = true, remap = false)
	private static void cmi$readLocal(String url, String fallback, CallbackInfoReturnable<BufferedReader> returnable) {
		InputStream stream = WebHelper.class.getClassLoader().getResourceAsStream(fallback);
		if (stream == null) {
			returnable.setReturnValue(null);
			return;
		}
		returnable.setReturnValue(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
	}
}