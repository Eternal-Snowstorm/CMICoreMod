package dev.celestiacraft.cmi.common.register;

import com.tterrag.registrate.util.entry.EntityEntry;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketEntity;
import dev.celestiacraft.cmi.common.entity.cargo_rocket.CargoRocketTier;
import dev.celestiacraft.cmi.common.entity.coin_projectile.CoinProjectileEntity;
import dev.celestiacraft.cmi.common.entity.dev.qi_month.QiMonthEntity;
import dev.celestiacraft.cmi.common.entity.space_elevator.SpaceElevatorEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.EnumMap;
import java.util.Map;

public class CmiEntity {
	public static final EntityEntry<QiMonthEntity> QI_MONTH;
	public static final EntityEntry<SpaceElevatorEntity> SPACE_ELEVATOR;
	public static final EntityEntry<CoinProjectileEntity> COIN_PROJECTILE;
	private static final Map<CargoRocketTier, EntityEntry<CargoRocketEntity>> CARGO_ROCKETS = new EnumMap<>(CargoRocketTier.class);

	public static EntityEntry<CargoRocketEntity> cargoRocket(CargoRocketTier tier) {
		return CARGO_ROCKETS.get(tier);
	}

	static {
		for (CargoRocketTier tier : CargoRocketTier.values()) {
			EntityEntry<CargoRocketEntity> entry = Cmi.REGISTRATE
					.<CargoRocketEntity>entity(tier.registryName(), (type, level) -> {
						return new CargoRocketEntity(type, level, tier);
					}, MobCategory.MISC)
					.properties((builder) -> {
						builder.sized(tier.width(), tier.height())
								.clientTrackingRange(10)
								.updateInterval(3);
					})
					.register();
			CARGO_ROCKETS.put(tier, entry);
		}

		/*
		 * 硬币发射器弹射物: 尺寸与原版箭一致; 因为渲染姿态跟随运动方向, 更新频率要高一些
		 */
		COIN_PROJECTILE = Cmi.REGISTRATE.<CoinProjectileEntity>entity("coin_projectile", CoinProjectileEntity::new, MobCategory.MISC)
				.properties((builder) -> {
					builder.sized(0.25f, 0.25f)
							.clientTrackingRange(8)
							.updateInterval(2);
				})
				.register();
		QI_MONTH = Cmi.REGISTRATE.entity("qi_month", QiMonthEntity::new, MobCategory.CREATURE)
				.properties((builder) -> {
					builder.sized(0.6f, 1.8f);
				})
				.loot((tables, entity) -> {
					tables.add(entity, LootTable.lootTable());
				})
				.register();
		SPACE_ELEVATOR = Cmi.REGISTRATE.entity("space_elevator", SpaceElevatorEntity::new, MobCategory.MISC)
				.properties((builder) -> {
					builder.sized(0.95f, 2.15f)
							.clientTrackingRange(256)
							.updateInterval(1);
				})
				.register();
	}

	public static void register() {
		Cmi.LOGGER.info("{} Entities Registered!", Cmi.NAME);
	}
}