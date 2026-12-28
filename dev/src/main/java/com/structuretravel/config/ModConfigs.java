package com.structuretravel.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.structuretravel.StructureTravelMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 * 2026-12-28 cursor edit: structuretravel_config 分层加载；失败回退内置；discovered 跟存档
 */
public final class ModConfigs {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private static EffectsConfig effects = new EffectsConfig();
	/** 合并后的运行时规则：id -> rule */
	private static Map<String, StructureRule> rules = Map.of();
	private static Map<String, StructureRule> builtin = Map.of();
	private static Map<String, StructureRule> global = Map.of();
	private static Map<String, StructureRule> discovered = Map.of();

	private ModConfigs() {
	}

	public static EffectsConfig effects() {
		return effects;
	}

	public static StructureRule rule(String id) {
		return rules.get(id);
	}

	public static Map<String, StructureRule> rules() {
		return rules;
	}

	public static void loadGlobal() {
		Path root = FabricLoader.getInstance().getConfigDir().resolve("structuretravel_config");
		builtin = loadBuiltin();
		effects = loadEffects(root.resolve("effects.json"));
		global = loadStructureDir(root.resolve("structure_config"), builtin);
		rebuildMerged();
		StructureTravelMod.LOGGER.info("Loaded global structuretravel_config ({} structure rules)", rules.size());
	}

	public static void loadWorld(MinecraftServer server) {
		Path worldRoot = server.getWorldPath(LevelResource.ROOT);
		Path discoveredPath = worldRoot.resolve("serverconfig").resolve("structuretravel").resolve("discovered.json");
		discovered = readStructureFile(discoveredPath);
		rebuildMerged();
	}

	public static void saveDiscovered(MinecraftServer server, Map<String, StructureRule> toWrite) {
		Path path = server.getWorldPath(LevelResource.ROOT)
				.resolve("serverconfig").resolve("structuretravel").resolve("discovered.json");
		try {
			Files.createDirectories(path.getParent());
			StructureRulesFile file = new StructureRulesFile();
			file.structures = new LinkedHashMap<>(toWrite);
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(file, writer);
			}
			discovered = Map.copyOf(toWrite);
			rebuildMerged();
			StructureTravelMod.LOGGER.info("Wrote {} discovered structures to {}", toWrite.size(), path);
		} catch (Exception e) {
			StructureTravelMod.LOGGER.error("Failed to write discovered.json", e);
		}
	}

	private static void rebuildMerged() {
		Map<String, StructureRule> merged = new LinkedHashMap<>();
		putAllMerge(merged, builtin);
		putAllMerge(merged, global);
		putAllMerge(merged, discovered);
		rules = Map.copyOf(merged);
	}

	private static void putAllMerge(Map<String, StructureRule> into, Map<String, StructureRule> layer) {
		for (var e : layer.entrySet()) {
			into.put(e.getKey(), StructureRule.merge(into.get(e.getKey()), e.getValue()));
		}
	}

	private static EffectsConfig loadEffects(Path path) {
		try {
			Files.createDirectories(path.getParent());
			if (Files.notExists(path)) {
				EffectsConfig def = new EffectsConfig();
				try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
					GSON.toJson(def, writer);
				}
				return def;
			}
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				EffectsConfig loaded = GSON.fromJson(reader, EffectsConfig.class);
				return loaded != null ? loaded : new EffectsConfig();
			}
		} catch (Exception e) {
			StructureTravelMod.LOGGER.error("Failed to load effects.json, using defaults", e);
			return new EffectsConfig();
		}
	}

	private static Map<String, StructureRule> loadBuiltin() {
		try (InputStream in = StructureTravelMod.class.getClassLoader()
				.getResourceAsStream("data/structuretravel/builtin/default_structures.json")) {
			if (in == null) {
				StructureTravelMod.LOGGER.error("Missing builtin default_structures.json");
				return Map.of();
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				StructureRulesFile file = GSON.fromJson(reader, StructureRulesFile.class);
				if (file == null || file.structures == null) {
					return Map.of();
				}
				return Map.copyOf(file.structures);
			}
		} catch (Exception e) {
			StructureTravelMod.LOGGER.error("Failed to load builtin structures", e);
			return Map.of();
		}
	}

	private static Map<String, StructureRule> loadStructureDir(Path dir, Map<String, StructureRule> fallbackBuiltin) {
		try {
			Files.createDirectories(dir);
			Path defaultJson = dir.resolve("default.json");
			if (Files.notExists(defaultJson)) {
				StructureRulesFile file = new StructureRulesFile();
				file.structures = new LinkedHashMap<>(fallbackBuiltin);
				try (Writer writer = Files.newBufferedWriter(defaultJson, StandardCharsets.UTF_8)) {
					GSON.toJson(file, writer);
				}
				StructureTravelMod.LOGGER.info("Wrote {}", defaultJson);
			}

			Map<String, StructureRule> merged = new LinkedHashMap<>();
			// default.json first
			merged.putAll(readStructureFile(defaultJson));
			try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
				for (Path path : stream) {
					if (path.getFileName().toString().equalsIgnoreCase("default.json")) {
						continue;
					}
					putAllMerge(merged, readStructureFile(path));
				}
			}
			return Map.copyOf(merged);
		} catch (Exception e) {
			StructureTravelMod.LOGGER.error("Failed to load structure_config, using builtin only", e);
			return Map.copyOf(fallbackBuiltin);
		}
	}

	private static Map<String, StructureRule> readStructureFile(Path path) {
		if (Files.notExists(path)) {
			return Map.of();
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			StructureRulesFile file = GSON.fromJson(reader, StructureRulesFile.class);
			if (file == null || file.structures == null) {
				return Map.of();
			}
			return Map.copyOf(file.structures);
		} catch (Exception e) {
			StructureTravelMod.LOGGER.error("Failed to read {}", path, e);
			return Map.of();
		}
	}
}
