package com.nekotopup.shadowveil.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
	@Shadow
	private static float red;
	@Shadow
	private static float green;
	@Shadow
	private static float blue;

	/**
	 * Shadow form: the normal fog stays at its regular distance (vision stays normal), the fog
	 * color is only blended toward a dark purple-black so the black mist is visible from above.
	 */
	@Inject(method = "applyFogColor", at = @At("HEAD"), cancellable = true)
	private static void shadowveil$darkFogColor(CallbackInfo ci) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			float blend = ShadowClientState.phase == ShadowPhase.ACTIVE ? 0.7F : 0.45F;
			RenderSystem.setShaderFogColor(
				MathHelper.lerp(blend, red, 0.02F),
				MathHelper.lerp(blend, green, 0.01F),
				MathHelper.lerp(blend, blue, 0.04F),
				1.0F
			);
			ci.cancel();
		}
	}
}
