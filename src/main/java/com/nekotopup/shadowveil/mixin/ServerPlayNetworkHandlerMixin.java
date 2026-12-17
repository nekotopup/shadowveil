package com.nekotopup.shadowveil.mixin;

import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
	@Shadow
	public ServerPlayerEntity player;

	/**
	 * {@code PlayerEntity.tick()} resets {@code noClip} to {@code isSpectator()} every tick, and
	 * {@code onPlayerMove} rejects movement that does not match block collisions unless the player
	 * is {@code noClip}. Re-assert it right before the movement packet is handled so a shadow
	 * player is never rubber-banded back to the surface.
	 */
	@Inject(method = "onPlayerMove", at = @At("HEAD"))
	private void shadowveil$allowShadowMovement(PlayerMoveC2SPacket packet, CallbackInfo ci) {
		if (ShadowVeilState.isShadowed(this.player)) {
			this.player.noClip = true;
		}
	}
}
