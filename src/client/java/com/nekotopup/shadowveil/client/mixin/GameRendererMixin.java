package com.nekotopup.shadowveil.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	/**
	 * Slightly narrower FOV while inside the shadows, smoothly blended during transitions.
	 */
	@ModifyReturnValue(method = "getFov(Lnet/minecraft/client/render/Camera;FZ)D", at = @At("RETURN"))
	private double shadowveil$shadowFov(double original, Camera camera, float tickDelta, boolean useFovSetting) {
		if (ShadowClientState.phase == ShadowPhase.NONE) {
			return original;
		}
		return original * ShadowClientState.getFovMultiplier(tickDelta);
	}

	/**
	 * The shadow has no first person hand.
	 */
	@Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
	private void shadowveil$hideHand(Camera camera, float tickDelta, Matrix4f matrix4f, CallbackInfo ci) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			ci.cancel();
		}
	}
}
