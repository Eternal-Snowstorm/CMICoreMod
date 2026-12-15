package dev.celestiacraft.cmi.common.block.general_astronautic_platform;

// 平台占位锁状态, 覆盖升空，在途与停泊
public enum PlatformDockState {
	// 台上火箭正在倒计时或上升, 尚未离开源维度
	LIFTING,
	// 已有火箭预约降落本平台
	INBOUND,
	// 火箭停在台上
	DOCKED
}
