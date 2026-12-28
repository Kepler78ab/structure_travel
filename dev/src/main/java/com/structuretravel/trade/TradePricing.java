package com.structuretravel.trade;

import com.structuretravel.config.EffectsConfig;
import com.structuretravel.config.ModConfigs;
import com.structuretravel.config.StructureRule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/*
 * 2026-12-28 cursor edit: 注册价优先（StructureRule），否则末影之眼 + 贵金属/装备池
 */
public final class TradePricing {
	private TradePricing() {
	}

	public static MerchantOffer offerForStructure(Identifier structureId, ItemStack result, RandomSource random) {
		StructureRule rule = ModConfigs.rule(structureId.toString());
		if (rule != null && (rule.consumables != null || rule.emeralds != null || rule.extra != null)) {
			return registeredOffer(rule, result, random);
		}
		return defaultOffer(result, random);
	}

	public static MerchantOffer gamblerOffer(ItemStack result) {
		return new MerchantOffer(
				new ItemCost(Items.EMERALD, Math.max(1, ModConfigs.effects().gamblerEmeraldCost)),
				Optional.empty(),
				result,
				4,
				5,
				0.05F
		);
	}

	public static MerchantOffer catalogOffer(ItemStack result) {
		return new MerchantOffer(
				new ItemCost(Items.EMERALD, Math.max(1, ModConfigs.effects().catalogBookCostEmeralds)),
				Optional.empty(),
				result,
				8,
				5,
				0.05F
		);
	}

	private static MerchantOffer registeredOffer(StructureRule rule, ItemStack result, RandomSource random) {
		List<ItemStack> costs = new ArrayList<>();
		if (rule.consumables != null) {
			for (EffectsConfig.ItemCount c : rule.consumables) {
				itemStack(c.id, c.count).ifPresent(costs::add);
			}
		}
		if (rule.emeralds != null && rule.emeralds > 0) {
			costs.add(new ItemStack(Items.EMERALD, rule.emeralds));
		}
		if (rule.extra != null) {
			for (EffectsConfig.ItemCount c : rule.extra) {
				itemStack(c.id, c.count).ifPresent(costs::add);
			}
		}
		if (costs.isEmpty()) {
			return defaultOffer(result, random);
		}
		return fromCosts(costs, result);
	}

	private static MerchantOffer defaultOffer(ItemStack result, RandomSource random) {
		EffectsConfig config = ModConfigs.effects();
		List<ItemStack> costs = new ArrayList<>();
		for (EffectsConfig.ItemCount c : config.defaultConsumables) {
			itemStack(c.id, c.count).ifPresent(costs::add);
		}
		if (costs.isEmpty()) {
			costs.add(new ItemStack(Items.ENDER_EYE, 1));
		}

		EffectsConfig.PreciousPool pool = config.preciousPool;
		int n = pool.countMin;
		if (pool.countMax > pool.countMin) {
			n += random.nextInt(pool.countMax - pool.countMin + 1);
		}
		for (int i = 0; i < Math.max(1, n); i++) {
			boolean gear = random.nextDouble() < pool.gearWeight && !pool.gear.isEmpty();
			List<String> source = gear ? pool.gear : pool.materials;
			if (source.isEmpty()) {
				source = pool.materials.isEmpty() ? List.of("minecraft:emerald") : pool.materials;
			}
			String id = source.get(random.nextInt(source.size()));
			itemStack(id, 1).ifPresent(costs::add);
		}
		return fromCosts(costs, result);
	}

	private static MerchantOffer fromCosts(List<ItemStack> costs, ItemStack result) {
		ItemCost a = toCost(costs.get(0));
		Optional<ItemCost> b = costs.size() > 1 ? Optional.of(toCost(mergeSame(costs.subList(1, costs.size())))) : Optional.empty();
		return new MerchantOffer(a, b, result, 3, 10, 0.05F);
	}

	private static ItemStack mergeSame(List<ItemStack> stacks) {
		ItemStack first = stacks.get(0).copy();
		for (int i = 1; i < stacks.size(); i++) {
			ItemStack next = stacks.get(i);
			if (ItemStack.isSameItemSameComponents(first, next)) {
				first.grow(next.getCount());
			} else {
				first = new ItemStack(Items.EMERALD, Math.max(1, first.getCount() + next.getCount()));
			}
		}
		return first;
	}

	private static ItemCost toCost(ItemStack stack) {
		return new ItemCost(stack.typeHolder(), stack.getCount(), net.minecraft.core.component.DataComponentExactPredicate.EMPTY);
	}

	private static Optional<ItemStack> itemStack(String id, int count) {
		Identifier identifier = Identifier.tryParse(id);
		if (identifier == null) {
			return Optional.empty();
		}
		Item item = BuiltInRegistries.ITEM.getValue(identifier);
		if (item == null || item == Items.AIR) {
			return Optional.empty();
		}
		return Optional.of(new ItemStack(item, Math.max(1, count)));
	}
}
