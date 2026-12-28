package com.structuretravel.item;

import com.structuretravel.structure.CatalogEntry;
import com.structuretravel.structure.StructureCatalog;
import com.structuretravel.structure.StructureDimension;
import com.structuretravel.structure.StructureNames;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.core.component.DataComponents;

import java.util.ArrayList;
import java.util.List;

/*
 * 2026-12-28 cursor edit: 右键按当前目录重算图鉴书页（显示名 + id）
 */
public class CatalogBookItem extends Item {
	private final StructureDimension dimension;

	public CatalogBookItem(Properties properties, StructureDimension dimension) {
		super(properties);
		this.dimension = dimension;
	}

	public StructureDimension dimension() {
		return dimension;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		stack.set(DataComponents.WRITTEN_BOOK_CONTENT, buildContent());
		player.openItemGui(stack, hand);
		return InteractionResult.SUCCESS;
	}

	public WrittenBookContent buildContent() {
		List<CatalogEntry> entries = StructureCatalog.byDimension(dimension);
		List<Filterable<Component>> pages = new ArrayList<>();
		StringBuilder page = new StringBuilder();
		page.append(Component.translatable(dimension.langKey()).getString()).append('\n');
		page.append("——————\n");

		int lines = 2;
		for (CatalogEntry entry : entries) {
			String line = StructureNames.display(entry.id(), entry.displayNameOverride()).getString()
					+ "\n§8" + entry.id() + "§r\n";
			if (lines + 2 > 12) {
				pages.add(Filterable.passThrough(Component.literal(page.toString())));
				page = new StringBuilder();
				lines = 0;
			}
			page.append(line);
			lines += 2;
		}
		if (entries.isEmpty()) {
			page.append(Component.translatable("structuretravel.book.empty").getString());
		}
		pages.add(Filterable.passThrough(Component.literal(page.toString())));

		String title = Component.translatable("item.structuretravel.catalog_" + dimension.name().toLowerCase()).getString();
		return new WrittenBookContent(
				Filterable.passThrough(title.length() > 16 ? title.substring(0, 16) : title),
				"Structure Travel",
				0,
				pages,
				true
		);
	}
}
