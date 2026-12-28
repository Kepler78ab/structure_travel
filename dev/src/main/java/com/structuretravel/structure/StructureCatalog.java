package com.structuretravel.structure;

import com.google.gson.Gson;
import com.structuretravel.StructureTravelMod;
import com.structuretravel.config.EffectsConfig;
import com.structuretravel.config.ModConfigs;
import com.structuretravel.config.StructureRule;
import com.structuretravel.config.StructureRulesFile;
import com.structuretravel.config.StructureSetWeights;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/*
 * 2026-12-28 cursor edit: 扫描注册表；分层规则；新结构写入存档 discovered
 */
public final class StructureCatalog {
	private static final Gson GSON = new Gson();
	private static List<CatalogEntry> entries = List.of();
	private static final Map<StructureDimension, List<CatalogEntry>> BY_DIMENSION = new EnumMap<>(StructureDimension.class);

	private StructureCatalog() {
	}

	public static void refresh(MinecraftServer server) {
		ModConfigs.loadWorld(server);
		EffectsConfig effects = ModConfigs.effects();
		Registry<Structure> registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);

		Map<String, StructureRule> newlyFound = new LinkedHashMap<>();
		List<CatalogEntry> built = new ArrayList<>();

		for (var entry : registry.entrySet()) {
			ResourceKey<Structure> key = entry.getKey();
			Identifier id = key.identifier();
			String idStr = id.toString();
			StructureRule rule = ModConfigs.rule(idStr);

			if (rule == null) {
				if (!effects.autoEnableNewStructures) {
					continue;
				}
				StructureRule discovered = new StructureRule();
				discovered.enabled = true;
				discovered.weight = StructureSetWeights.estimate(server, id)
						.orElse(effects.discoveredDefaultWeight);
				discovered.dimension = inferDimensionKey(entry.getValue());
				newlyFound.put(idStr, discovered);
				rule = discovered;
			}

			boolean enabled = rule.enabled == null || rule.enabled;
			if (!enabled) {
				continue;
			}
			int weight = rule.weight != null ? rule.weight : effects.discoveredDefaultWeight;
			if (weight <= 0) {
				continue;
			}

			StructureDimension dimension = resolveDimension(entry.getValue(), rule);
			Integer minLevel = rule.minLevel != null ? rule.minLevel : effects.defaultMinLevel;
			built.add(new CatalogEntry(id, dimension, rule.displayName, minLevel, weight));
		}

		if (!newlyFound.isEmpty()) {
			mergeAndSaveDiscovered(server, newlyFound);
		}

		built.sort((a, b) -> a.id().toString().compareToIgnoreCase(b.id().toString()));
		entries = List.copyOf(built);
		BY_DIMENSION.clear();
		for (StructureDimension dim : StructureDimension.values()) {
			BY_DIMENSION.put(dim, new ArrayList<>());
		}
		for (CatalogEntry e : entries) {
			BY_DIMENSION.get(e.dimension()).add(e);
		}
		for (StructureDimension dim : StructureDimension.values()) {
			BY_DIMENSION.put(dim, List.copyOf(BY_DIMENSION.get(dim)));
		}
		StructureTravelMod.LOGGER.info("Structure catalog refreshed: {} enabled", entries.size());
	}

	private static void mergeAndSaveDiscovered(MinecraftServer server, Map<String, StructureRule> newlyFound) {
		Path path = server.getWorldPath(LevelResource.ROOT)
				.resolve("serverconfig").resolve("structuretravel").resolve("discovered.json");
		Map<String, StructureRule> existing = new LinkedHashMap<>();
		try {
			if (Files.exists(path)) {
				try (var reader = Files.newBufferedReader(path)) {
					StructureRulesFile file = GSON.fromJson(reader, StructureRulesFile.class);
					if (file != null && file.structures != null) {
						existing.putAll(file.structures);
					}
				}
			}
		} catch (Exception e) {
			StructureTravelMod.LOGGER.warn("Could not read existing discovered.json", e);
		}
		boolean changed = false;
		for (var e : newlyFound.entrySet()) {
			if (!existing.containsKey(e.getKey())) {
				existing.put(e.getKey(), e.getValue());
				changed = true;
			}
		}
		if (changed) {
			ModConfigs.saveDiscovered(server, existing);
		}
	}

	public static List<CatalogEntry> all() {
		return entries;
	}

	public static List<CatalogEntry> byDimension(StructureDimension dimension) {
		return BY_DIMENSION.getOrDefault(dimension, List.of());
	}

	public static Optional<CatalogEntry> find(Identifier id) {
		for (CatalogEntry entry : entries) {
			if (entry.id().equals(id)) {
				return Optional.of(entry);
			}
		}
		return Optional.empty();
	}

	public static List<CatalogEntry> eligibleForLevel(int villagerLevel) {
		List<CatalogEntry> list = new ArrayList<>();
		for (CatalogEntry entry : entries) {
			if (entry.minLevel() == null || villagerLevel >= entry.minLevel()) {
				list.add(entry);
			}
		}
		return list;
	}

	private static StructureDimension resolveDimension(Structure structure, StructureRule rule) {
		if (rule != null && rule.dimension != null && !rule.dimension.isBlank()) {
			return switch (rule.dimension.toLowerCase(Locale.ROOT)) {
				case "overworld" -> StructureDimension.OVERWORLD;
				case "nether" -> StructureDimension.NETHER;
				case "end" -> StructureDimension.END;
				default -> StructureDimension.UNKNOWN;
			};
		}
		return inferDimension(structure);
	}

	private static String inferDimensionKey(Structure structure) {
		return switch (inferDimension(structure)) {
			case NETHER -> "nether";
			case END -> "end";
			case OVERWORLD -> "overworld";
			case UNKNOWN -> "unknown";
		};
	}

	private static StructureDimension inferDimension(Structure structure) {
		boolean overworld = false;
		boolean nether = false;
		boolean end = false;
		for (Holder<Biome> biome : structure.biomes()) {
			if (biome.is(BiomeTags.IS_NETHER)) {
				nether = true;
			} else if (biome.is(BiomeTags.IS_END)) {
				end = true;
			} else if (biome.is(BiomeTags.IS_OVERWORLD)) {
				overworld = true;
			} else {
				overworld = true;
			}
		}
		int hits = (overworld ? 1 : 0) + (nether ? 1 : 0) + (end ? 1 : 0);
		if (hits != 1) {
			return StructureDimension.UNKNOWN;
		}
		if (nether) {
			return StructureDimension.NETHER;
		}
		if (end) {
			return StructureDimension.END;
		}
		return StructureDimension.OVERWORLD;
	}
}
