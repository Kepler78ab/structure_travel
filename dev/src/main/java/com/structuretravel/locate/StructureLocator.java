package com.structuretravel.locate;

import com.mojang.datafixers.util.Pair;
import com.structuretravel.config.ModConfigs;
import com.structuretravel.config.StructureSetWeights;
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
 * 2026-12-28 cursor edit: locate with adaptive + two-step expanding radius
 */
public final class StructureLocator {
	private StructureLocator() {
	}

	public static Optional<BlockPos> findNearest(ServerLevel level, Identifier structureId, BlockPos origin) {
		return findNearestExpanding(level, structureId, origin);
	}

	/** Two radii: adaptive r1, then min(r1*2, searchRadius). */
	public static Optional<BlockPos> findNearestExpanding(ServerLevel level, Identifier structureId, BlockPos origin) {
		int cap = Math.max(8, ModConfigs.effects().searchRadius);
		int r1 = StructureSetWeights.estimateSearchRadius(level.getServer(), structureId, cap);
		Optional<BlockPos> first = findWithRadius(level, structureId, origin, r1);
		if (first.isPresent()) {
			return first;
		}
		int r2 = Math.min(Math.max(r1 * 2, r1 + 1), cap);
		if (r2 <= r1) {
			return Optional.empty();
		}
		return findWithRadius(level, structureId, origin, r2);
	}

	public static Optional<BlockPos> findWithRadius(
			ServerLevel level,
			Identifier structureId,
			BlockPos origin,
			int radius
	) {
		Registry<Structure> registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Optional<Holder.Reference<Structure>> holder = registry.get(ResourceKey.create(Registries.STRUCTURE, structureId));
		if (holder.isEmpty()) {
			return Optional.empty();
		}
		HolderSet<Structure> set = HolderSet.direct(holder.get());
		int r = Math.max(8, radius);
		Pair<BlockPos, Holder<Structure>> result = level.getChunkSource()
				.getGenerator()
				.findNearestMapStructure(level, set, origin, r, false);
		if (result == null) {
			return Optional.empty();
		}
		return Optional.of(result.getFirst());
	}
}
