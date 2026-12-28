package com.structuretravel.locate;

import com.structuretravel.config.EffectsConfig;
import com.structuretravel.config.ModConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelData;

/*
 * 2026-12-28 cursor edit: 0.3 trade locate origin — world spawn / villager / n×n grid
 */
public final class LocateOrigins {
	private LocateOrigins() {
	}

	/**
	 * Origin for cartographer pre-locate (stored as anchored scroll anchor).
	 */
	public static BlockPos forTrade(ServerLevel level, BlockPos villagerPos) {
		EffectsConfig cfg = ModConfigs.effects();
		if ("villager".equalsIgnoreCase(cfg.locateOriginMode)) {
			return villagerPos;
		}

		BlockPos spawn = worldSpawnIn(level);
		ChunkPos spawnChunk = ChunkPos.containing(spawn);
		ChunkPos villagerChunk = ChunkPos.containing(villagerPos);
		int dist = Math.max(
				Math.abs(villagerChunk.x() - spawnChunk.x()),
				Math.abs(villagerChunk.z() - spawnChunk.z())
		);
		int switchAt = Math.max(0, cfg.originGridSwitchChunks);
		if (dist <= switchAt) {
			return spawn;
		}

		int n = Math.max(1, cfg.originGridSizeChunks);
		int gx = Math.floorDiv(villagerChunk.x(), n) * n;
		int gz = Math.floorDiv(villagerChunk.z(), n) * n;
		return new BlockPos(gx * 16 + 8, spawn.getY(), gz * 16 + 8);
	}

	private static BlockPos worldSpawnIn(ServerLevel level) {
		LevelData.RespawnData respawn = level.getRespawnData();
		if (respawn.dimension().equals(level.dimension())) {
			return respawn.pos();
		}
		return new BlockPos(0, level.getSeaLevel(), 0);
	}
}
