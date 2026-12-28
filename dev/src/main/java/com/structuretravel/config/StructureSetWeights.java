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
 * 2026-12-28 cursor edit: 从 structure_set placement 估算交易 weight（无原版概率命令）
 */
public final class StructureSetWeights {
	private StructureSetWeights() {
	}

	public static Optional<Integer> estimate(MinecraftServer server, Identifier structureId) {
		Registry<StructureSet> sets = server.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
		for (StructureSet set : sets) {
			boolean contains = false;
			for (StructureSet.StructureSelectionEntry entry : set.structures()) {
				Holder<Structure> holder = entry.structure();
				if (holder.unwrapKey().map(k -> k.identifier().equals(structureId)).orElse(false)) {
					contains = true;
					break;
				}
			}
			if (!contains) {
				continue;
			}
			StructurePlacement placement = set.placement();
			if (placement instanceof ConcentricRingsStructurePlacement) {
				return Optional.of(95);
			}
			if (placement instanceof RandomSpreadStructurePlacement spread) {
				int spacing = Math.max(1, spread.spacing());
				// frequency() 为 protected，公开 API 只用 spacing；超密 spacing=1 压到低权
				int weight = Mth.clamp(Math.round(spacing * 1.2f), 15, 100);
				if (spacing <= 2) {
					weight = Math.min(weight, 25);
				}
				return Optional.of(weight);
			}
			return Optional.of(75);
		}
		return Optional.empty();
	}
}
