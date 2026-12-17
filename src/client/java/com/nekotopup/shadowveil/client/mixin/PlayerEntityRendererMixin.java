package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.MorphType;
import com.nekotopup.shadowveil.ShadowVeilState;
import com.nekotopup.shadowveil.client.ShadowMorphRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
	/**
	 * While the player is in the shadow form (pixels: entering, active, exiting) the vanilla
	 * player model is replaced with the current shadow morph. The player entity itself is marked
	 * invisible on the server, so the shadow is only ever seen through this renderer.
	 */
	@Inject(
		method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void shadowveil$renderMorph(
		AbstractClientPlayerEntity player,
		float bodyYaw,
		float tickDelta,
		MatrixStack matrices,
		VertexConsumerProvider vertexConsumers,
		int light,
		CallbackInfo ci
	) {
		if (!ShadowVeilState.isShadowed(player)) {
			return;
		}
		MorphType morph = ShadowVeilState.getMorph(player);
		ci.cancel();
		ShadowMorphRenderer.render(MinecraftClient.getInstance(), player, morph, tickDelta, matrices, vertexConsumers);
	}
}
