package dev.celestiacraft.cmi.client.gui;

import com.lowdragmc.lowdraglib.gui.factory.UIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class CargoRocketUIFactory extends UIFactory<CargoRocketEntity> {
	public static final CargoRocketUIFactory INSTANCE = new CargoRocketUIFactory();

	private CargoRocketUIFactory() {
		super(Cmi.loadResource("cargo_rocket"));
	}

	@Override
	protected @Nullable ModularUI createUITemplate(CargoRocketEntity holder, Player entityPlayer) {
		if (holder == null) {
			return null;
		}
		return CargoRocketCargoUI.create(holder, entityPlayer);
	}

	@Override
	protected @Nullable CargoRocketEntity readHolderFromSyncData(FriendlyByteBuf syncData) {
		int entityId = syncData.readVarInt();
		Level level = ClientLevelAccess.currentLevel();
		if (level == null) {
			return null;
		}
		Entity entity = level.getEntity(entityId);
		return entity instanceof CargoRocketEntity rocket ? rocket : null;
	}

	@Override
	protected void writeHolderToSyncData(FriendlyByteBuf syncData, CargoRocketEntity holder) {
		syncData.writeVarInt(holder.getId());
	}
}