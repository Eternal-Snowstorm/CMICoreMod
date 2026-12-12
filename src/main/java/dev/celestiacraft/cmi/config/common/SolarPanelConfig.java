package dev.celestiacraft.cmi.config.common;

import dev.celestiacraft.libs.config.api.ConfigModule;
import mekanism.api.math.FloatingLong;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class SolarPanelConfig extends ConfigModule {
	private static ForgeConfigSpec.LongValue PRODUCTION;
	private static ForgeConfigSpec.LongValue CAPACITY;
	private static ForgeConfigSpec.DoubleValue RAIN_PENALTY;
	private static ForgeConfigSpec.ConfigValue<String> ORBIT_KEYWORD;
	private static ForgeConfigSpec.ConfigValue<List<? extends String>> ORBIT_DIMENSIONS;

	public SolarPanelConfig(ForgeConfigSpec.Builder builder) {
		super(builder, "solar_panel", "Solar Panel");
	}

	@Override
	protected void addConfigs() {
		PRODUCTION = builder.comment("Peak energy output of a single solar panel per tick")
				.comment("Unit: Joules per tick, 20 ticks = 1 second")
				.defineInRange("production", 50L, 1L, 1_000_000L);

		CAPACITY = builder.comment("Energy storage of a single solar panel")
				.comment("A rectangular array multiplies this value by its panel count")
				.defineInRange("capacity", 96_000L, 1L, 1_000_000_000L);

		RAIN_PENALTY = builder.comment("Output multiplier while raining in a biome that supports rain")
				.defineInRange("rain_penalty", 0.2D, 0.0D, 1.0D);

		ORBIT_KEYWORD = builder.comment("Keyword used to detect orbit dimensions by dimension id, dimension type effects or biome id")
				.define("orbit_keyword", "orbit");

		ORBIT_DIMENSIONS = builder.comment("Extra dimension ids that are always treated as orbit dimensions")
				.defineListAllowEmpty(List.of("orbit_dimensions"), List.<String>of(), (entry) -> {
					return entry instanceof String;
				});
	}

	// 单块峰值产能
	public static FloatingLong getProduction() {
		return FloatingLong.create(PRODUCTION.get());
	}

	// 单块储能容量
	public static FloatingLong getCapacity() {
		return FloatingLong.create(CAPACITY.get());
	}

	// 雨天产能倍率
	public static float getRainPenalty() {
		return RAIN_PENALTY.get().floatValue();
	}

	// 轨道维度识别关键字
	public static String getOrbitKeyword() {
		return ORBIT_KEYWORD.get();
	}

	// 额外声明的轨道维度
	public static List<? extends String> getOrbitDimensions() {
		return ORBIT_DIMENSIONS.get();
	}
}
