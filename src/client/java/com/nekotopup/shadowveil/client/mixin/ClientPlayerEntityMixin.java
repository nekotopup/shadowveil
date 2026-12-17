package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
	/**
	 * {@code PlayerEntity.tick()} resets {@code noClip} every tick. Re-enable it before the
	 * client movement pass so {@code pushOutOfBlocks} does not shove the shadow out of the ground.
	 */
	@Inject(method = "tickMovement", at = @At("HEAD"))
	private void shadowveil$noClip(CallbackInfo ci) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			((ClientPlayerEntity) (Object) this).noClip = true;
		}
	}
}
