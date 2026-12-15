package dev.celestiacraft.cmi.common.block.general_astronautic_platform;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

// 平台坐标在 NBT 中的读写工具
public class PlatformBindingHandler {
	private static final String TAG_DIMENSION = "Dimension";
	private static final String TAG_X = "X";
	private static final String TAG_Y = "Y";
	private static final String TAG_Z = "Z";

	// 把一个平台坐标写入 NBT
	public static void write(@NotNull CompoundTag tag, @NotNull String key, @NotNull GlobalPos pos) {
		CompoundTag data = new CompoundTag();
		data.putString(TAG_DIMENSION, pos.dimension().location().toString());
		data.putInt(TAG_X, pos.pos().getX());
		data.putInt(TAG_Y, pos.pos().getY());
		data.putInt(TAG_Z, pos.pos().getZ());
		tag.put(key, data);
	}

	// 从 NBT 读出一个平台坐标, 没有数据时返回 null
	@Nullable
	public static GlobalPos read(@NotNull CompoundTag tag, @NotNull String key) {
		if (!tag.contains(key, CompoundTag.TAG_COMPOUND)) {
			return null;
		}
		CompoundTag data = tag.getCompound(key);
		ResourceLocation location = ResourceLocation.tryParse(data.getString(TAG_DIMENSION));
		if (location == null) {
			return null;
		}
		ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, location);
		BlockPos pos = new BlockPos(data.getInt(TAG_X), data.getInt(TAG_Y), data.getInt(TAG_Z));
		return GlobalPos.of(dimension, pos);
	}
}
