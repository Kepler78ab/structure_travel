package com.structuretravel.config;

import java.util.List;

/*
 * 2026-12-28 cursor edit: 单条结构规则（default / discovered / 覆盖共用）
 */
public class StructureRule {
	public Boolean enabled;
	public Integer weight;
	public Integer minLevel;
	public String dimension;
	public String displayName;
	public List<EffectsConfig.ItemCount> consumables;
	public Integer emeralds;
	public List<EffectsConfig.ItemCount> extra;

	public StructureRule copy() {
		StructureRule c = new StructureRule();
		c.enabled = enabled;
		c.weight = weight;
		c.minLevel = minLevel;
		c.dimension = dimension;
		c.displayName = displayName;
		c.consumables = consumables;
		c.emeralds = emeralds;
		c.extra = extra;
		return c;
	}

	public static StructureRule merge(StructureRule base, StructureRule overlay) {
		if (base == null) {
			return overlay == null ? null : overlay.copy();
		}
		if (overlay == null) {
			return base.copy();
		}
		StructureRule m = base.copy();
		if (overlay.enabled != null) {
			m.enabled = overlay.enabled;
		}
		if (overlay.weight != null) {
			m.weight = overlay.weight;
		}
		if (overlay.minLevel != null) {
			m.minLevel = overlay.minLevel;
		}
		if (overlay.dimension != null) {
			m.dimension = overlay.dimension;
		}
		if (overlay.displayName != null) {
			m.displayName = overlay.displayName;
		}
		if (overlay.consumables != null) {
			m.consumables = overlay.consumables;
		}
		if (overlay.emeralds != null) {
			m.emeralds = overlay.emeralds;
		}
		if (overlay.extra != null) {
			m.extra = overlay.extra;
		}
		return m;
	}
}
