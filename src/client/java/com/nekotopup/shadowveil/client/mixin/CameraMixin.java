package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
	/**
	 * Third person while shadowed: the body is inside the ground, so the vanilla camera collision
	 * would immediately shove the camera into the player's head. Skip that clipping so the
	 * shadow morph can be seen from outside.
	 */
	@Inject(method = "clipToSpace(F)F", at = @At("HEAD"), cancellable = true)
	private void shadowveil$noClipCamera(float desiredDistance, CallbackInfoReturnable<Float> cir) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			cir.setReturnValue(desiredDistance);
		}
	}
}
