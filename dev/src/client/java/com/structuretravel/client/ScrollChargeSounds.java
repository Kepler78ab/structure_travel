package com.structuretravel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

/*
 * 2026-12-28 cursor edit: client-only charge portal trigger; stoppable on release
 */
public final class ScrollChargeSounds {
	private static SoundInstance activeTrigger;

	private ScrollChargeSounds() {
	}

	public static void startCharge(Player player) {
		stopCharge();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != player) {
			return;
		}
		// Factory takes SoundEvent in current mappings
		activeTrigger = SimpleSoundInstance.forUI(SoundEvents.PORTAL_TRIGGER, 1.0F, 0.7F);
		mc.getSoundManager().play(activeTrigger);
	}

	public static void stopCharge() {
		if (activeTrigger != null) {
			Minecraft.getInstance().getSoundManager().stop(activeTrigger);
			activeTrigger = null;
		}
	}
}
