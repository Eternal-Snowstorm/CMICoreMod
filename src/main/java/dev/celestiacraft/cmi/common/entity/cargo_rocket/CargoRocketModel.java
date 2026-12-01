package dev.celestiacraft.cmi.common.entity.cargo_rocket;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CargoRocketModel extends GeoModel<CargoRocketEntity> {
	@Override
	public RenderType getRenderType(CargoRocketEntity animatable, ResourceLocation texture) {
		return RenderType.entityCutoutNoCullZOffset(texture);
	}

	@Override
	public ResourceLocation getModelResource(CargoRocketEntity animatable) {
		return animatable.getTier().modelResource();
	}

	@Override
	public ResourceLocation getTextureResource(CargoRocketEntity animatable) {
		return animatable.getTier().textureResource();
	}

	@Override
	public ResourceLocation getAnimationResource(CargoRocketEntity animatable) {
		return animatable.getTier().animationResource();
	}
}