package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
	/**
	 * While in the shadow form the player follows the shadow depth instead of walking around.
	 * Clearing the movement input keeps vanilla movement, jumping and elytra logic inert.
	 */
	@Inject(method = "tick", at = @At("TAIL"))
	private void shadowveil$clearInput(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			Input input = (Input) (Object) this;
			input.movementForward = 0.0F;
			input.movementSideways = 0.0F;
			input.jumping = false;
		}
	}
}
