package com.structuretravel.client;

import com.structuretravel.clientbridge.ScrollChargeSoundBridge;
import net.fabricmc.api.ClientModInitializer;

/*
 * 2026-12-28 cursor edit: client entry; FOV mixin; charge sound bridge
 */
public class StructureTravelClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ScrollChargeSoundBridge.startCharge = ScrollChargeSounds::startCharge;
		ScrollChargeSoundBridge.stopCharge = ScrollChargeSounds::stopCharge;
	}
}
