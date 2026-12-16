package dev.celestiacraft.cmi.common.block.general_astronautic_platform;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import lombok.Getter;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

// 平台占位锁登记表, 跨维度全局保证一平台同时只对一枚火箭开放
public class PlatformDockTable extends SavedData {
	private static final String DATA_NAME = "cmi_platform_dock";
	private static final String TAG_ENTRIES = "Entries";
	private static final String TAG_PLATFORM = "Platform";
	private static final String TAG_HOLDER = "Holder";
	private static final String TAG_STATE = "State";
	private static final String TAG_EXPIRE = "Expire";
	private static final int LEASE_TICKS = 12000;

	private final Map<GlobalPos, Lease> leases = new HashMap<>();

	public static PlatformDockTable get(@NotNull MinecraftServer server) {
		return server.overworld()
				.getDataStorage()
				.computeIfAbsent(PlatformDockTable::load, PlatformDockTable::new, DATA_NAME);
	}

	// 平台空闲时为火箭登记停泊占位
	public boolean tryDock(@NotNull GlobalPos platform, @NotNull UUID rocket) {
		if (leases.containsKey(platform)) {
			return false;
		}
		leases.put(platform, lease(rocket, PlatformDockState.DOCKED));
		setDirty();
		return true;
	}

	// 原子占用源台与目标台, 任一失败则整体放弃
	public boolean tryLaunch(@Nullable GlobalPos source, @NotNull GlobalPos target, @NotNull UUID rocket) {
		if (source == null || source.equals(target)) {
			return false;
		}
		if (!isHeldBy(source, rocket, PlatformDockState.DOCKED)) {
			return false;
		}
		if (leases.containsKey(target)) {
			return false;
		}
		leases.put(source, lease(rocket, PlatformDockState.LIFTING));
		leases.put(target, lease(rocket, PlatformDockState.INBOUND));
		setDirty();
		return true;
	}

	// 火箭离开源维度后释放源台占位
	public void releaseSource(@Nullable GlobalPos source, @NotNull UUID rocket) {
		if (source == null) {
			return;
		}
		Lease lease = leases.get(source);
		if (lease == null) {
			return;
		}
		if (!lease.getHolder().equals(rocket) || lease.getState() != PlatformDockState.LIFTING) {
			return;
		}
		leases.remove(source);
		setDirty();
	}

	// 落地确认, 只有占位持有者可从在途转为停泊
	public boolean confirmLanding(@NotNull GlobalPos target, @NotNull UUID rocket) {
		Lease lease = leases.get(target);
		if (lease == null) {
			return false;
		}
		if (!lease.getHolder().equals(rocket) || lease.getState() != PlatformDockState.INBOUND) {
			return false;
		}
		leases.put(target, lease(rocket, PlatformDockState.DOCKED));
		setDirty();
		return true;
	}

	// 释放指定平台的占位, 持有者不符时不动作
	public void release(@NotNull GlobalPos platform, @NotNull UUID rocket) {
		Lease lease = leases.get(platform);
		if (lease == null) {
			return;
		}
		if (!lease.getHolder().equals(rocket)) {
			return;
		}
		leases.remove(platform);
		setDirty();
	}

	// 释放该火箭持有的全部占位
	public void releaseAll(@NotNull UUID rocket) {
		Iterator<Map.Entry<GlobalPos, Lease>> iterator = leases.entrySet().iterator();
		boolean removed = false;
		while (iterator.hasNext()) {
			if (iterator.next().getValue().getHolder().equals(rocket)) {
				iterator.remove();
				removed = true;
			}
		}
		if (removed) {
			setDirty();
		}
	}

	// 平台被破坏时清掉其占位
	public void clearPlatform(@NotNull GlobalPos platform) {
		if (leases.remove(platform) != null) {
			setDirty();
		}
	}

	// 平台占位是否由指定火箭以指定状态持有
	public boolean isHeldBy(@NotNull GlobalPos platform, @NotNull UUID rocket, @NotNull PlatformDockState state) {
		Lease lease = leases.get(platform);
		if (lease == null) {
			return false;
		}
		return lease.getHolder().equals(rocket) && lease.getState() == state;
	}

	// 平台当前是否没有任何占位
	public boolean isFree(@NotNull GlobalPos platform) {
		return !leases.containsKey(platform);
	}

	// 取平台当前占位状态, 无占位时返回 null
	@Nullable
	public PlatformDockState getState(@NotNull GlobalPos platform) {
		Lease lease = leases.get(platform);
		if (lease == null) {
			return null;
		}
		return lease.getState();
	}

	// 周期清理超时占位, 防实体丢失导致平台被永久锁死
	public void tick(@NotNull MinecraftServer server) {
		if (leases.isEmpty()) {
			return;
		}
		int now = server.getTickCount();
		Iterator<Map.Entry<GlobalPos, Lease>> iterator = leases.entrySet().iterator();
		boolean changed = false;
		while (iterator.hasNext()) {
			if (iterator.next().getValue().getExpire() <= now) {
				iterator.remove();
				changed = true;
			}
		}
		if (changed) {
			setDirty();
		}
	}

	// 构造一条带当前时间戳的占位记录
	private static Lease lease(@NotNull UUID rocket, @NotNull PlatformDockState state) {
		int now = 0;
		MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
		if (server != null) {
			now = server.getTickCount();
		}
		return new Lease(rocket, state, now + LEASE_TICKS);
	}

	@Override
	public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
		ListTag list = new ListTag();
		for (Map.Entry<GlobalPos, Lease> entry : leases.entrySet()) {
			CompoundTag data = new CompoundTag();
			PlatformBindingHandler.write(data, TAG_PLATFORM, entry.getKey());
			data.putUUID(TAG_HOLDER, entry.getValue().getHolder());
			data.putString(TAG_STATE, entry.getValue().getState().name());
			data.putInt(TAG_EXPIRE, entry.getValue().getExpire());
			list.add(data);
		}
		tag.put(TAG_ENTRIES, list);
		return tag;
	}

	public static PlatformDockTable load(@NotNull CompoundTag tag) {
		PlatformDockTable table = new PlatformDockTable();
		ListTag list = tag.getList(TAG_ENTRIES, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag data = list.getCompound(i);
			GlobalPos platform = PlatformBindingHandler.read(data, TAG_PLATFORM);
			if (platform == null || !data.hasUUID(TAG_HOLDER)) {
				continue;
			}
			UUID holder = data.getUUID(TAG_HOLDER);
			PlatformDockState state = parseState(data.getString(TAG_STATE));
			table.leases.put(platform, new Lease(holder, state, data.getInt(TAG_EXPIRE)));
		}
		return table;
	}

	// 按名称解析状态, 未知名称按在途处理以防重复占用
	private static PlatformDockState parseState(String name) {
		for (PlatformDockState state : PlatformDockState.values()) {
			if (state.name().equals(name)) {
				return state;
			}
		}
		return PlatformDockState.INBOUND;
	}

	// 一条平台占位记录
	@Getter
	public static class Lease {
		private final UUID holder;
		private final PlatformDockState state;
		private final int expire;

		public Lease(@NotNull UUID holder, @NotNull PlatformDockState state, int expire) {
			this.holder = holder;
			this.state = state;
			this.expire = expire;
		}
	}
}
