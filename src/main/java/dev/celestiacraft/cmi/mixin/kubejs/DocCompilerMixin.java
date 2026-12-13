package dev.celestiacraft.cmi.mixin.kubejs;

import com.probejs.docs.DocCompiler;
import com.probejs.docs.formatter.ClassResolver;
import com.probejs.docs.formatter.NameResolver;
import com.probejs.features.plugin.DocGenerationEventJS;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.function.Consumer;

@Mixin(value = DocCompiler.class, remap = false)
public class DocCompilerMixin {
	@Unique
	private static final CharsetEncoder CMI$ENCODER = StandardCharsets.UTF_8.newEncoder()
			.onMalformedInput(CodingErrorAction.REPLACE)
			.onUnmappableCharacter(CodingErrorAction.REPLACE);

	@Inject(
			method = "compile(Ljava/util/function/Consumer;Lcom/probejs/features/plugin/DocGenerationEventJS;)V",
			at = @At("HEAD"),
			remap = false
	)
	private static void cmi$noFilter(Consumer<String> sendMessage, DocGenerationEventJS event, CallbackInfo info) {
		ClassResolver.skipped.clear();
		ClassResolver.skippedPrefixes.clear();
		NameResolver.resolvedNames.clear();
		NameResolver.resolvedPrimitives.clear();

		// TS 保留字，只能这两个
		ClassResolver.skipClass(Void.TYPE, Boolean.TYPE);
		NameResolver.putResolvedPrimitive(Void.TYPE, "void");
		NameResolver.putResolvedPrimitive(Boolean.TYPE, "boolean");
	}

	@Redirect(
			method = "compileInternal",
			remap = false,
			at = @At(
					value = "INVOKE",
					target = "Ljava/nio/file/Files;newBufferedWriter(Ljava/nio/file/Path;[Ljava/nio/file/OpenOption;)Ljava/io/BufferedWriter;"
			)
	)
	private static BufferedWriter cmi$writerInternal(Path path, OpenOption[] options) throws IOException {
		return cmi$wrap(path, options);
	}

	@Redirect(
			method = "compileGlobal",
			remap = false,
			at = @At(
					value = "INVOKE",
					target = "Ljava/nio/file/Files;newBufferedWriter(Ljava/nio/file/Path;[Ljava/nio/file/OpenOption;)Ljava/io/BufferedWriter;"
			)
	)
	private static BufferedWriter cmi$writerGlobal(Path path, OpenOption[] options) throws IOException {
		return cmi$wrap(path, options);
	}

	@Unique
	private static BufferedWriter cmi$wrap(Path path, OpenOption[] options) throws IOException {
		CharsetEncoder encoder = StandardCharsets.UTF_8.newEncoder()
				.onMalformedInput(CodingErrorAction.REPLACE)
				.onUnmappableCharacter(CodingErrorAction.REPLACE);
		return new BufferedWriter(new OutputStreamWriter(Files.newOutputStream(path, options), encoder));
	}
}