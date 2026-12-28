package com.structuretravel.config;

import java.util.ArrayList;
import java.util.List;

/*
 * 2026-12-28 cursor edit: effects.json——特效、交易数量、经济（非结构表）
 */
public class EffectsConfig {
	public List<ItemCount> defaultConsumables = List.of(new ItemCount("minecraft:ender_eye", 1));
	public PreciousPool preciousPool = new PreciousPool();
	public int searchRadius = 128;
	public int gamblerEmeraldCost = 2;
	public boolean autoEnableNewStructures = true;
	public Integer defaultMinLevel = null;
	public int catalogBookCostEmeralds = 8;
	/** 未手写规则时的发现默认权重（读不到 structure_set 时） */
	public int discoveredDefaultWeight = 75;
	public int scrollsPerVillagerMin = 5;
	public int scrollsPerVillagerMax = 11;
	public boolean offerGambler = true;
	public boolean offerCatalogBooks = true;
	/** 每本图鉴独立出现概率 */
	public double catalogBookChance = 0.40;
	/** 结构卷出「实时」的概率；其余为定点（需 locate 成功） */
	public double realtimeScrollChance = 0.05;
	/** @deprecated 0.2 起用 realtimeScrollChance；保留以免旧 JSON 反序列化报错 */
	@Deprecated
	public boolean preferAnchoredScrolls = true;
	/** 按 structure_set spacing 估 locate 半径；searchRadius 作上限/回退 */
	public boolean useAdaptiveSearchRadius = true;
	public boolean dedupeSoldChunks = true;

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
