package dev.celestiacraft.cmi.api.client;

import com.simibubi.create.foundation.utility.CreateLang;
import dev.celestiacraft.cmi.Cmi;
import net.createmod.catnip.lang.Lang;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * CMI 模组的语言工具类, 基于 Create 的 {@link Lang} 和 {@link LangBuilder} . 
 * <p>
 * 提供便捷的方法来创建本地化文本组件, 自动添加 {@code cmi.} 命名空间前缀. 
 * 支持动态参数替换({@code %s}、{@code %d} 等格式化占位符). 
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 基础用法 - 创建一个 LangBuilder
 * CmiLang.builder()
 *     .translate("tooltip.example")
 *     .style(ChatFormatting.GRAY)
 *     .addTo(tooltip);
 *
 * // 带参数的翻译
 * CmiLang.translate("tooltip.steam_cost", steamAmount)
 *     .style(ChatFormatting.GOLD)
 *     .addTo(tooltip);
 *
 * // 直接获取 Component(不使用 builder 链式调用)
 * MutableComponent text = CmiLang.translateDirect("message.hello", playerName);
 * }</pre>
 *
 * <h2>语言文件格式</h2>
 * 语言文件中的键需要以 {@code cmi.} 为前缀：
 * <pre>{@code
 * {
 *     "cmi.tooltip.example": "This is an example",
 *     "cmi.tooltip.steam_cost": "Requires %s mB of steam"
 * }
 * }</pre>
 *
 * @see Lang Create 的语言工具类
 * @see LangBuilder 链式文本构建器
 */
public class CmiLang {
	public static LangBuilder builder() {
		return new LangBuilder(Cmi.MODID);
	}

	/**
	 * 翻译指定的语言键并返回 {@link LangBuilder}, 支持动态参数. 
	 * <p>
	 * 自动添加 {@code cmi.} 前缀到语言键. 例如, 传入 {@code "tooltip.example"}
	 * 会查找 {@code "cmi.tooltip.example"} 键. 
	 *
	 * @param langKey 语言键(不含 {@code cmi.} 前缀)
	 * @param args    格式化参数, 用于替换翻译文本中的占位符(如 {@code %s})
	 * @return 包含翻译结果的 LangBuilder, 可继续链式调用
	 * @see #translateDirect(String, Object...) 直接获取 Component 而非 Builder
	 */
	public static LangBuilder translate(String langKey, Object... args) {
		return builder().add(Component.translatable(
				String.format("%s.%s", Cmi.MODID, langKey),
				LangBuilder.resolveBuilders(args)
		));
	}

	public static MutableComponent translateDirect(String langKey, Object... args) {
		return Component.translatable(
				String.format("%s.%s", Cmi.MODID, langKey),
				LangBuilder.resolveBuilders(args)
		);
	}

	public static LangBuilder raw(String fullKey, Object... args) {
		return builder().add(Component.translatable(fullKey, LangBuilder.resolveBuilders(args)));
	}

	public static MutableComponent rawDirect(String fullKey, Object... args) {
		return Component.translatable(fullKey, LangBuilder.resolveBuilders(args));
	}

	public static LangBuilder gui(String key, Object... args) {
		return raw(String.format("gui.%s.%s", Cmi.MODID, key), args);
	}

	public static MutableComponent guiDirect(String key, Object... args) {
		return rawDirect(String.format("gui.%s.%s", Cmi.MODID, key), args);
	}

	public static LangBuilder text(String key, Object... args) {
		return raw(String.format("text.%s.%s", Cmi.MODID, key), args);
	}

	public static MutableComponent textDirect(String key, Object... args) {
		return rawDirect(String.format("text.%s.%s", Cmi.MODID, key), args);
	}

	public static void isShiftDown(@NotNull List<Component> tooltip) {
		MutableComponent shift = Component.literal("Shift")
				.withStyle(Screen.hasShiftDown() ? ChatFormatting.WHITE : ChatFormatting.GRAY);

		CreateLang.translate("tooltip.holdForDescription", shift)
				.style(ChatFormatting.DARK_GRAY)
				.addTo(tooltip);
	}

	public static void isCtrlDown(@NotNull List<Component> tooltip) {
		MutableComponent ctrl = Component.literal("Ctrl")
				.withStyle(Screen.hasControlDown() ? ChatFormatting.WHITE : ChatFormatting.GRAY);

		CmiLang.translate("tooltip.holdForDescriptionCtrl", ctrl)
				.style(ChatFormatting.DARK_GRAY)
				.addTo(tooltip);
	}

	public static class JeiLang {
		public static MutableComponent setTranCategoryTitle(String key) {
			return Component.translatable(String.format("jei.category.%s.%s", Cmi.MODID, key));
		}
	}
}