package dev.naiijea.losermenu.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive frosted-glass button supporting airy navigation tabs, segmented switchers,
 * monochrome pill CTAs with hover glow/lift, and minimal icon-style quit actions.
 */
public class GlassButtonWidget extends PressableWidget {
	public enum Variant {
		NAV_TAB,
		SEGMENT,
		PRIMARY,
		DANGER_COMPACT
	}

	private final Variant variant;
	private final Runnable onPressAction;
	private @Nullable String trailingHint;
	private boolean selected;
	private float hoverProgress;

	public GlassButtonWidget(
		int x,
		int y,
		int width,
		int height,
		Text label,
		Variant variant,
		boolean selected,
		@Nullable String trailingHint,
		Runnable onPressAction
	) {
		super(x, y, width, height, label);
		this.variant = variant;
		this.selected = selected;
		this.trailingHint = trailingHint;
		this.onPressAction = onPressAction;
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public boolean isSelectedTab() {
		return this.selected;
	}

	public void setTrailingHint(@Nullable String trailingHint) {
		this.trailingHint = trailingHint;
	}

	@Override
	public void onPress(AbstractInput input) {
		this.onPressAction.run();
	}

	@Override
	protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		boolean active = this.isHovered() || this.isFocused();
		float step = Math.max(0.06f, Math.min(0.45f, deltaTicks * 0.35f));
		if (active) {
			this.hoverProgress = Math.min(1.0f, this.hoverProgress + step);
		} else {
			this.hoverProgress = Math.max(0.0f, this.hoverProgress - step);
		}

		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;

		switch (this.variant) {
			case NAV_TAB -> drawNavTab(context, textRenderer, x, y, width, height);
			case SEGMENT -> drawSegment(context, textRenderer, x, y, width, height);
			case PRIMARY -> drawPrimary(context, textRenderer, x, y, width, height);
			case DANGER_COMPACT -> drawDangerCompact(context, textRenderer, x, y, width, height);
		}
	}

	private void drawNavTab(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(6, height / 2);
		int bgColor = BentoTheme.lerpColor(0x00161C28, BentoTheme.GLASS_CONTROL_HOVER, this.hoverProgress);
		if ((bgColor >>> 24) > 0) {
			BentoTheme.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (this.isFocused()) {
			BentoTheme.drawRoundedBorder(context, x - 1, y - 1, width + 2, height + 2, radius + 1, BentoTheme.BORDER_FOCUS);
		}

		int textIdle = this.selected ? BentoTheme.TEXT_PRIMARY : BentoTheme.TEXT_MUTED;
		int textColor = BentoTheme.lerpColor(textIdle, BentoTheme.TEXT_HOVER, this.hoverProgress);
		int textWidth = textRenderer.getWidth(this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		context.drawText(textRenderer, this.getMessage(), textX, textY, textColor, false);

		if (this.selected) {
			int barWidth = Math.max(10, Math.min(width - 14, textWidth - 2));
			int barX = x + (width - barWidth) / 2;
			int barY = y + height - 2;
			context.fill(barX, barY, barX + barWidth, barY + 1, BentoTheme.NAV_INDICATOR);
		}
	}

	private void drawSegment(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(6, height / 2);
		int idleBg = this.selected ? BentoTheme.GLASS_SEGMENT_ACTIVE : 0x00FFFFFF;
		int hoverBg = this.selected ? 0x2EFFFFFF : BentoTheme.GLASS_CONTROL_BG;
		int bgColor = BentoTheme.lerpColor(idleBg, hoverBg, this.hoverProgress);
		if ((bgColor >>> 24) > 0) {
			BentoTheme.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (this.selected) {
			BentoTheme.drawRoundedBorder(context, x, y, width, height, radius, BentoTheme.BORDER_SEGMENT);
			if (width > radius * 2 + 2) {
				context.fill(x + radius, y + 1, x + width - radius, y + 2, BentoTheme.SPECULAR_TOP);
			}
		}

		if (this.isFocused()) {
			BentoTheme.drawRoundedBorder(context, x - 1, y - 1, width + 2, height + 2, radius + 1, BentoTheme.BORDER_FOCUS);
		}

		int textIdle = this.selected ? BentoTheme.TEXT_PRIMARY : BentoTheme.TEXT_MUTED;
		int textActive = this.selected ? BentoTheme.TEXT_HOVER : BentoTheme.TEXT_SECONDARY;
		int textColor = BentoTheme.lerpColor(textIdle, textActive, this.hoverProgress);
		int textWidth = textRenderer.getWidth(this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		context.drawText(textRenderer, this.getMessage(), textX, textY, textColor, false);
	}

	private void drawPrimary(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = height / 2;
		int liftY = this.hoverProgress > 0.45f ? -1 : 0;
		int drawY = y + liftY;

		int bgColor = BentoTheme.lerpColor(BentoTheme.CTA_BG_IDLE, BentoTheme.CTA_BG_HOVER, this.hoverProgress);
		int borderColor = BentoTheme.lerpColor(BentoTheme.CTA_BORDER_IDLE, BentoTheme.CTA_BORDER_HOVER, this.hoverProgress);

		BentoTheme.drawSoftShadow(context, x, drawY + 1, width, height, radius);
		BentoTheme.drawSoftGlow(context, x, drawY, width, height, radius, this.hoverProgress);
		BentoTheme.fillRoundedRect(context, x, drawY, width, height, radius, bgColor);

		// Subtle glass sheen across upper half of the pill
		int sheenHeight = Math.max(2, height / 2);
		int sheenInset = Math.max(4, radius / 2);
		if (width > sheenInset * 2 && sheenHeight > 1) {
			context.fillGradient(
				x + sheenInset,
				drawY + 1,
				x + width - sheenInset,
				drawY + 1 + sheenHeight,
				BentoTheme.CTA_SHEEN_TOP,
				BentoTheme.GLASS_SHEEN_BOTTOM
			);
		}

		BentoTheme.drawRoundedBorder(context, x, drawY, width, height, radius, borderColor);
		if (this.isFocused()) {
			BentoTheme.drawRoundedBorder(context, x - 2, drawY - 2, width + 4, height + 4, radius + 2, BentoTheme.BORDER_FOCUS);
		}

		int textY = drawY + (height - textRenderer.fontHeight) / 2 + 1;
		if (this.trailingHint != null && !this.trailingHint.isEmpty()) {
			int padX = 16;
			context.drawText(textRenderer, this.getMessage(), x + padX, textY, BentoTheme.CTA_TEXT, false);

			int hintWidth = textRenderer.getWidth(this.trailingHint);
			int hintShift = Math.round(this.hoverProgress * 3.0f);
			int hintX = x + width - padX - hintWidth + hintShift;
			context.drawText(textRenderer, this.trailingHint, hintX, textY, BentoTheme.CTA_TEXT, false);
		} else {
			int textWidth = textRenderer.getWidth(this.getMessage());
			context.drawText(textRenderer, this.getMessage(), x + (width - textWidth) / 2, textY, BentoTheme.CTA_TEXT, false);
		}
	}

	private void drawDangerCompact(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(height / 2, 6);
		int bgColor = BentoTheme.lerpColor(0x00000000, BentoTheme.DANGER_BG_HOVER, this.hoverProgress);
		if ((bgColor >>> 24) > 0) {
			BentoTheme.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (this.hoverProgress > 0.05f) {
			int borderColor = BentoTheme.lerpColor(0x00FFFFFF, BentoTheme.DANGER_BORDER_HOVER, this.hoverProgress);
			BentoTheme.drawRoundedBorder(context, x, y, width, height, radius, borderColor);
		}

		if (this.isFocused()) {
			BentoTheme.drawRoundedBorder(context, x - 1, y - 1, width + 2, height + 2, radius + 1, BentoTheme.BORDER_FOCUS);
		}

		int iconColor = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.DANGER_ICON_HOVER, this.hoverProgress);
		int textWidth = textRenderer.getWidth(this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		context.drawText(textRenderer, this.getMessage(), textX, textY, iconColor, false);
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		this.appendDefaultNarrations(builder);
	}
}
