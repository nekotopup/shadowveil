package com.nekotopup.shadowveil.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowVeilState;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
	/**
	 * Shadow form: thick dark fog that closes in while sinking and opens up while rising.
	 */
	@Inject(method = "applyFog", at = @At("TAIL"))
	private static void shadowveil$shadowFog(
		Camera camera,
		BackgroundRenderer.FogType fogType,
		float viewDistance,
		boolean thickFog,
		float tickDelta,
		CallbackInfo ci
	) {
		ShadowPhase phase = ShadowClientState.phase;
		if (phase == ShadowPhase.NONE) {
			return;
		}
		switch (phase) {
			case ACTIVE -> {
				RenderSystem.setShaderFogStart(0.0F);
				RenderSystem.setShaderFogEnd(6.0F);
			}
			case ENTERING -> {
				float progress = ShadowClientState.progress(ShadowVeilState.ENTER_TICKS, tickDelta);
				RenderSystem.setShaderFogStart(MathHelper.lerp(progress, viewDistance * 0.5F, 0.0F));
				RenderSystem.setShaderFogEnd(MathHelper.lerp(progress, viewDistance, 6.0F));
			}
			case EXITING -> {
				float progress = ShadowClientState.progress(ShadowVeilState.EXIT_TICKS, tickDelta);
				RenderSystem.setShaderFogStart(MathHelper.lerp(progress, 0.0F, viewDistance * 0.5F));
				RenderSystem.setShaderFogEnd(MathHelper.lerp(progress, 6.0F, viewDistance));
			}
			default -> {
			}
		}
		RenderSystem.setShaderFogShape(FogShape.SPHERE);
	}

	/**
	 * Every fog color refresh (sky, terrain, clouds) becomes pure black while shadowed.
	 */
	@Inject(method = "applyFogColor", at = @At("HEAD"), cancellable = true)
	private static void shadowveil$blackFogColor(CallbackInfo ci) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			RenderSystem.setShaderFogColor(0.0F, 0.0F, 0.0F, 1.0F);
			ci.cancel();
		}
	}

	/**
	 * Forces a pitch black clear color (sky) while shadowed.
	 */
	@Inject(method = "render", at = @At("TAIL"))
	private static void shadowveil$blackSky(
		Camera camera,
		float tickDelta,
		ClientWorld world,
		int viewDistance,
		float skyDarkness,
		CallbackInfo ci
	) {
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
		}
	}
}
