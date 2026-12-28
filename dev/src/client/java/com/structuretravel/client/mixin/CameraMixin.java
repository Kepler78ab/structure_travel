package com.structuretravel.client.mixin;

import com.structuretravel.client.ScrollChargeFov;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/*
 * 2026-12-28 cursor edit: 卷轴蓄力时按进度拉大 FOV
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void structuretravel$chargeFov(float partialTick, CallbackInfoReturnable<Float> cir) {
		float original = cir.getReturnValue();
		float modified = ScrollChargeFov.modifyFov(original);
		if (modified != original) {
			cir.setReturnValue(modified);
		}
	}
}
