package dev.celestiacraft.cmi.common.item;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CargoRocketItemModel extends GeoModel<CargoRocketItem> {
	@Override
	public RenderType getRenderType(CargoRocketItem item, ResourceLocation texture) {
		return RenderType.entityCutoutNoCullZOffset(texture);
	}

	@Override
	public ResourceLocation getModelResource(CargoRocketItem item) {
		return item.getTier().modelResource();
	}

	@Override
	public ResourceLocation getTextureResource(CargoRocketItem item) {
		return item.getTier().textureResource();
	}

	@Override
	public ResourceLocation getAnimationResource(CargoRocketItem item) {
		return item.getTier().animationResource();
	}
}