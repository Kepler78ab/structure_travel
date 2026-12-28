package com.structuretravel.client;

import com.structuretravel.item.StructureScrollItem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/*
 * 2026-12-28 cursor edit: 蓄力进度 0~1，用于 FOV 插值（客户端）
 */
public final class ScrollChargeFov {
	/** 蓄满时 FOV 相对放大比例（1.4 = 更广角，传送门拉扯感） */
	public static final float MAX_FOV_FACTOR = 1.45F;

	private ScrollChargeFov() {
	}

	public static float chargeProgress() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !mc.player.isUsingItem()) {
			return 0.0F;
		}
		ItemStack stack = mc.player.getUseItem();
		if (!(stack.getItem() instanceof StructureScrollItem)) {
			return 0.0F;
		}
		int remaining = mc.player.getUseItemRemainingTicks();
		int total = stack.getUseDuration(mc.player);
		if (total <= 0) {
			return 0.0F;
		}
		float progress = 1.0F - (remaining / (float) total);
		return Mth.clamp(progress, 0.0F, 1.0F);
	}

	public static float modifyFov(float fov) {
		float progress = chargeProgress();
		if (progress <= 0.0F) {
			return fov;
		}
		// 二次缓入：后半段拉扯更明显
		float eased = progress * progress;
		return fov * (1.0F + eased * (MAX_FOV_FACTOR - 1.0F));
	}
}
