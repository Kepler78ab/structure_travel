package com.structuretravel.clientbridge;

import net.minecraft.world.entity.player.Player;

import java.util.function.Consumer;

/*
 * 2026-12-28 cursor edit: main↔client bridge for stoppable charge sounds (no client refs in main)
 */
public final class ScrollChargeSoundBridge {
	public static Consumer<Player> startCharge = player -> {
	};
	public static Runnable stopCharge = () -> {
	};

	private ScrollChargeSoundBridge() {
	}
}
