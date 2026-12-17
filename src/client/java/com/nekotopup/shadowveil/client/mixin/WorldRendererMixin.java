package com.nekotopup.shadowveil.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
	@Unique
	private final float[] shadowveil$savedFogColor = new float[4];
	@Unique
	private float shadowveil$savedFogStart;
	@Unique
	private float shadowveil$savedFogEnd;
	@Unique
	private FogShape shadowveil$savedFogShape;
	@Unique
	private boolean shadowveil$hasFogSnapshot;

	/**
	 * While shadowed the fog color is forced to pure black for this frame only. The previous
	 * values are restored at the end of {@code WorldRenderer.render} so other render passes and
	 * players are not affected.
	 */
	@Inject(
		method = "render(Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/GameRenderer;Lnet/minecraft/client/render/LightmapTextureManager;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
		at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/client/render/BackgroundRenderer;applyFogColor()V")
	)
	private void shadowveil$darkenFogColor(
		RenderTickCounter tickCounter,
		boolean renderBlockOutline,
		Camera camera,
		GameRenderer gameRenderer,
		LightmapTextureManager lightmapTextureManager,
		Matrix4f matrix4f,
		Matrix4f projectionMatrix,
		CallbackInfo ci
	) {
		System.arraycopy(RenderSystem.getShaderFogColor(), 0, this.shadowveil$savedFogColor, 0, 4);
		this.shadowveil$savedFogStart = RenderSystem.getShaderFogStart();
		this.shadowveil$savedFogEnd = RenderSystem.getShaderFogEnd();
		this.shadowveil$savedFogShape = RenderSystem.getShaderFogShape();
		this.shadowveil$hasFogSnapshot = true;
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			RenderSystem.setShaderFogColor(0.0F, 0.0F, 0.0F, 1.0F);
		}
	}

	@Inject(
		method = "render(Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/GameRenderer;Lnet/minecraft/client/render/LightmapTextureManager;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
		at = @At("RETURN")
	)
	private void shadowveil$restoreFog(
		RenderTickCounter tickCounter,
		boolean renderBlockOutline,
		Camera camera,
		GameRenderer gameRenderer,
		LightmapTextureManager lightmapTextureManager,
		Matrix4f matrix4f,
		Matrix4f projectionMatrix,
		CallbackInfo ci
	) {
		if (!this.shadowveil$hasFogSnapshot) {
			return;
		}
		this.shadowveil$hasFogSnapshot = false;
		RenderSystem.setShaderFogColor(
			this.shadowveil$savedFogColor[0],
			this.shadowveil$savedFogColor[1],
			this.shadowveil$savedFogColor[2],
			this.shadowveil$savedFogColor[3]
		);
		RenderSystem.setShaderFogStart(this.shadowveil$savedFogStart);
		RenderSystem.setShaderFogEnd(this.shadowveil$savedFogEnd);
		RenderSystem.setShaderFogShape(this.shadowveil$savedFogShape);
	}
}
