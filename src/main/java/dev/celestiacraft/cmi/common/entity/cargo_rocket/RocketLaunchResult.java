package dev.celestiacraft.cmi.common.entity.cargo_rocket;

// 货运火箭发射结果, 失败原因用于提示玩家
public enum RocketLaunchResult {
	SUCCESS(""),
	BUSY(""),
	NOT_SERVER(""),
	NO_BINDING("cargo_rocket.no_binding"),
	NO_ROUTE("cargo_rocket.no_route"),
	NO_DIMENSION("cargo_rocket.no_dimension"),
	NO_PLATFORM("cargo_rocket.no_platform"),
	OCCUPIED("cargo_rocket.occupied"),
	NO_FUEL("cargo_rocket.no_fuel"),
	WRONG_FUEL("cargo_rocket.wrong_fuel"),
	TOO_LOW_TIER("cargo_rocket.too_low_tier"),
	SPAWN_FAILED("cargo_rocket.spawn_failed");

	private final String messageKey;

	RocketLaunchResult(String messageKey) {
		this.messageKey = messageKey;
	}

	// 提示语言键, 空串表示失败无需提示
	public String messageKey() {
		return messageKey;
	}

	public boolean shouldNotify() {
		return !messageKey.isEmpty();
	}
}
