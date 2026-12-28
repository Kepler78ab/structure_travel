package com.structuretravel.locate;

import com.mojang.datafixers.util.Pair;
import com.structuretravel.config.ModConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

/*
 * 2026-12-28 cursor edit: 封装 findNearestMapStructure（与 /locate 同源）
 */
public final class StructureLocator {
	private StructureLocator() {
	}

	public static Optional<BlockPos> findNearest(ServerLevel level, Identifier structureId, BlockPos origin) {
		Registry<Structure> registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Optional<Holder.Reference<Structure>> holder = registry.get(ResourceKey.create(Registries.STRUCTURE, structureId));
		if (holder.isEmpty()) {
			return Optional.empty();
		}
		HolderSet<Structure> set = HolderSet.direct(holder.get());
		int radius = Math.max(8, ModConfigs.effects().searchRadius);
		Pair<BlockPos, Holder<Structure>> result = level.getChunkSource()
				.getGenerator()
				.findNearestMapStructure(level, set, origin, radius, false);
		if (result == null) {
			return Optional.empty();
		}
		return Optional.of(result.getFirst());
	}
}
