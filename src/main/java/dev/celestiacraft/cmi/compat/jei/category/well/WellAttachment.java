package dev.celestiacraft.cmi.compat.jei.category.well;

import dev.celestiacraft.cmi.api.client.Guis;
import dev.celestiacraft.libs.client.ClientRenderUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.client.gui.GuiGraphics;

@Getter
@AllArgsConstructor
public class WellAttachment {
	private final Guis texture;
	private final int x;
	private final int y;
	private final String tooltipKey;

	// 在记录的坐标绘制图标
	public void render(GuiGraphics graphics) {
		texture.render(graphics, x, y);
	}

	// 判定光标是否落在图标向内缩一像素的区域内
	public boolean isHovered(double mouseX, double mouseY) {
		return ClientRenderUtils.isCursorInsideBounds(x + 1, y + 1, texture.width - 2, texture.height - 2, mouseX, mouseY);
	}
}