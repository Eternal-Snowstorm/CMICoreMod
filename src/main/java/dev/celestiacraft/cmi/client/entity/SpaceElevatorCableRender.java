package dev.celestiacraft.cmi.client.entity;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorCableGeometry;
import earth.terrarium.adastra.common.config.AdAstraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

public final class SpaceElevatorCableRender {
	private static final int CABLE_STEPS = 80;
	private static final float CABLE_HALF_WIDTH = 0.045F;
	private static final double MIN_CABLE_RENDER_EXTENT = 2048.0D;
	private static final double CABLE_RENDER_DISTANCE_SCALE = 256.0D;

	private SpaceElevatorCableRender() {
	}

	// 绘制锚定在站点上的四角缆绳
	public static void renderCables(Level level, BlockPos anchorPos, boolean orbitSide, PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos) {
		Minecraft minecraft = Minecraft.getInstance();
		int blockLight = level.getBrightness(LightLayer.BLOCK, anchorPos);
		int skyLight = level.getBrightness(LightLayer.SKY, anchorPos);
		double renderExtent = Math.max(MIN_CABLE_RENDER_EXTENT, minecraft.options.getEffectiveRenderDistance() * CABLE_RENDER_DISTANCE_SCALE);
		for (int cableIndex = 0; cableIndex < SpaceElevatorCableGeometry.cableCount(); cableIndex++) {
			renderCable(anchorPos, orbitSide, cableIndex, poseStack, buffer, cameraPos, renderExtent, blockLight, skyLight);
		}
	}

	// 按水平距离判断站点缆绳是否进入渲染范围
	public static boolean isWithinHorizontalRenderDistance(BlockPos anchorPos, Vec3 cameraPos) {
		double dx = anchorPos.getX() + 0.5D - cameraPos.x;
		double dz = anchorPos.getZ() + 0.5D - cameraPos.z;
		double maxDistance = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0D;
		return dx * dx + dz * dz <= maxDistance * maxDistance;
	}

	// 地面缆绳自泊位向上延伸, 轨道缆绳自底部向下延伸
	private static void renderCable(BlockPos anchorPos, boolean orbitSide, int cableIndex, PoseStack poseStack,
	                                MultiBufferSource buffer, Vec3 cameraPos, double renderExtent, int blockLight, int skyLight) {
		Vec3 offset = SpaceElevatorCableGeometry.cableOffset(cableIndex);
		double dockX = anchorPos.getX() + 0.5D;
		double dockZ = anchorPos.getZ() + 0.5D;
		double dockY = anchorPos.getY() + (orbitSide ? SpaceElevatorCableGeometry.ORBIT_DOCK_Y_OFFSET : SpaceElevatorCableGeometry.GROUND_DOCK_Y_OFFSET);
		Vec3 start;
		Vec3 end;
		if (orbitSide) {
			double nearY = dockY + offset.y;
			start = new Vec3(dockX + offset.x, Math.min(Math.min(SpaceElevatorCableGeometry.CABLE_BOTTOM_Y, nearY), cameraPos.y) - renderExtent, dockZ + offset.z);
			end = new Vec3(dockX + offset.x, nearY, dockZ + offset.z);
		} else {
			double nearY = dockY + offset.y;
			double farY = Math.max(Math.max(nearY, Math.max(dockY, AdAstraConfig.atmosphereLeave)), cameraPos.y) + renderExtent;
			start = new Vec3(dockX + offset.x, nearY, dockZ + offset.z);
			end = new Vec3(dockX + offset.x, farY, dockZ + offset.z);
		}
		Vec3 cable = end.subtract(start);
		if (cable.lengthSqr() <= 1.0E-6D) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(start.x - cameraPos.x, start.y - cameraPos.y, start.z - cameraPos.z);
		VertexConsumer consumer = buffer.getBuffer(RenderType.leash());
		Matrix4f matrix = poseStack.last().pose();
		Vec3 midpoint = start.add(end).scale(0.5D);
		Vec3 direction = cable.normalize();
		Vec3 widthAxis = direction.cross(cameraPos.subtract(midpoint));
		if (widthAxis.lengthSqr() <= 1.0E-6D) {
			widthAxis = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
		}
		if (widthAxis.lengthSqr() <= 1.0E-6D) {
			widthAxis = direction.cross(new Vec3(1.0D, 0.0D, 0.0D));
		}
		widthAxis = widthAxis.normalize().scale(CABLE_HALF_WIDTH);
		renderCablePlane(consumer, matrix, cable, blockLight, skyLight, widthAxis);
		poseStack.popPose();
	}

	// 绘制缆绳两面的四边形带
	private static void renderCablePlane(VertexConsumer consumer, Matrix4f matrix, Vec3 cable,
	                                     int blockLight, int skyLight, Vec3 widthAxis) {
		for (int i = 0; i <= CABLE_STEPS; i++) {
			addCableVertexPair(consumer, matrix, cable, blockLight, skyLight, widthAxis, CABLE_HALF_WIDTH, CABLE_HALF_WIDTH, i, false);
		}
		for (int i = CABLE_STEPS; i >= 0; i--) {
			addCableVertexPair(consumer, matrix, cable, blockLight, skyLight, widthAxis, CABLE_HALF_WIDTH, 0.0F, i, true);
		}
	}

	// 写入一对缆绳顶点并沿高度插值光照
	private static void addCableVertexPair(VertexConsumer consumer, Matrix4f matrix, Vec3 cable,
	                                       int startBlockLight, int startSkyLight, Vec3 widthAxis,
	                                       float widthA, float widthB, int index, boolean alternate) {
		float progress = index / (float) CABLE_STEPS;
		int blockLight = (int) Mth.lerp(progress, startBlockLight, 15);
		int skyLight = (int) Mth.lerp(progress, startSkyLight, 15);
		int packedLight = LightTexture.pack(blockLight, skyLight);
		float shade = index % 2 == (alternate ? 1 : 0) ? 0.7F : 1.0F;
		float x = (float) (cable.x * progress);
		float y = (float) (cable.y * progress);
		float z = (float) (cable.z * progress);
		float wx = (float) widthAxis.x;
		float wy = (float) widthAxis.y;
		float wz = (float) widthAxis.z;
		consumer.vertex(matrix, x - wx, y - wy + widthB, z - wz)
				.color(0.42F * shade, 0.44F * shade, 0.48F * shade, 1.0F)
				.uv2(packedLight)
				.endVertex();
		consumer.vertex(matrix, x + wx, y + wy + widthA - widthB, z + wz)
				.color(0.42F * shade, 0.44F * shade, 0.48F * shade, 1.0F)
				.uv2(packedLight)
				.endVertex();
	}
}
