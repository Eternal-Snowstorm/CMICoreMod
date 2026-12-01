package dev.celestiacraft.cmi.common.entity.cargo_rocket;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CargoRocketRenderer extends GeoEntityRenderer<CargoRocketEntity> {
	public CargoRocketRenderer(EntityRendererProvider.Context context) {
		super(context, new CargoRocketModel());
		shadowRadius = 0.8F;
	}

	@Override
	public @NotNull ResourceLocation getTextureLocation(@NotNull CargoRocketEntity entity) {
		return entity.getTier().textureResource();
	}

	@Override
	protected void applyRotations(CargoRocketEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
		float yRot = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
		super.applyRotations(entity, poseStack, ageInTicks, yRot, partialTick);
	}
}