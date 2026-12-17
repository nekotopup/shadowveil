package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.client.ShadowHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
	/**
	 * Drawn before the vanilla HUD so the black vignette covers the world and the HUD stays readable on top.
	 */
	@Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("HEAD"))
	private void shadowveil$drawShadowHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
		ShadowHud.render(context, MinecraftClient.getInstance());
	}
}
