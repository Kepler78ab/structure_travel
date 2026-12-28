package com.structuretravel;

import com.structuretravel.scroll.ScrollData;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

/*
 * 2026-12-28 cursor edit: 注册卷轴数据组件
 */
public final class ModComponents {
	public static final DataComponentType<ScrollData> SCROLL_DATA = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			StructureTravelMod.id("scroll_data"),
			DataComponentType.<ScrollData>builder()
					.persistent(ScrollData.CODEC)
					.networkSynchronized(ScrollData.STREAM_CODEC)
					.build()
	);

	private ModComponents() {
	}

	public static void register() {
	}
}
