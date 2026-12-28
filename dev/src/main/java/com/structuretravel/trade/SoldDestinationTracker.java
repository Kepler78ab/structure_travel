package com.structuretravel.trade;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 * 2026-12-28 cursor edit: 已售定点卷轴目的地区块去重
 */
public final class SoldDestinationTracker {
	private static final Map<String, Long> SOLD = new ConcurrentHashMap<>();
	private static final long TTL_MS = 1000L * 60L * 60L * 24L;

	private SoldDestinationTracker() {
	}

	public static boolean isSold(ResourceKey<Level> dimension, BlockPos pos) {
		prune();
		return SOLD.containsKey(key(dimension, pos));
	}

	public static void mark(ResourceKey<Level> dimension, BlockPos pos) {
		SOLD.put(key(dimension, pos), System.currentTimeMillis());
	}

	private static String key(ResourceKey<Level> dimension, BlockPos pos) {
		ChunkPos chunk = ChunkPos.containing(pos);
		return dimension.identifier() + "@" + chunk.x() + "," + chunk.z();
	}

	private static void prune() {
		long now = System.currentTimeMillis();
		SOLD.entrySet().removeIf(e -> now - e.getValue() > TTL_MS);
	}
}
