package dev.celestiacraft.cmi.common.entity.space_elevator;

import org.jetbrains.annotations.NotNull;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.celestiacraft.cmi.Cmi;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SpaceElevatorRenderer extends GeoEntityRenderer<SpaceElevatorEntity> {
	private static final RenderType UNLOAD_HINT_RENDER_TYPE = RenderType.entityCutoutNoCull(Cmi.loadResource("textures/icons/exclamation.png"));
	private static final float UNLOAD_HINT_SIZE = 1.0F;
	private static final float UNLOAD_HINT_HEIGHT_ABOVE_TOP = 1.0F;
	private static final float UNLOAD_HINT_BOB_SPEED = 0.15F;
	private static final float UNLOAD_HINT_BOB_AMPLITUDE = 0.12F;

	public SpaceElevatorRenderer(EntityRendererProvider.Context context) {
		super(context, new SpaceElevatiorModel());
	}

	@Override
	public void render(@NotNull SpaceElevatorEntity entity, float entityYaw, float partialTick, @NotNull PoseStack poseStack,
	                   @NotNull MultiBufferSource buffer, int packedLight) {
		super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
		if (entity.shouldRenderUnloadHint()) {
			renderUnloadHint(entity, partialTick, poseStack, buffer);
		}
	}

	@Override
	protected void applyRotations(SpaceElevatorEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
		float yRot = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
		super.applyRotations(animatable, poseStack, ageInTicks, yRot, partialTick);
	}

	private void renderUnloadHint(SpaceElevatorEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
		float bob = Mth.sin((entity.tickCount + partialTick) * UNLOAD_HINT_BOB_SPEED) * UNLOAD_HINT_BOB_AMPLITUDE;
		poseStack.pushPose();
		poseStack.translate(0.0F, entity.getBbHeight() + UNLOAD_HINT_HEIGHT_ABOVE_TOP + bob, 0.0F);
		poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
		poseStack.scale(UNLOAD_HINT_SIZE, UNLOAD_HINT_SIZE, UNLOAD_HINT_SIZE);
		PoseStack.Pose pose = poseStack.last();
		VertexConsumer consumer = buffer.getBuffer(UNLOAD_HINT_RENDER_TYPE);
		addUnloadHintVertex(consumer, pose, -0.5F, -0.5F, 0.0F, 1.0F);
		addUnloadHintVertex(consumer, pose, 0.5F, -0.5F, 1.0F, 1.0F);
		addUnloadHintVertex(consumer, pose, 0.5F, 0.5F, 1.0F, 0.0F);
		addUnloadHintVertex(consumer, pose, -0.5F, 0.5F, 0.0F, 0.0F);
		poseStack.popPose();
	}

	private static void addUnloadHintVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) {
		consumer.vertex(pose.pose(), x, y, 0.0F)
				.color(255, 255, 255, 255)
				.uv(u, v)
				.overlayCoords(OverlayTexture.NO_OVERLAY)
				.uv2(LightTexture.FULL_BRIGHT)
				.normal(pose.normal(), 0.0F, 1.0F, 0.0F)
				.endVertex();
	}

	@Override
	public @NotNull ResourceLocation getTextureLocation(@NotNull SpaceElevatorEntity entity) {
		return Cmi.loadResource("textures/entity/space_elevator.png");
	}

}
