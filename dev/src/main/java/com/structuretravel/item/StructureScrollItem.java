package com.structuretravel.item;

import com.structuretravel.ModComponents;
import com.structuretravel.clientbridge.ScrollChargeSoundBridge;
import com.structuretravel.config.ModConfigs;
import com.structuretravel.locate.SafeLanding;
import com.structuretravel.locate.StructureLocator;
import com.structuretravel.scroll.ScrollData;
import com.structuretravel.scroll.ScrollKind;
import com.structuretravel.structure.CatalogEntry;
import com.structuretravel.structure.DimensionHelper;
import com.structuretravel.structure.StructureCatalog;
import com.structuretravel.structure.StructureDimension;
import com.structuretravel.structure.StructureNames;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/*
 * 2026-12-28 cursor edit: 0.3 realtime fail budget + fire destroy; charge sound bridge
 */
public class StructureScrollItem extends Item {
	private static final int USE_TICKS = 32;

	public StructureScrollItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		player.startUsingItem(hand);
		if (level.isClientSide()) {
			ScrollChargeSoundBridge.startCharge.accept(player);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		if (level.isClientSide()) {
			ScrollChargeSoundBridge.stopCharge.run();
		}
		return false;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_TICKS;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BOW;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
		if (level.isClientSide()) {
			return;
		}
		int used = USE_TICKS - remainingUseDuration;
		if (used % 8 == 0) {
			level.playSound(null, entity.blockPosition(), SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 0.45F, 0.9F + level.getRandom().nextFloat() * 0.2F);
		}
		if (level instanceof ServerLevel serverLevel && used % 2 == 0) {
			serverLevel.sendParticles(
					ParticleTypes.PORTAL,
					entity.getX(),
					entity.getY() + 1.0,
					entity.getZ(),
					4,
					0.35,
					0.55,
					0.35,
					0.2
			);
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (level.isClientSide()) {
			ScrollChargeSoundBridge.stopCharge.run();
		}
		if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) {
			return stack;
		}

		ScrollData data = stack.get(ModComponents.SCROLL_DATA);
		if (data == null) {
			player.sendOverlayMessage(Component.translatable("structuretravel.message.invalid_scroll"));
			return stack;
		}

		LocateResult located = locateForUse(data, player, serverLevel);
		if (located.structureId().isEmpty()) {
			player.sendOverlayMessage(Component.translatable("structuretravel.message.no_structure"));
			return stack;
		}
		if (located.destination().isEmpty()) {
			player.sendOverlayMessage(Component.translatable("structuretravel.message.locate_failed"));
			if (data.kind() == ScrollKind.REALTIME) {
				return onRealtimeLocateFailed(stack, player, data);
			}
			return stack;
		}

		ServerLevel targetLevel = located.level();
		if (!SafeLanding.teleport(player, targetLevel, located.destination().get())) {
			player.sendOverlayMessage(Component.translatable("structuretravel.message.unsafe_landing"));
			playGoneSound(player);
			stack.shrink(1);
			return stack;
		}

		targetLevel.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.9F, 1.0F);
		targetLevel.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
		targetLevel.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 48, 0.6, 0.8, 0.6, 0.35);
		applyArrivalProtection(player);

		stack.shrink(1);
		return stack;
	}

	private static ItemStack onRealtimeLocateFailed(ItemStack stack, ServerPlayer player, ScrollData data) {
		int maxFails = Math.max(1, ModConfigs.effects().realtimeMaxFails);
		int fails = data.realtimeFails() + 1;
		if (fails >= maxFails) {
			player.sendOverlayMessage(Component.translatable("structuretravel.message.realtime_exhausted"));
			playGoneSound(player);
			stack.shrink(1);
			return stack;
		}
		stack.set(ModComponents.SCROLL_DATA, data.withRealtimeFails(fails));
		player.sendOverlayMessage(Component.translatable(
				"structuretravel.message.realtime_fails_left",
				maxFails - fails
		));
		return stack;
	}

	private static void playGoneSound(ServerPlayer player) {
		player.level().playSound(
				null,
				player.blockPosition(),
				SoundEvents.FIRE_EXTINGUISH,
				SoundSource.PLAYERS,
				1.0F,
				0.8F + player.getRandom().nextFloat() * 0.2F
		);
	}

	private static void applyArrivalProtection(ServerPlayer player) {
		var cfg = ModConfigs.effects();
		int protectTicks = Math.max(20, cfg.postTeleportProtectionTicks);
		int resistAmp = Math.max(0, Math.min(4, cfg.postTeleportResistanceAmplifier));
		int darknessTicks = Math.max(0, cfg.postTeleportDarknessTicks);
		int nauseaTicks = Math.max(0, cfg.postTeleportNauseaTicks);

		if (darknessTicks > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, darknessTicks, 0, false, false, true));
		}
		if (nauseaTicks > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, nauseaTicks, 0, false, false, true));
		}
		if (cfg.postTeleportUseBlindness) {
			int blindTicks = Math.max(1, Math.min(protectTicks, cfg.postTeleportBlindnessTicks));
			player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blindTicks, 0, false, false, true));
		}

		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, protectTicks, 0, false, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, protectTicks, resistAmp, false, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, protectTicks, 0, false, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, protectTicks, 0, false, false, true));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		ScrollData data = stack.get(ModComponents.SCROLL_DATA);
		if (data == null) {
			return;
		}
		tooltip.accept(Component.translatable("structuretravel.tooltip.kind." + data.kind().getSerializedName()));
		data.structureId().ifPresent(id -> {
			String override = StructureCatalog.find(id).map(CatalogEntry::displayNameOverride).orElse(null);
			tooltip.accept(Component.translatable("structuretravel.tooltip.target", StructureNames.display(id, override)));
		});
		if (data.kind() == ScrollKind.REALTIME) {
			int maxFails = Math.max(1, ModConfigs.effects().realtimeMaxFails);
			int left = Math.max(0, maxFails - data.realtimeFails());
			tooltip.accept(Component.translatable("structuretravel.tooltip.realtime_fails_left", left, maxFails));
		}
		data.destination().ifPresent(pos -> tooltip.accept(Component.translatable(
				"structuretravel.tooltip.destination",
				pos.pos().getX(),
				pos.pos().getY(),
				pos.pos().getZ()
		)));
		data.anchor().ifPresent(pos -> tooltip.accept(Component.translatable(
				"structuretravel.tooltip.anchor",
				pos.pos().getX(),
				pos.pos().getZ()
		)));
	}

	private static final int GAMBLER_ATTEMPTS = 12;

	private record LocateResult(Optional<Identifier> structureId, Optional<BlockPos> destination, ServerLevel level) {
	}

	private static LocateResult locateForUse(ScrollData data, ServerPlayer player, ServerLevel playerLevel) {
		ServerLevel searchLevel = resolveTargetLevel(data, playerLevel);
		BlockPos origin = switch (data.kind()) {
			case ANCHORED -> data.anchor().map(GlobalPos::pos).orElse(player.blockPosition());
			case REALTIME, GAMBLER -> player.blockPosition();
		};

		if (data.kind() != ScrollKind.GAMBLER) {
			Optional<Identifier> structureId = data.structureId();
			if (structureId.isEmpty()) {
				return new LocateResult(Optional.empty(), Optional.empty(), searchLevel);
			}
			if (data.destination().isPresent()) {
				ServerLevel destLevel = playerLevel.getServer().getLevel(data.destination().get().dimension());
				ServerLevel useLevel = destLevel != null ? destLevel : searchLevel;
				return new LocateResult(structureId, Optional.of(data.destination().get().pos()), useLevel);
			}
			return new LocateResult(structureId, StructureLocator.findNearest(searchLevel, structureId.get(), origin), searchLevel);
		}

		StructureDimension dim = DimensionHelper.fromLevel(playerLevel.dimension());
		List<CatalogEntry> pool = new java.util.ArrayList<>(StructureCatalog.byDimension(dim));
		if (pool.isEmpty()) {
			pool.addAll(StructureCatalog.all());
		}
		if (pool.isEmpty()) {
			return new LocateResult(Optional.empty(), Optional.empty(), playerLevel);
		}

		var random = playerLevel.getRandom();
		for (int i = 0; i < GAMBLER_ATTEMPTS; i++) {
			CatalogEntry pick = pool.get(random.nextInt(pool.size()));
			ServerLevel tryLevel = levelForDimension(playerLevel, pick.dimension());
			Optional<BlockPos> found = StructureLocator.findNearest(tryLevel, pick.id(), origin);
			if (found.isPresent()) {
				return new LocateResult(Optional.of(pick.id()), found, tryLevel);
			}
		}
		return new LocateResult(Optional.of(pool.get(random.nextInt(pool.size())).id()), Optional.empty(), playerLevel);
	}

	private static ServerLevel levelForDimension(ServerLevel playerLevel, StructureDimension dimension) {
		ResourceKey<Level> key = switch (dimension) {
			case NETHER -> Level.NETHER;
			case END -> Level.END;
			case OVERWORLD, UNKNOWN -> Level.OVERWORLD;
		};
		ServerLevel level = playerLevel.getServer().getLevel(key);
		return level != null ? level : playerLevel;
	}

	private static ServerLevel resolveTargetLevel(ScrollData data, ServerLevel fallback) {
		if (data.destination().isPresent()) {
			ServerLevel level = fallback.getServer().getLevel(data.destination().get().dimension());
			return level != null ? level : fallback;
		}
		if (data.anchor().isPresent()) {
			ServerLevel level = fallback.getServer().getLevel(data.anchor().get().dimension());
			return level != null ? level : fallback;
		}
		return fallback;
	}
}
