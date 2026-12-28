package com.structuretravel.structure;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/*
 * 2026-12-28 cursor edit: Level 维度 ↔ 结构目录维度
 */
public final class DimensionHelper {
	private DimensionHelper() {
	}

	public static StructureDimension fromLevel(ResourceKey<Level> dimension) {
		if (Level.NETHER.equals(dimension)) {
			return StructureDimension.NETHER;
		}
		if (Level.END.equals(dimension)) {
			return StructureDimension.END;
		}
		if (Level.OVERWORLD.equals(dimension)) {
			return StructureDimension.OVERWORLD;
		}
		return StructureDimension.UNKNOWN;
	}
}
