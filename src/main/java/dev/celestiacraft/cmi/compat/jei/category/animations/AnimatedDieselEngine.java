package dev.celestiacraft.cmi.compat.jei.category.animations;

import com.jesz.createdieselgenerators.CDGBlocks;
import com.jesz.createdieselgenerators.CDGPartialModels;
import com.jesz.createdieselgenerators.content.diesel_engine.EngineTypes;
import com.jesz.createdieselgenerators.content.diesel_engine.huge.HugeDieselEngineBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class AnimatedDieselEngine extends AnimatedKinetics {
	private final PartialModel[] normalPistons = {
			CDGPartialModels.ENGINE_PISTONS_0,
			CDGPartialModels.ENGINE_PISTONS_1,
			CDGPartialModels.ENGINE_PISTONS_2,
			CDGPartialModels.ENGINE_PISTONS_3,
			CDGPartialModels.ENGINE_PISTONS_4
	};
	private final PartialModel[] modularPistons = {
			CDGPartialModels.MODULAR_ENGINE_PISTONS_0,
			CDGPartialModels.MODULAR_ENGINE_PISTONS_1,
			CDGPartialModels.MODULAR_ENGINE_PISTONS_2,
			CDGPartialModels.MODULAR_ENGINE_PISTONS_3,
			CDGPartialModels.MODULAR_ENGINE_PISTONS_4
	};
	private final BlockState normalState = CDGBlocks.DIESEL_ENGINE.getDefaultState();
	private final BlockState modularState = CDGBlocks.MODULAR_DIESEL_ENGINE.getDefaultState();
	private final BlockState hugeState = CDGBlocks.HUGE_DIESEL_ENGINE.getDefaultState()
			.setValue(HugeDieselEngineBlock.FACING, Direction.UP);
	private EngineTypes engine = EngineTypes.NORMAL;

	public AnimatedDieselEngine withEngine(EngineTypes engine) {
		this.engine = engine;
		return this;
	}

	@Override
	public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
		boolean huge = engine == EngineTypes.HUGE;
		int scale = huge ? 17 : 25;
		float angle = getCurrentAngle();
		float shaftRotation = -angle * 6;
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(xOffset, yOffset, 1000);
		pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
		pose.mulPose(Axis.YP.rotationDegrees(112.5f));

		blockElement(shaft(Direction.Axis.X))
				.atLocal(0, huge ? -1.25 : 0, 0)
				.rotateBlock(shaftRotation, 0, 0)
				.scale(scale)
				.render(graphics);

		if (huge) {
			double pistonOffset = StrictMath.cos(angle / 30 * Math.PI) / 5;
			blockElement(CDGPartialModels.ENGINE_PISTON_CONNECTOR)
					.atLocal(0, -1.25, 0)
					.rotateBlock(shaftRotation, 0, 0)
					.scale(scale)
					.render(graphics);
			blockElement(CDGPartialModels.ENGINE_PISTON_LINKAGE)
					.atLocal(0, pistonOffset - 1, 0)
					.scale(scale)
					.render(graphics);
			blockElement(CDGPartialModels.JEI_ENGINE_PISTON)
					.atLocal(0, pistonOffset, 0)
					.scale(scale)
					.render(graphics);
		} else {
			PartialModel[] pistons = engine == EngineTypes.MODULAR ? modularPistons : normalPistons;
			int frame = (int) (angle * 18 % 360) / 36;
			int pistonIndex = Math.max(0, Math.min(frame - 1, pistons.length * 2 - frame));
			blockElement(pistons[pistonIndex])
					.rotateBlock(0, 90, 0)
					.scale(scale)
					.render(graphics);
		}

		BlockState state = switch (engine) {
			case NORMAL -> normalState;
			case MODULAR -> modularState;
			case HUGE -> hugeState;
		};
		blockElement(state)
				.rotateBlock(0, 90, 0)
				.scale(scale)
				.render(graphics);

		pose.popPose();
	}
}