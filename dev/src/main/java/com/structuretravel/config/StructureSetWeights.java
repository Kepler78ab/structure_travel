package com.structuretravel.config;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.Optional;

/*
 * 2026-12-28 cursor edit: structure_set → 交易 weight / 自适应 locate 半径
 */
public final class StructureSetWeights {
	private StructureSetWeights() {
	}

	public static Optional<Integer> estimate(MinecraftServer server, Identifier structureId) {
		return findPlacement(server, structureId).map(placement -> {
			if (placement instanceof ConcentricRingsStructurePlacement) {
				return 95;
			}
			if (placement instanceof RandomSpreadStructurePlacement spread) {
				int spacing = Math.max(1, spread.spacing());
				int weight = Mth.clamp(Math.round(spacing * 1.2f), 15, 100);
				if (spacing <= 2) {
					weight = Math.min(weight, 25);
				}
				return weight;
			}
			return 75;
		});
	}

	/**
	 * Locate 搜索半径（区块）：稠密结构用小半径，稀有用大半径，封顶为 effects.searchRadius。
	 */
	public static int estimateSearchRadius(MinecraftServer server, Identifier structureId, int maxRadius) {
		int cap = Math.max(8, maxRadius);
		EffectsConfig effects = ModConfigs.effects();
		if (!effects.useAdaptiveSearchRadius) {
			return cap;
		}
		Optional<StructurePlacement> placement = findPlacement(server, structureId);
		if (placement.isEmpty()) {
			return cap;
		}
		StructurePlacement p = placement.get();
		if (p instanceof ConcentricRingsStructurePlacement) {
			return cap;
		}
		if (p instanceof RandomSpreadStructurePlacement spread) {
			int spacing = Math.max(1, spread.spacing());
			int adaptive = Mth.clamp(Math.round(spacing * 2.5f), 16, cap);
			if (spacing <= 2) {
				adaptive = Math.min(adaptive, 24);
			}
			return Math.max(8, adaptive);
		}
		return cap;
	}

	private static Optional<StructurePlacement> findPlacement(MinecraftServer server, Identifier structureId) {
		Registry<StructureSet> sets = server.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
		for (StructureSet set : sets) {
			for (StructureSet.StructureSelectionEntry entry : set.structures()) {
				Holder<Structure> holder = entry.structure();
				if (holder.unwrapKey().map(k -> k.identifier().equals(structureId)).orElse(false)) {
					return Optional.of(set.placement());
				}
			}
		}
		return Optional.empty();
	}
}
