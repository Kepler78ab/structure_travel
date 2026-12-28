package com.structuretravel.structure;

import net.minecraft.resources.Identifier;

/*
 * 2026-12-28 cursor edit: 目录条目含交易 weight
 */
public record CatalogEntry(
		Identifier id,
		StructureDimension dimension,
		String displayNameOverride,
		Integer minLevel,
		int weight
) {
}
