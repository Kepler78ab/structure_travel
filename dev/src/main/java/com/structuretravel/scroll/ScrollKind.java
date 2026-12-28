package com.structuretravel.scroll;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/*
 * 2026-12-28 cursor edit: 卷轴种类枚举
 */
public enum ScrollKind implements StringRepresentable {
	REALTIME("realtime"),
	ANCHORED("anchored"),
	GAMBLER("gambler");

	public static final Codec<ScrollKind> CODEC = StringRepresentable.fromEnum(ScrollKind::values);

	private final String name;

	ScrollKind(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
