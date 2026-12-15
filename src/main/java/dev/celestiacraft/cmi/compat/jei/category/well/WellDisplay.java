package dev.celestiacraft.cmi.compat.jei.category.well;

import dev.celestiacraft.cmi.compat.jei.api.structure.WellStructure;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class WellDisplay {
	private final WellStructure structure;
	private final List<WellAttachment> attachments;

	// 返回光标命中的附件, 未命中返回 null
	public WellAttachment findHovered(double mouseX, double mouseY) {
		for (WellAttachment attachment : attachments) {
			if (attachment.isHovered(mouseX, mouseY)) {
				return attachment;
			}
		}
		return null;
	}
}