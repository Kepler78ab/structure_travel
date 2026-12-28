package com.structuretravel;

import com.structuretravel.item.CatalogBookItem;
import com.structuretravel.item.StructureScrollItem;
import com.structuretravel.structure.StructureDimension;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

/*
 * 2026-12-28 cursor edit: 注册卷轴与三本维度图鉴；纸模型 + 附魔光效
 */
public final class ModItems {
	public static final Item REALTIME_SCROLL = register("realtime_scroll", StructureScrollItem::new, scrollProps());
	public static final Item ANCHORED_SCROLL = register("anchored_scroll", StructureScrollItem::new, scrollProps());
	public static final Item GAMBLER_SCROLL = register("gambler_scroll", StructureScrollItem::new, scrollProps());

	public static final Item CATALOG_OVERWORLD = register(
			"catalog_overworld",
			props -> new CatalogBookItem(props, StructureDimension.OVERWORLD),
			bookProps()
	);
	public static final Item CATALOG_NETHER = register(
			"catalog_nether",
			props -> new CatalogBookItem(props, StructureDimension.NETHER),
			bookProps()
	);
	public static final Item CATALOG_END = register(
			"catalog_end",
			props -> new CatalogBookItem(props, StructureDimension.END),
			bookProps()
	);

	private ModItems() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.accept(REALTIME_SCROLL);
			output.accept(ANCHORED_SCROLL);
			output.accept(GAMBLER_SCROLL);
			output.accept(CATALOG_OVERWORLD);
			output.accept(CATALOG_NETHER);
			output.accept(CATALOG_END);
		});
	}

	private static Item.Properties scrollProps() {
		// 模型由 assets/structuretravel/items/*.json 指向原版 paper；此处只加光效
		return new Item.Properties()
				.stacksTo(16)
				.rarity(Rarity.UNCOMMON)
				.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
	}

	private static Item.Properties bookProps() {
		// 模型由 assets/structuretravel/items/*.json 指向原版 written_book
		return new Item.Properties()
				.stacksTo(1)
				.rarity(Rarity.UNCOMMON);
	}

	private static Item register(String path, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StructureTravelMod.id(path));
		Item item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
