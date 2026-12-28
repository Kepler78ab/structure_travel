package com.structuretravel.trade;

import com.structuretravel.ModComponents;
import com.structuretravel.ModItems;
import com.structuretravel.config.EffectsConfig;
import com.structuretravel.config.ModConfigs;
import com.structuretravel.item.CatalogBookItem;
import com.structuretravel.item.ScrollAppearances;
import com.structuretravel.locate.StructureLocator;
import com.structuretravel.scroll.ScrollData;
import com.structuretravel.structure.CatalogEntry;
import com.structuretravel.structure.StructureCatalog;
import com.structuretravel.structure.StructureNames;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/*
 * 2026-12-28 cursor edit: 5~11 加权卷；默认定点；realtimeScrollChance≈5%；locate 失败不出货
 */
public final class CartographerTrades {
	private CartographerTrades() {
	}

	public static void inject(Villager villager, ServerLevel level) {
		if (!villager.getVillagerData().profession().is(VillagerProfession.CARTOGRAPHER)) {
			return;
		}
		EffectsConfig config = ModConfigs.effects();
		MerchantOffers offers = villager.getOffers();
		RandomSource random = villager.getRandom();
		int villagerLevel = villager.getVillagerData().level();

		List<CatalogEntry> pool = new ArrayList<>(StructureCatalog.eligibleForLevel(villagerLevel));
		int min = Math.max(0, config.scrollsPerVillagerMin);
		int max = Math.max(min, config.scrollsPerVillagerMax);
		int wanted = min + (max > min ? random.nextInt(max - min + 1) : 0);
		double realtimeChance = Math.max(0.0, Math.min(1.0, config.realtimeScrollChance));

		Set<String> used = new HashSet<>();
		int added = 0;
		int guard = 0;
		while (added < wanted && !pool.isEmpty() && guard++ < 64) {
			CatalogEntry entry = pickWeighted(pool, random);
			if (entry == null || !used.add(entry.id().toString())) {
				pool.removeIf(e -> used.contains(e.id().toString()));
				continue;
			}
			boolean wantRealtime = random.nextDouble() < realtimeChance;
			MerchantOffer offer = createStructureOffer(villager, level, entry, random, wantRealtime);
			if (offer != null) {
				offers.add(offer);
				added++;
			}
			pool.removeIf(e -> e.id().equals(entry.id()));
		}

		if (config.offerGambler) {
			ItemStack gambler = new ItemStack(ModItems.GAMBLER_SCROLL);
			gambler.set(ModComponents.SCROLL_DATA, ScrollData.EMPTY_GAMBLER);
			gambler.set(DataComponents.CUSTOM_NAME, Component.translatable("item.structuretravel.gambler_scroll"));
			offers.add(TradePricing.gamblerOffer(gambler));
		}

		if (config.offerCatalogBooks) {
			double chance = Math.max(0.0, Math.min(1.0, config.catalogBookChance));
			if (random.nextDouble() < chance) {
				offers.add(TradePricing.catalogOffer(catalogStack(ModItems.CATALOG_OVERWORLD)));
			}
			if (random.nextDouble() < chance) {
				offers.add(TradePricing.catalogOffer(catalogStack(ModItems.CATALOG_NETHER)));
			}
			if (random.nextDouble() < chance) {
				offers.add(TradePricing.catalogOffer(catalogStack(ModItems.CATALOG_END)));
			}
		}
	}

	private static CatalogEntry pickWeighted(List<CatalogEntry> pool, RandomSource random) {
		int total = 0;
		for (CatalogEntry e : pool) {
			total += Math.max(0, e.weight());
		}
		if (total <= 0) {
			return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
		}
		int roll = random.nextInt(total);
		int acc = 0;
		for (CatalogEntry e : pool) {
			acc += Math.max(0, e.weight());
			if (roll < acc) {
				return e;
			}
		}
		return pool.get(pool.size() - 1);
	}

	private static MerchantOffer createStructureOffer(
			Villager villager,
			ServerLevel level,
			CatalogEntry entry,
			RandomSource random,
			boolean wantRealtime
	) {
		ItemStack scroll;
		if (wantRealtime) {
			scroll = new ItemStack(ModItems.REALTIME_SCROLL);
			scroll.set(ModComponents.SCROLL_DATA, ScrollData.realtime(entry.id()));
		} else {
			BlockPos origin = villager.blockPosition();
			Optional<BlockPos> found = StructureLocator.findNearest(level, entry.id(), origin);
			if (found.isEmpty()) {
				return null;
			}
			if (ModConfigs.effects().dedupeSoldChunks && SoldDestinationTracker.isSold(level.dimension(), found.get())) {
				return null;
			}
			scroll = new ItemStack(ModItems.ANCHORED_SCROLL);
			GlobalPos anchor = GlobalPos.of(level.dimension(), origin);
			GlobalPos dest = GlobalPos.of(level.dimension(), found.get());
			scroll.set(ModComponents.SCROLL_DATA, ScrollData.anchored(entry.id(), anchor, Optional.of(dest)));
			ScrollAppearances.applyAnchoredModel(scroll, entry.dimension());
			if (ModConfigs.effects().dedupeSoldChunks) {
				SoldDestinationTracker.mark(level.dimension(), found.get());
			}
		}

		scroll.set(DataComponents.CUSTOM_NAME, Component.translatable(
				"structuretravel.item.scroll_named",
				StructureNames.display(entry.id(), entry.displayNameOverride())
		));
		return TradePricing.offerForStructure(entry.id(), scroll, random);
	}

	private static ItemStack catalogStack(net.minecraft.world.item.Item item) {
		ItemStack stack = new ItemStack(item);
		if (item instanceof CatalogBookItem book) {
			stack.set(DataComponents.WRITTEN_BOOK_CONTENT, book.buildContent());
			stack.set(DataComponents.CUSTOM_NAME, Component.translatable(
					"item.structuretravel.catalog_" + book.dimension().name().toLowerCase()
			));
		}
		return stack;
	}
}
