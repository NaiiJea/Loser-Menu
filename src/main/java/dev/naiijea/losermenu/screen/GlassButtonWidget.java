package dev.naiijea.losermenu.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive frosted-glass button supporting airy navigation tabs, segmented switchers,
 * monochrome pill CTAs with hover glow/lift, subtle secondary pills, and minimal utility icons,
 * all driven by smooth frame-rate-independent hover, focus, selection, and press transitions.
 */
public class GlassButtonWidget extends PressableWidget {
	public enum Variant {
		NAV_TAB,
		SEGMENT,
		PRIMARY,
		SUBTLE_PILL,
		ICON_UTILITY,
		DANGER_COMPACT,
		CARD_OPTION
	}

	public enum Icon {
		NONE,
		PLAY,
		FULLSCREEN,
		VIDEO,
		SOUND,
		CLOSE
	}

	private static final float HOVER_RESPONSE = 12.0f;
	private static final float SELECT_RESPONSE = 10.0f;
	private static final float FOCUS_RESPONSE = 14.0f;
	private static final float PRESS_RESPONSE = 16.0f;

	private final Variant variant;
	private final Icon icon;
	private final Runnable onPressAction;
	private @Nullable String trailingHint;
	private @Nullable String subtitle;
	private boolean selected;

	private float hoverProgress;
	private float selectProgress;
	private float focusProgress;
	private float pressProgress;
	private float revealAlpha = 1.0f;
	private long lastFrameNanos;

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
		this(
			x,
			y,
			width,
			height,
			label,
			variant,
			(variant == Variant.ICON_UTILITY && label.getString().isEmpty()) ? Icon.FULLSCREEN : Icon.NONE,
			selected,
			trailingHint,
			onPressAction
		);
	}

	public GlassButtonWidget(
		int x,
		int y,
		int width,
		int height,
		Text label,
		Variant variant,
		Icon icon,
		boolean selected,
		@Nullable String trailingHint,
		Runnable onPressAction
	) {
		super(x, y, width, height, label);
		this.variant = variant;
		this.icon = icon;
		this.selected = selected;
		this.selectProgress = selected ? 1.0f : 0.0f;
		this.trailingHint = trailingHint;
		this.onPressAction = onPressAction;
		this.lastFrameNanos = System.nanoTime();
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public void setSubtitle(@Nullable String subtitle) {
		this.subtitle = subtitle;
	}

	public void setRevealAlpha(float revealAlpha) {
		this.revealAlpha = Math.max(0.0f, Math.min(1.0f, revealAlpha));
	}

	@Override
	public void onClick(Click click, boolean doubled) {
		this.pressProgress = 1.0f;
		super.onClick(click, doubled);
	}

	@Override
	public void onPress(AbstractInput input) {
		this.pressProgress = 1.0f;
		this.onPressAction.run();
	}

	@Override
	protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		long now = System.nanoTime();
		float dt = Math.max(0.001f, Math.min(0.05f, (now - this.lastFrameNanos) / 1_000_000_000.0f));
		this.lastFrameNanos = now;

		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();

		boolean pointerHovered = this.active && this.visible
			&& mouseX >= x && mouseX < x + width
			&& mouseY >= y && mouseY < y + height;
		this.hovered = pointerHovered;

		float hoverTarget = pointerHovered ? 1.0f : 0.0f;
		float selectTarget = this.selected ? 1.0f : 0.0f;
		float focusTarget = (this.isFocused() && this.active && this.visible) ? 1.0f : 0.0f;

		this.hoverProgress = approach(this.hoverProgress, hoverTarget, HOVER_RESPONSE, dt);
		this.selectProgress = approach(this.selectProgress, selectTarget, SELECT_RESPONSE, dt);
		this.focusProgress = approach(this.focusProgress, focusTarget, FOCUS_RESPONSE, dt);
		this.pressProgress = approach(this.pressProgress, 0.0f, PRESS_RESPONSE, dt);

		float effectiveAlpha = this.revealAlpha * (this.active ? 1.0f : 0.45f);
		if (effectiveAlpha <= 0.01f) {
			return;
		}

		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;

		switch (this.variant) {
			case NAV_TAB -> drawNavTab(context, textRenderer, x, y, width, height, effectiveAlpha);
			case SEGMENT -> drawSegment(context, textRenderer, x, y, width, height, effectiveAlpha);
			case PRIMARY -> drawPrimary(context, textRenderer, x, y, width, height, effectiveAlpha);
			case SUBTLE_PILL -> drawSubtlePill(context, textRenderer, x, y, width, height, effectiveAlpha);
			case ICON_UTILITY -> drawIconUtility(context, textRenderer, x, y, width, height, effectiveAlpha);
			case DANGER_COMPACT -> drawDangerCompact(context, textRenderer, x, y, width, height, effectiveAlpha);
			case CARD_OPTION -> drawCardOption(context, textRenderer, x, y, width, height, effectiveAlpha);
		}
	}

	private static float approach(float current, float target, float speed, float dt) {
		float blend = 1.0f - (float) Math.exp(-speed * dt);
		float next = current + (target - current) * blend;
		return Math.abs(target - next) < 0.002f ? target : next;
	}

	private void drawNavTab(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = Math.min(BentoTheme.CONTROL_RADIUS, height / 2);

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int textIdle = BentoTheme.lerpColor(BentoTheme.TEXT_SECONDARY, BentoTheme.TEXT_PRIMARY, this.selectProgress);
		int textColor = BentoTheme.withAlpha(
			BentoTheme.lerpColor(textIdle, BentoTheme.TEXT_HOVER, Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.4f)),
			alpha
		);
		String label = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), Math.max(16, width - 8));
		int textWidth = MenuFonts.width(textRenderer, label);
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, label, textX, textY, textColor);

		float indicatorVisibility = this.selectProgress * alpha;
		if (indicatorVisibility > 0.02f) {
			int barWidth = Math.max(10, Math.min(width - 12, textWidth));
			int barX = x + (width - barWidth) / 2;
			int barY = textY + textRenderer.fontHeight + 2;
			SdfRenderer.fillRoundedRect(context, barX, barY, barWidth, 2.0f, 1.0f, BentoTheme.withAlpha(BentoTheme.NAV_INDICATOR, indicatorVisibility));
		}
	}

	private void drawSegment(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = Math.min(BentoTheme.CONTROL_RADIUS, height / 2);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.35f);
		int unselectedBg = BentoTheme.withAlpha(BentoTheme.GLASS_CONTROL_BG, activeHover);
		int selectedBg = BentoTheme.lerpColor(BentoTheme.GLASS_SEGMENT_ACTIVE, BentoTheme.SEGMENT_ACTIVE_HOVER, activeHover);
		int bgColor = BentoTheme.withAlpha(BentoTheme.lerpColor(unselectedBg, selectedBg, this.selectProgress), alpha);
		if ((bgColor >>> 24) > 0) {
			GlassBackdrop.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int textIdle = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_PRIMARY, this.selectProgress);
		int textActive = BentoTheme.lerpColor(BentoTheme.TEXT_SECONDARY, BentoTheme.TEXT_HOVER, this.selectProgress);
		int textColor = BentoTheme.withAlpha(BentoTheme.lerpColor(textIdle, textActive, activeHover), alpha);
		String label = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), Math.max(16, width - 10));
		int textWidth = MenuFonts.width(textRenderer, label);
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, label, textX, textY, textColor);
	}

	private void drawPrimary(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = height / 2;
		int drawY = y;

		int hoverBg = BentoTheme.lerpColor(BentoTheme.CTA_BG_IDLE, BentoTheme.CTA_BG_HOVER, this.hoverProgress);
		int bgColor = BentoTheme.withAlpha(BentoTheme.lerpColor(hoverBg, BentoTheme.CTA_BG_PRESS, this.pressProgress * 0.45f), alpha);
		int borderColor = BentoTheme.withAlpha(
			BentoTheme.lerpColor(BentoTheme.CTA_BORDER_IDLE, BentoTheme.CTA_BORDER_HOVER, this.hoverProgress),
			alpha
		);

		float glowStrength = Math.max(this.hoverProgress * (1.0f - this.pressProgress * 0.4f), this.focusProgress * 0.65f);
		BentoTheme.drawSoftShadow(context, x, drawY + 1, width, height, radius, alpha);
		BentoTheme.drawSoftGlow(context, x, drawY, width, height, radius, glowStrength * alpha);
		GlassBackdrop.fillRoundedRect(context, x, drawY, width, height, radius, bgColor);

		// Subtle glass sheen across the rounded pill
		SdfRenderer.fillRoundedRectGradient(
			context,
			x,
			drawY,
			width,
			height,
			radius,
			BentoTheme.withAlpha(BentoTheme.CTA_SHEEN_TOP, alpha),
			BentoTheme.GLASS_SHEEN_BOTTOM
		);

		GlassBackdrop.drawRoundedBorder(context, x, drawY, width, height, radius, borderColor);
		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 2,
				drawY - 2,
				width + 4,
				height + 4,
				radius + 2,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int textColor = BentoTheme.withAlpha(BentoTheme.CTA_TEXT, alpha);
		int textY = drawY + (height - textRenderer.fontHeight) / 2 + 1;
		if (this.icon == Icon.PLAY) {
			int iconSize = 9;
			int gap = 6;
			int maxLabelWidth = Math.max(16, width - 20 - iconSize - gap);
			String label = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), maxLabelWidth);
			int labelWidth = MenuFonts.boldWidth(textRenderer, label);
			int groupWidth = iconSize + gap + labelWidth;
			int groupX = x + (width - groupWidth) / 2;
			MenuIcons.draw(context, MenuIcons.IconType.PLAY_TRIANGLE, groupX + iconSize / 2, drawY + height / 2, iconSize, textColor);
			MenuFonts.drawBold(context, textRenderer, label, groupX + iconSize + gap, textY, textColor);
		} else if (this.trailingHint != null && !this.trailingHint.isEmpty()) {
			int padX = 16;
			int hintWidth = MenuFonts.boldWidth(textRenderer, this.trailingHint);
			int maxLabelWidth = Math.max(16, width - padX * 2 - hintWidth - 8);
			String label = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), maxLabelWidth);
			MenuFonts.drawBold(context, textRenderer, label, x + padX, textY, textColor);

			int hintShift = Math.round((this.hoverProgress + this.pressProgress * 0.5f) * 3.0f);
			int hintX = x + width - padX - hintWidth + hintShift;
			MenuFonts.drawBold(context, textRenderer, this.trailingHint, hintX, textY, textColor);
		} else {
			String label = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), Math.max(16, width - 16));
			int textWidth = MenuFonts.boldWidth(textRenderer, label);
			MenuFonts.drawBold(context, textRenderer, label, x + (width - textWidth) / 2, textY, textColor);
		}
	}

	private void drawSubtlePill(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = Math.min(BentoTheme.CONTROL_RADIUS, height / 2);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.4f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.SUBTLE_PILL_HOVER, activeHover * alpha);

		if ((bgColor >>> 24) > 0) {
			GlassBackdrop.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int textColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.TEXT_SECONDARY, BentoTheme.TEXT_HOVER, activeHover), alpha);
		String label = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), Math.max(16, width - 10));
		int textWidth = MenuFonts.width(textRenderer, label);
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, label, textX, textY, textColor);
	}

	private void drawIconUtility(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = Math.min(height / 2, BentoTheme.CONTROL_RADIUS);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.45f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.GLASS_CONTROL_HOVER, activeHover * alpha);
		if ((bgColor >>> 24) > 0) {
			GlassBackdrop.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (activeHover > 0.02f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x,
				y,
				width,
				height,
				radius,
				BentoTheme.withAlpha(BentoTheme.BORDER_SUBTLE, activeHover * alpha)
			);
		}

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int iconColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_HOVER, activeHover), alpha);
		int cx = x + width / 2;
		int cy = y + height / 2;
		switch (this.icon) {
			case PLAY -> MenuIcons.draw(context, MenuIcons.IconType.PLAY_TRIANGLE, cx, cy, 10, iconColor);
			case FULLSCREEN -> MenuIcons.draw(context, MenuIcons.IconType.FULLSCREEN, cx, cy, 11, iconColor);
			case VIDEO -> BentoTheme.drawVideoIcon(context, cx, cy, iconColor);
			case SOUND -> BentoTheme.drawSoundIcon(context, cx, cy, iconColor);
			case CLOSE -> MenuIcons.draw(context, MenuIcons.IconType.CLOSE, cx, cy, 10, iconColor);
			case NONE -> {
				int textWidth = MenuFonts.width(textRenderer, this.getMessage());
				int textX = x + (width - textWidth) / 2;
				int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
				MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, iconColor);
			}
		}
	}

	private void drawDangerCompact(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = Math.min(height / 2, BentoTheme.CONTROL_RADIUS);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.45f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.DANGER_BG_HOVER, activeHover * alpha);
		if ((bgColor >>> 24) > 0) {
			GlassBackdrop.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (activeHover > 0.02f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x,
				y,
				width,
				height,
				radius,
				BentoTheme.withAlpha(BentoTheme.DANGER_BORDER_HOVER, activeHover * alpha)
			);
		}

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int iconColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.DANGER_ICON_HOVER, activeHover), alpha);
		if (this.icon == Icon.CLOSE) {
			MenuIcons.draw(context, MenuIcons.IconType.CLOSE, x + width / 2, y + height / 2, 10, iconColor);
		} else {
			int textWidth = MenuFonts.width(textRenderer, this.getMessage());
			int textX = x + (width - textWidth) / 2;
			int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
			MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, iconColor);
		}
	}

	private void drawCardOption(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height, float alpha) {
		int radius = BentoTheme.CARD_OPTION_RADIUS;
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.35f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.GLASS_CONTROL_BG, BentoTheme.GLASS_CONTROL_HOVER, activeHover), alpha);
		int borderColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.BORDER_SUBTLE, BentoTheme.BORDER_HOVER, activeHover), alpha);

		GlassBackdrop.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		GlassBackdrop.drawRoundedBorder(context, x, y, width, height, radius, borderColor);

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				SdfRenderer.focusBorderThickness(),
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress * alpha)
			);
		}

		int padX = 12;
		int hintSpace = 0;
		if (this.trailingHint != null && !this.trailingHint.isEmpty()) {
			int hintWidth = MenuFonts.width(textRenderer, this.trailingHint);
			hintSpace = hintWidth + 10;
			int hintShift = Math.round(activeHover * 2.0f);
			int hintX = x + width - padX - hintWidth + hintShift;
			int hintY = y + (height - textRenderer.fontHeight) / 2 + 1;
			int hintColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_PRIMARY, activeHover), alpha);
			MenuFonts.draw(context, textRenderer, this.trailingHint, hintX, hintY, hintColor);
		}

		int maxTextWidth = Math.max(24, width - padX * 2 - hintSpace);
		int titleColor = BentoTheme.withAlpha(BentoTheme.lerpColor(BentoTheme.TEXT_PRIMARY, BentoTheme.TEXT_HOVER, activeHover), alpha);
		String trimmedTitle = MenuFonts.trimToWidth(textRenderer, this.getMessage().getString(), maxTextWidth);

		if (this.subtitle != null && !this.subtitle.isEmpty()) {
			String trimmedSubtitle = MenuFonts.trimToWidth(textRenderer, this.subtitle, maxTextWidth);
			int blockHeight = textRenderer.fontHeight * 2 + 3;
			int textY = y + (height - blockHeight) / 2 + 1;
			MenuFonts.drawBold(context, textRenderer, trimmedTitle, x + padX, textY, titleColor);
			MenuFonts.draw(context, textRenderer, trimmedSubtitle, x + padX, textY + textRenderer.fontHeight + 3, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));
		} else {
			int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
			MenuFonts.drawBold(context, textRenderer, trimmedTitle, x + padX, textY, titleColor);
		}
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		this.appendDefaultNarrations(builder);
	}
}
