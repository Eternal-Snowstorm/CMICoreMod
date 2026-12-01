package dev.celestiacraft.cmi.common.item;

import com.simibubi.create.foundation.item.TooltipHelper;
import dev.celestiacraft.cmi.utils.ModResources;
import dev.celestiacraft.cmi.utils.ResourcesEntry;
import dev.celestiacraft.libs.api.client.context.TooltipContext;
import dev.celestiacraft.libs.api.register.item.BasicItem;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class InitialItemKitItem extends BasicItem {
	public InitialItemKitItem(Properties properties) {
		super(properties);
	}

	private static final List<String> ITEM_LIST = List.of(
			"create:wrench",
			"create:goggles",
			"create:super_glue",
			"create:stressometer",
			"create:item_hatch",
			"63x create:item_vault",
			"tiab:time_in_a_bottle"
	);

	private static final List<Parsed> PARSED_LIST = ITEM_LIST
			.stream()
			.map(InitialItemKitItem::parseStatic)
			.toList();

	// 蹲下右键拆封套件并发放全部物品
	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResultHolder.pass(stack);
		}
		if (!player.isCrouching()) {
			return InteractionResultHolder.pass(stack);
		}
		if (level.isClientSide()) {
			return InteractionResultHolder.success(stack);
		}

		PARSED_LIST.forEach((parsed) -> {
			ResourcesEntry entry = ModResources.loadResource(ResourceLocation.parse(parsed.id));

			if (!entry.hasItem()) {
				return;
			}

			player.addItem(new ItemStack(entry.getItem(), parsed.count));
			player.playNotifySound(
					SoundEvents.ITEM_PICKUP,
					SoundSource.PLAYERS,
					1,
					1
			);
		});
		stack.shrink(1);

		return InteractionResultHolder.success(stack);
	}

	@Override
	public void addTooltips(TooltipContext context) {
		List<Component> tooltip = context.getTooltip();

		if (context.isShiftDown()) {
			// 使用方法
			tooltip.addAll(TooltipHelper.cutStringTextComponent(
					Component.translatable("cmi.tooltip.initial_item_kit.usage").getString(),
					FontHelper.Palette.STANDARD_CREATE
			));
			// 需要的格子数
			tooltip.addAll(TooltipHelper.cutStringTextComponent(
					Component.translatable(
							"cmi.tooltip.initial_item_kit",
							ITEM_LIST.size()
					).withStyle(ChatFormatting.AQUA).getString(),
					FontHelper.Palette.STANDARD_CREATE
			));

			// 标题
			tooltip.addAll(TooltipHelper.cutStringTextComponent(
					Component.translatable(
							"cmi.tooltip.initial_item_kit.list"
					).withStyle(ChatFormatting.GRAY).getString(),
					FontHelper.Palette.STANDARD_CREATE
			));

			// 列表
			PARSED_LIST.forEach((parsed) -> {
				ResourceLocation location = ResourceLocation.parse(parsed.id);
				Item item = ModResources.loadResource(location).getItem();

				if (item != null) {
					MutableComponent line = Component.translatable(
							"cmi.tooltip.initial_item_kit.entry",
							parsed.id,
							0.5,
							item.getDescription()
					);

					if (parsed.count > 1) {
						line.append(Component.literal(" x" + parsed.count));
					}

					tooltip.add(line.withStyle(ChatFormatting.AQUA));
				}
			});
		} else {
			tooltip.addAll(TooltipHelper.cutStringTextComponent(
					Component.translatable(
							"cmi.tooltip.initial_item_kit.hold_shift"
					).withStyle(ChatFormatting.DARK_GRAY).getString(),
					FontHelper.Palette.STANDARD_CREATE
			));
		}
	}

	/**
	 * 解析字符串
	 *
	 * @param entry
	 * @return
	 */
	private static Parsed parseStatic(String entry) {
		entry = entry.trim();

		if (entry.contains("x ")) {
			String[] split = entry.split("x ", 2);
			try {
				int count = Integer.parseInt(split[0]);
				return new Parsed(split[1], count);
			} catch (NumberFormatException ignored) {
			}
		}

		return new Parsed(entry, 1);
	}

	@Override
	public boolean isFoil(@NotNull ItemStack stack) {
		return true;
	}

	private static class Parsed {
		String id;
		int count;

		Parsed(String id, int count) {
			this.id = id;
			this.count = count;
		}
	}
}
