package com.nekotopup.shadowveil.client.screen;

import com.nekotopup.shadowveil.ShadowSkills;
import com.nekotopup.shadowveil.client.ShadowClientState;
import com.nekotopup.shadowveil.net.ShadowSkillActionC2SPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Shadow skill tree screen: three upgradeable skills, click a card to spend one shadow essence
 * point, or press Reset to refund every point.
 */
public final class ShadowSkillScreen extends Screen {
	private static final int CARD_WIDTH = 150;
	private static final int CARD_HEIGHT = 86;
	private static final int CARD_GAP = 12;

	private int cardY;
	private int resetX;
	private int resetY;
	private int resetWidth;
	private int resetHeight;

	public ShadowSkillScreen() {
		super(Text.translatable("shadowveil.screen.skills.title"));
	}

	@Override
	protected void init() {
		int totalWidth = ShadowSkills.SKILL_COUNT * CARD_WIDTH + (ShadowSkills.SKILL_COUNT - 1) * CARD_GAP;
		this.cardY = this.height / 2 - CARD_HEIGHT / 2 + 8;
		this.resetWidth = 120;
		this.resetHeight = 18;
		this.resetX = (this.width - this.resetWidth) / 2;
		this.resetY = this.cardY + CARD_HEIGHT + 14;
	}

	private int cardX(int index) {
		int totalWidth = ShadowSkills.SKILL_COUNT * CARD_WIDTH + (ShadowSkills.SKILL_COUNT - 1) * CARD_GAP;
		int startX = (this.width - totalWidth) / 2;
		return startX + index * (CARD_WIDTH + CARD_GAP);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 24, 0xFFD9C2FF);
		context.drawCenteredTextWithShadow(
			this.textRenderer,
			Text.translatable("shadowveil.screen.skills.essence", (int) ShadowClientState.essence),
			this.width / 2,
			40,
			0xFFB388FF
		);
		context.drawCenteredTextWithShadow(
			this.textRenderer,
			Text.translatable("shadowveil.screen.skills.hint"),
			this.width / 2,
			54,
			0xFF8A7A9E
		);

		for (int skill = 0; skill < ShadowSkills.SKILL_COUNT; skill++) {
			this.renderCard(context, skill, mouseX, mouseY);
		}

		boolean canReset = canReset();
		int resetColor = canReset ? 0xFFB07CFF : 0xFF4A3F5A;
		context.fill(this.resetX, this.resetY, this.resetX + this.resetWidth, this.resetY + this.resetHeight, 0xCC140B22);
		context.drawBorder(this.resetX, this.resetY, this.resetWidth, this.resetHeight, resetColor);
		context.drawCenteredTextWithShadow(
			this.textRenderer,
			Text.translatable("shadowveil.screen.skills.reset"),
			this.resetX + this.resetWidth / 2,
			this.resetY + 5,
			canReset ? 0xFFE6D5FF : 0xFF7A6E8A
		);
	}

	private void renderCard(DrawContext context, int skill, int mouseX, int mouseY) {
		int x = this.cardX(skill);
		int y = this.cardY;
		int level = ShadowClientState.getSkillLevel(this.client, skill);
		boolean hovered = mouseX >= x && mouseX <= x + CARD_WIDTH && mouseY >= y && mouseY <= y + CARD_HEIGHT;
		boolean canUpgrade = level < ShadowSkills.MAX_LEVEL && ShadowClientState.essence >= 1.0F;
		int border = hovered && canUpgrade ? 0xFFE0C4FF : 0xFF6E3FB8;

		context.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, hovered ? 0xE01A0F2E : 0xD0120A22);
		context.drawBorder(x, y, CARD_WIDTH, CARD_HEIGHT, border);

		Formatting formatting = switch (skill) {
			case ShadowSkills.VITALITY -> Formatting.LIGHT_PURPLE;
			case ShadowSkills.SWIFTNESS -> Formatting.AQUA;
			default -> Formatting.DARK_PURPLE;
		};
		context.drawCenteredTextWithShadow(
			this.textRenderer,
			Text.translatable(ShadowSkills.getTranslationKey(skill)).formatted(formatting),
			x + CARD_WIDTH / 2,
			y + 8,
			0xFFFFFFFF
		);
		for (int i = 0; i < 2; i++) {
			Text line = Text.translatable(ShadowSkills.getDescriptionKey(skill) + "." + i);
			context.drawCenteredTextWithShadow(this.textRenderer, line, x + CARD_WIDTH / 2, y + 22 + i * 11, 0xFFB9A8D0);
		}

		// Level pips
		int pipSize = 16;
		int pipGap = 6;
		int pipsWidth = ShadowSkills.MAX_LEVEL * pipSize + (ShadowSkills.MAX_LEVEL - 1) * pipGap;
		int pipsX = x + (CARD_WIDTH - pipsWidth) / 2;
		int pipsY = y + 50;
		for (int pip = 0; pip < ShadowSkills.MAX_LEVEL; pip++) {
			int px = pipsX + pip * (pipSize + pipGap);
			context.fill(px, pipsY, px + pipSize, pipsY + 8, pip < level ? 0xFFB07CFF : 0xFF2A1B44);
			context.drawBorder(px - 1, pipsY - 1, pipSize + 2, 10, 0xFF6E3FB8);
		}

		Text action = level >= ShadowSkills.MAX_LEVEL
			? Text.translatable("shadowveil.screen.skills.maxed")
			: Text.translatable("shadowveil.screen.skills.upgrade_cost", ShadowSkills.getLevelTranslationKey(level + 1));
		context.drawCenteredTextWithShadow(
			this.textRenderer,
			action,
			x + CARD_WIDTH / 2,
			y + CARD_HEIGHT - 16,
			level >= ShadowSkills.MAX_LEVEL ? 0xFFB07CFF : (canUpgrade ? 0xFFE6D5FF : 0xFF8A7A9E)
		);
	}

	private boolean canReset() {
		for (int skill = 0; skill < ShadowSkills.SKILL_COUNT; skill++) {
			if (ShadowClientState.getSkillLevel(this.client, skill) > 0) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			for (int skill = 0; skill < ShadowSkills.SKILL_COUNT; skill++) {
				int x = this.cardX(skill);
				int y = this.cardY;
				if (mouseX >= x && mouseX <= x + CARD_WIDTH && mouseY >= y && mouseY <= y + CARD_HEIGHT) {
					if (ClientPlayNetworking.canSend(ShadowSkillActionC2SPayload.ID)) {
						ClientPlayNetworking.send(new ShadowSkillActionC2SPayload(ShadowSkillActionC2SPayload.ACTION_UPGRADE, skill));
					}
					this.client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0F));
					return true;
				}
			}
			if (mouseX >= this.resetX && mouseX <= this.resetX + this.resetWidth
				&& mouseY >= this.resetY && mouseY <= this.resetY + this.resetHeight) {
				if (ClientPlayNetworking.canSend(ShadowSkillActionC2SPayload.ID)) {
					ClientPlayNetworking.send(new ShadowSkillActionC2SPayload(ShadowSkillActionC2SPayload.ACTION_RESET, 0));
				}
				this.client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0F));
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
