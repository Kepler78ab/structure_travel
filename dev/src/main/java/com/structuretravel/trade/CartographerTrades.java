package com.structuretravel.trade;

import com.structuretravel.ModComponents;
import com.structuretravel.ModItems;
import com.structuretravel.config.EffectsConfig;
import com.structuretravel.config.ModConfigs;
import com.structuretravel.item.CatalogBookItem;
import com.structuretravel.item.ScrollAppearances;
import com.structuretravel.locate.LocateOrigins;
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
 * 2026-12-28 cursor edit: 0.3 spawn/grid origin, two-step locate, relax dedupe, max 1 realtime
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
		int relaxAfter = Math.max(1, config.dedupeRelaxAfterSkips);

		BlockPos searchOrigin = LocateOrigins.forTrade(level, villager.blockPosition());
		Set<String> used = new HashSet<>();
		int added = 0;
		int skips = 0;
		boolean relax = false;
		int guard = 0;

		while (added < wanted && !pool.isEmpty() && guard++ < 96) {
			CatalogEntry entry = pickWeighted(pool, random);
			if (entry == null) {
				break;
			}
			if (!relax && !used.add(entry.id().toString())) {
				skips++;
				if (skips >= relaxAfter) {
					relax = true;
				}
				pool.removeIf(e -> used.contains(e.id().toString()));
				continue;
			}

			MerchantOffer offer = createAnchoredOffer(level, entry, searchOrigin, random, relax);
			if (offer != null) {
				offers.add(offer);
				added++;
				used.add(entry.id().toString());
				if (!relax) {
					pool.removeIf(e -> e.id().equals(entry.id()));
				}
			} else {
				skips++;
				if (skips >= relaxAfter) {
					relax = true;
				}
				if (!relax) {
					used.add(entry.id().toString());
					pool.removeIf(e -> e.id().equals(entry.id()));
				}
			}
		}

		// At most one realtime scroll
		double realtimeChance = Math.max(0.0, Math.min(1.0, config.realtimeScrollChance));
		if (realtimeChance > 0 && random.nextDouble() < realtimeChance && !pool.isEmpty()) {
			List<CatalogEntry> realtimePool = new ArrayList<>(StructureCatalog.eligibleForLevel(villagerLevel));
			CatalogEntry pick = pickWeighted(realtimePool, random);
			if (pick != null) {
				ItemStack scroll = new ItemStack(ModItems.REALTIME_SCROLL);
				scroll.set(ModComponents.SCROLL_DATA, ScrollData.realtime(pick.id()));
				scroll.set(DataComponents.CUSTOM_NAME, Component.translatable(
						"structuretravel.item.scroll_named",
						StructureNames.display(pick.id(), pick.displayNameOverride())
				));
				offers.add(TradePricing.offerForStructure(pick.id(), scroll, random));
			}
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

	private static MerchantOffer createAnchoredOffer(
			ServerLevel level,
			CatalogEntry entry,
			BlockPos searchOrigin,
			RandomSource random,
			boolean relax
	) {
		Optional<BlockPos> found = StructureLocator.findNearestExpanding(level, entry.id(), searchOrigin);
		if (found.isEmpty()) {
			return null;
		}
		boolean dedupe = ModConfigs.effects().dedupeSoldChunks && !relax;
		if (dedupe && SoldDestinationTracker.isSold(level.dimension(), found.get())) {
			return null;
		}

		ItemStack scroll = new ItemStack(ModItems.ANCHORED_SCROLL);
		GlobalPos anchor = GlobalPos.of(level.dimension(), searchOrigin);
		GlobalPos dest = GlobalPos.of(level.dimension(), found.get());
		scroll.set(ModComponents.SCROLL_DATA, ScrollData.anchored(entry.id(), anchor, Optional.of(dest)));
		ScrollAppearances.applyAnchoredModel(scroll, entry.dimension());
		if (ModConfigs.effects().dedupeSoldChunks) {
			SoldDestinationTracker.mark(level.dimension(), found.get());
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
