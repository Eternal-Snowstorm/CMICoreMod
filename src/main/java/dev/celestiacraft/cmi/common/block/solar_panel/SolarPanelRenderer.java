package dev.celestiacraft.cmi.common.block.solar_panel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.celestiacraft.cmi.Cmi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

public class SolarPanelRenderer implements BlockEntityRenderer<SolarPanelBlockEntity> {
	public static final ResourceLocation PORT_LOCATION = ResourceLocation.fromNamespaceAndPath("cmi", "block/solar_panel/port");
	public static final ModelResourceLocation PORT_MODEL = new ModelResourceLocation(PORT_LOCATION, "");
	private static boolean diagnosed = false;

	@Override
	public void render(SolarPanelBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		BlockState state = blockEntity.getBlockState();
		BakedModel model = Minecraft.getInstance().getModelManager().getModel(PORT_MODEL);
		if (model == Minecraft.getInstance().getModelManager().getMissingModel()) {
			model = Minecraft.getInstance().getModelManager().getModel(
					ResourceLocation.fromNamespaceAndPath(PORT_MODEL.getNamespace(), PORT_MODEL.getPath()));
		}
		boolean missing = model == Minecraft.getInstance().getModelManager().getMissingModel();
		if (!diagnosed) {
			diagnosed = true;
			Cmi.LOGGER.info("[SolarPanel] render called, sides={}, missing={}", blockEntity.getOutputSides(), missing);
		}
		if (missing) {
			return;
		}
		ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
		VertexConsumer consumer = bufferSource.getBuffer(RenderType.cutout());
		for (Direction direction : blockEntity.getOutputSides()) {
			poseStack.pushPose();
			poseStack.translate(0.5D, 0.0D, 0.5D);
			poseStack.mulPose(Axis.YP.rotationDegrees(rotation(direction)));
			poseStack.translate(-0.5D, 0.0D, -0.5D - 0.002D);
			renderer.renderModel(poseStack.last(), consumer, state, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay, ModelData.EMPTY, RenderType.cutout());
			poseStack.popPose();
		}
	}

	// 模型默认朝北, 按输出面绕 Y 轴旋转
	private static float rotation(Direction direction) {
		switch (direction) {
			case EAST:
				return -90.0F;
			case SOUTH:
				return -180.0F;
			case WEST:
				return -270.0F;
			default:
				return 0.0F;
		}
	}
}
