package com.structuretravel.item;

import com.structuretravel.structure.StructureDimension;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/*
 * 2026-12-28 cursor edit: 定点卷按维度套原版旗帜图案 item_model 占位
 */
public final class ScrollAppearances {
	private ScrollAppearances() {
	}

	public static void applyAnchoredModel(ItemStack scroll, StructureDimension dimension) {
		Identifier model = switch (dimension) {
			case OVERWORLD -> Identifier.withDefaultNamespace("globe_banner_pattern");
			case NETHER -> Identifier.withDefaultNamespace("piglin_banner_pattern");
			case END -> Identifier.withDefaultNamespace("skull_banner_pattern");
			case UNKNOWN -> Identifier.withDefaultNamespace("flow_banner_pattern");
		};
		scroll.set(DataComponents.ITEM_MODEL, model);
	}
}
