package com.structuretravel.structure;

/*
 * 2026-12-28 cursor edit: 结构维度分组（图鉴书与交易过滤）
 */
public enum StructureDimension {
	OVERWORLD,
	NETHER,
	END,
	UNKNOWN;

	public String langKey() {
		return "structuretravel.dimension." + name().toLowerCase();
	}
}
