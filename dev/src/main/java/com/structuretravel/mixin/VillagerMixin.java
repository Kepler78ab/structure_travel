package com.structuretravel.mixin;

import com.structuretravel.trade.CartographerTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
 * 2026-12-28 cursor edit: 原版 updateTrades 后注入结构卷轴/图鉴交易（26.x 无 TradeOfferHelper）
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
	@Inject(method = "updateTrades", at = @At("RETURN"))
	private void structuretravel$injectCartographerTrades(ServerLevel level, CallbackInfo ci) {
		CartographerTrades.inject((Villager) (Object) this, level);
	}
}
