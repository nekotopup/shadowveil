package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/**
 * Black vignette while shadowed plus the shadow stamina HUD.
 */
public final class ShadowHud {
	private static final int BAR_WIDTH = 120;
	private static final int BAR_HEIGHT = 6;

	private ShadowHud() {
	}

	public static void render(DrawContext context, MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		ShadowPhase phase = ShadowClientState.phase;
		TextRenderer textRenderer = client.textRenderer;
		int width = context.getScaledWindowWidth();
		int height = context.getScaledWindowHeight();

		if (phase != ShadowPhase.NONE) {
			// Light edge vignette only: the world stays clearly visible from above.
			float intensity = phase == ShadowPhase.ACTIVE ? 0.5F : 0.35F;
			int edge = (int) (intensity * 255.0F) << 24;
			int side = (int) (intensity * 140.0F) << 24;
			context.fillGradient(0, 0, width, 24, edge, 0);
			context.fillGradient(0, height - 24, width, height, 0, edge);
			context.fill(0, 0, 3, height, side);
			context.fill(width - 3, 0, width, height, side);
		}

		float stamina = ShadowClientState.stamina;
		if (phase != ShadowPhase.NONE || stamina < ShadowVeilState.MAX_STAMINA - 0.5F) {
			if (phase != ShadowPhase.NONE) {
				Text morphLabel = Text.translatable(ShadowClientState.getMorph(client).getTranslationKey());
				context.drawTextWithShadow(textRenderer, Text.translatable("shadowveil.hud.morph", morphLabel), 8, 6, 0xFFC9B8FF);
				String hint = Text.translatable("shadowveil.hud.hint").getString();
				context.drawTextWithShadow(textRenderer, hint, width - textRenderer.getWidth(hint) - 8, 6, 0x99FFFFFF);
			}
			int barX = 8;
			int barY = 20;
			context.fill(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, 0x88000000);
			int filled = MathHelper.ceil(stamina / ShadowVeilState.MAX_STAMINA * (float) BAR_WIDTH);
			int color = stamina < ShadowVeilState.DIVE_COST ? 0xFFFF5555 : 0xFF9A5BFF;
			if (filled > 0) {
				context.fill(barX, barY, barX + filled, barY + BAR_HEIGHT, color);
			}
			context.drawBorder(barX - 1, barY - 1, BAR_WIDTH + 2, BAR_HEIGHT + 2, 0x66220044);
			context.drawTextWithShadow(textRenderer, Text.translatable("shadowveil.hud.stamina", (int) stamina), barX, barY + BAR_HEIGHT + 3, 0xFFC8B6FF);
		}

		if (phase == ShadowPhase.ACTIVE && stamina < ShadowVeilState.DIVE_COST && (player.age / 10) % 2 == 0) {
			String low = Text.translatable("shadowveil.hud.low_stamina").getString();
			context.drawTextWithShadow(textRenderer, low, width / 2 - textRenderer.getWidth(low) / 2, height / 2 + 22, 0xFFFF5555);
		}
	}
}
