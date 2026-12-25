package dev.celestiacraft.cmi.common.item;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.ResourceBorderTexture;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import dev.celestiacraft.libs.api.register.item.BasicItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class MysticPomeloItem extends BasicItem implements IUIHolder.ItemUI {
	private static final String VALUE_FILE = "nebula/cmi/value.txt";
	private static final int WARNING_COLOR = 0xFF_FF5555;

	public MysticPomeloItem(Properties properties) {
		super(properties.stacksTo(1)
				.fireResistant());
	}

	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			HeldItemUIFactory.INSTANCE.openUI(serverPlayer, hand);
		}

		return InteractionResultHolder.success(player.getItemInHand(hand));
	}

	private String readValueFile() {
		Path path = FMLPaths.CONFIGDIR.get().resolve(VALUE_FILE);

		try {
			if (Files.exists(path)) {
				return Files.readString(path);
			}
		} catch (IOException exception) {
			exception.printStackTrace();
		}

		return "";
	}

	private String getWarningText() {
		if (readValueFile().isEmpty()) {
			return Component.translatable("gui.cmi.mystic_pomelo.missing_file")
					.withStyle(ChatFormatting.RED)
					.getString();
		}

		return "";
	}

	private WidgetGroup createUI() {
		WidgetGroup group = new WidgetGroup();
		group.setSize(180, 180);
		group.setBackground(ResourceBorderTexture.BORDERED_BACKGROUND);

		LabelWidget content = new LabelWidget(10, 10, this::readValueFile);
		content.setClientSideWidget();
		group.addWidget(content);

		LabelWidget warning = new LabelWidget(10, 10, this::getWarningText);
		warning.setColor(WARNING_COLOR);
		warning.setClientSideWidget();
		group.addWidget(warning);

		return group;
	}

	@Override
	public ModularUI createUI(Player player, HeldItemUIFactory.HeldItemHolder holder) {
		return new ModularUI(createUI(), holder, player);
	}
}