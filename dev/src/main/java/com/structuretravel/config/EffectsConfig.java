package com.structuretravel.config;

import java.util.ArrayList;
import java.util.List;

/*
 * 2026-12-28 cursor edit: effects.json — 0.3 origin / realtime fails / trade relax
 */
public class EffectsConfig {
	public List<ItemCount> defaultConsumables = List.of(new ItemCount("minecraft:ender_eye", 1));
	public PreciousPool preciousPool = new PreciousPool();
	/** Max locate radius (chunks); also expanding-search cap */
	public int searchRadius = 128;
	public int gamblerEmeraldCost = 2;
	public boolean autoEnableNewStructures = true;
	public Integer defaultMinLevel = null;
	public int catalogBookCostEmeralds = 8;
	public int discoveredDefaultWeight = 75;
	public int scrollsPerVillagerMin = 5;
	public int scrollsPerVillagerMax = 11;
	public boolean offerGambler = true;
	public boolean offerCatalogBooks = true;
	public double catalogBookChance = 0.40;
	/** Chance to append at most one realtime scroll after anchored fills */
	public double realtimeScrollChance = 0.05;
	/** @deprecated kept for old JSON */
	@Deprecated
	public boolean preferAnchoredScrolls = true;
	public boolean useAdaptiveSearchRadius = true;
	public boolean dedupeSoldChunks = true;

	/**
	 * Trade/use locate origin: {@code world_spawn} (default) or {@code villager}.
	 */
	public String locateOriginMode = "world_spawn";
	/** Beyond this Chebyshev chunk distance from spawn, snap to n×n grid */
	public int originGridSwitchChunks = 64;
	public int originGridSizeChunks = 32;
	/** After this many skipped offers while filling, relax id + destination dedupe */
	public int dedupeRelaxAfterSkips = 8;
	/** Realtime locate failures allowed before the scroll is destroyed */
	public int realtimeMaxFails = 3;

	public int postTeleportProtectionTicks = 100;
	public int postTeleportDarknessTicks = 70;
	public int postTeleportNauseaTicks = 80;
	public boolean postTeleportUseBlindness = false;
	public int postTeleportBlindnessTicks = 40;
	public int postTeleportResistanceAmplifier = 3;

	public static class ItemCount {
		public String id = "minecraft:ender_eye";
		public int count = 1;

		public ItemCount() {
		}

		public ItemCount(String id, int count) {
			this.id = id;
			this.count = count;
		}
	}

	public static class PreciousPool {
		public List<String> materials = new ArrayList<>(List.of(
				"minecraft:diamond",
				"minecraft:emerald",
				"minecraft:gold_block"
		));
		public List<String> gear = new ArrayList<>(List.of(
				"minecraft:diamond_sword",
				"minecraft:diamond_pickaxe",
				"minecraft:diamond_chestplate",
				"minecraft:diamond_helmet",
				"minecraft:diamond_leggings",
				"minecraft:diamond_boots",
				"minecraft:golden_sword",
				"minecraft:golden_chestplate",
				"minecraft:golden_helmet"
		));
		public int countMin = 1;
		public int countMax = 3;
		public double gearWeight = 0.35;
	}
}
