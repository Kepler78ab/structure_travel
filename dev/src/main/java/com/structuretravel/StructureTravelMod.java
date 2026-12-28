package com.structuretravel;

import com.structuretravel.config.ModConfigs;
import com.structuretravel.structure.StructureCatalog;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 * 2026-12-28 cursor edit: 模组入口——config、物品、结构目录刷新
 */
public class StructureTravelMod implements ModInitializer {
	public static final String MOD_ID = "structuretravel";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModConfigs.loadGlobal();
		ModComponents.register();
		ModItems.register();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ModConfigs.loadGlobal();
			StructureCatalog.refresh(server);
		});
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) {
				StructureCatalog.refresh(server);
			}
		});

		LOGGER.info("Structure Travel initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
