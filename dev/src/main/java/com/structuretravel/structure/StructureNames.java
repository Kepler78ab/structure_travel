package com.structuretravel.structure;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/*
 * 2026-12-28 cursor edit: 结构显示名 = lang structure.ns.path，否则美化 id
 */
public final class StructureNames {
	private StructureNames() {
	}

	public static String langKey(Identifier id) {
		return "structure." + id.getNamespace() + "." + id.getPath().replace('/', '.');
	}

	public static MutableComponent display(Identifier id, String override) {
		if (override != null && !override.isBlank()) {
			return Component.literal(override);
		}
		return Component.translatableWithFallback(langKey(id), pretty(id));
	}

	public static String pretty(Identifier id) {
		String path = id.getPath();
		int slash = path.lastIndexOf('/');
		String leaf = slash >= 0 ? path.substring(slash + 1) : path;
		String[] parts = leaf.split("_");
		StringBuilder sb = new StringBuilder();
		for (String part : parts) {
			if (part.isEmpty()) {
				continue;
			}
			if (!sb.isEmpty()) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(part.charAt(0)));
			if (part.length() > 1) {
				sb.append(part.substring(1));
			}
		}
		if (!"minecraft".equals(id.getNamespace())) {
			sb.append(" [").append(id.getNamespace()).append(']');
		}
		return sb.toString();
	}
}
