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
		DANGER_COMPACT
	}

	public enum Icon {
		NONE,
		FULLSCREEN,
		VIDEO,
		SOUND
	}

	private static final float HOVER_RESPONSE = 12.0f;
	private static final float SELECT_RESPONSE = 10.0f;
	private static final float FOCUS_RESPONSE = 14.0f;
	private static final float PRESS_RESPONSE = 16.0f;

	private final Variant variant;
	private final Icon icon;
	private final Runnable onPressAction;
	private @Nullable String trailingHint;
	private boolean selected;

	private float hoverProgress;
	private float selectProgress;
	private float focusProgress;
	private float pressProgress;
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

	public boolean isSelectedTab() {
		return this.selected;
	}

	public void setTrailingHint(@Nullable String trailingHint) {
		this.trailingHint = trailingHint;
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

		float hoverTarget = (this.isHovered() || this.isFocused()) ? 1.0f : 0.0f;
		float selectTarget = this.selected ? 1.0f : 0.0f;
		float focusTarget = this.isFocused() ? 1.0f : 0.0f;

		this.hoverProgress = approach(this.hoverProgress, hoverTarget, HOVER_RESPONSE, dt);
		this.selectProgress = approach(this.selectProgress, selectTarget, SELECT_RESPONSE, dt);
		this.focusProgress = approach(this.focusProgress, focusTarget, FOCUS_RESPONSE, dt);
		this.pressProgress = approach(this.pressProgress, 0.0f, PRESS_RESPONSE, dt);

		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;

		switch (this.variant) {
			case NAV_TAB -> drawNavTab(context, textRenderer, x, y, width, height);
			case SEGMENT -> drawSegment(context, textRenderer, x, y, width, height);
			case PRIMARY -> drawPrimary(context, textRenderer, x, y, width, height);
			case SUBTLE_PILL -> drawSubtlePill(context, textRenderer, x, y, width, height);
			case ICON_UTILITY -> drawIconUtility(context, textRenderer, x, y, width, height);
			case DANGER_COMPACT -> drawDangerCompact(context, textRenderer, x, y, width, height);
		}
	}

	private static float approach(float current, float target, float speed, float dt) {
		float blend = 1.0f - (float) Math.exp(-speed * dt);
		float next = current + (target - current) * blend;
		return Math.abs(target - next) < 0.002f ? target : next;
	}

	private void drawNavTab(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(6, height / 2);
		float bgAlpha = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.35f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.GLASS_CONTROL_HOVER, bgAlpha);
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
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress)
			);
		}

		int textIdle = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_PRIMARY, this.selectProgress);
		int textColor = BentoTheme.lerpColor(textIdle, BentoTheme.TEXT_HOVER, Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.4f));
		int textWidth = MenuFonts.width(textRenderer, this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, textColor);

		float indicatorVisibility = Math.max(this.selectProgress, this.hoverProgress * 0.35f);
		if (indicatorVisibility > 0.02f) {
			int maxBarWidth = Math.max(10, Math.min(width - 14, textWidth - 2));
			float widthFactor = Math.max(0.45f, this.selectProgress * 0.55f + 0.45f);
			int barWidth = Math.max(6, Math.round(maxBarWidth * Math.min(1.0f, widthFactor + this.hoverProgress * 0.15f)));
			int barX = x + (width - barWidth) / 2;
			int barY = y + height - 2;
			context.fill(barX, barY, barX + barWidth, barY + 1, BentoTheme.withAlpha(BentoTheme.NAV_INDICATOR, indicatorVisibility));
		}
	}

	private void drawSegment(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(6, height / 2);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.35f);
		int unselectedBg = BentoTheme.withAlpha(BentoTheme.GLASS_CONTROL_BG, activeHover);
		int selectedBg = BentoTheme.lerpColor(BentoTheme.GLASS_SEGMENT_ACTIVE, 0x34FFFFFF, activeHover);
		int bgColor = BentoTheme.lerpColor(unselectedBg, selectedBg, this.selectProgress);
		if ((bgColor >>> 24) > 0) {
			GlassBackdrop.fillRoundedRect(context, x, y, width, height, radius, bgColor);
		}

		if (this.selectProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x,
				y,
				width,
				height,
				radius,
				BentoTheme.withAlpha(BentoTheme.BORDER_SEGMENT, this.selectProgress)
			);
			if (width > radius * 2 + 2) {
				context.fill(
					x + radius,
					y + 1,
					x + width - radius,
					y + 2,
					BentoTheme.withAlpha(BentoTheme.SPECULAR_TOP, this.selectProgress)
				);
			}
		}

		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 1,
				y - 1,
				width + 2,
				height + 2,
				radius + 1,
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress)
			);
		}

		int textIdle = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_PRIMARY, this.selectProgress);
		int textActive = BentoTheme.lerpColor(BentoTheme.TEXT_SECONDARY, BentoTheme.TEXT_HOVER, this.selectProgress);
		int textColor = BentoTheme.lerpColor(textIdle, textActive, activeHover);
		int textWidth = MenuFonts.width(textRenderer, this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, textColor);
	}

	private void drawPrimary(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = height / 2;
		// Subtle hover lift that gently settles back down on press
		int liftY = (this.hoverProgress > 0.45f && this.pressProgress < 0.35f) ? -1 : 0;
		int drawY = y + liftY;

		int hoverBg = BentoTheme.lerpColor(BentoTheme.CTA_BG_IDLE, BentoTheme.CTA_BG_HOVER, this.hoverProgress);
		int bgColor = BentoTheme.lerpColor(hoverBg, 0xFFDCE2EA, this.pressProgress * 0.45f);
		int borderColor = BentoTheme.lerpColor(BentoTheme.CTA_BORDER_IDLE, BentoTheme.CTA_BORDER_HOVER, this.hoverProgress);

		float glowStrength = Math.max(this.hoverProgress * (1.0f - this.pressProgress * 0.4f), this.focusProgress * 0.65f);
		BentoTheme.drawSoftShadow(context, x, drawY + 1, width, height, radius);
		BentoTheme.drawSoftGlow(context, x, drawY, width, height, radius, glowStrength);
		GlassBackdrop.fillRoundedRect(context, x, drawY, width, height, radius, bgColor);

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

		GlassBackdrop.drawRoundedBorder(context, x, drawY, width, height, radius, borderColor);
		if (this.focusProgress > 0.01f) {
			GlassBackdrop.drawRoundedBorder(
				context,
				x - 2,
				drawY - 2,
				width + 4,
				height + 4,
				radius + 2,
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress)
			);
		}

		int textY = drawY + (height - textRenderer.fontHeight) / 2 + 1;
		if (this.trailingHint != null && !this.trailingHint.isEmpty()) {
			int padX = 16;
			MenuFonts.drawBold(context, textRenderer, this.getMessage(), x + padX, textY, BentoTheme.CTA_TEXT);

			int hintWidth = MenuFonts.boldWidth(textRenderer, this.trailingHint);
			int hintShift = Math.round((this.hoverProgress + this.pressProgress * 0.5f) * 3.0f);
			int hintX = x + width - padX - hintWidth + hintShift;
			MenuFonts.drawBold(context, textRenderer, this.trailingHint, hintX, textY, BentoTheme.CTA_TEXT);
		} else {
			int textWidth = MenuFonts.boldWidth(textRenderer, this.getMessage());
			MenuFonts.drawBold(context, textRenderer, this.getMessage(), x + (width - textWidth) / 2, textY, BentoTheme.CTA_TEXT);
		}
	}

	private void drawSubtlePill(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(5, height / 2);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.4f);
		int bgColor = BentoTheme.lerpColor(BentoTheme.SUBTLE_PILL_BG, BentoTheme.SUBTLE_PILL_HOVER, activeHover);
		int borderColor = BentoTheme.lerpColor(BentoTheme.BORDER_SUBTLE, BentoTheme.BORDER_HOVER, activeHover);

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
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress)
			);
		}

		int textColor = BentoTheme.lerpColor(BentoTheme.TEXT_SECONDARY, BentoTheme.TEXT_HOVER, activeHover);
		int textWidth = MenuFonts.width(textRenderer, this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, textColor);
	}

	private void drawIconUtility(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(height / 2, 6);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.45f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.GLASS_CONTROL_HOVER, activeHover);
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
				BentoTheme.withAlpha(BentoTheme.BORDER_SUBTLE, activeHover)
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
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress)
			);
		}

		int iconColor = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_HOVER, activeHover);
		int cx = x + width / 2;
		int cy = y + height / 2;
		switch (this.icon) {
			case FULLSCREEN -> drawFullscreenIcon(context, cx, cy, iconColor);
			case VIDEO -> BentoTheme.drawVideoIcon(context, cx, cy, iconColor);
			case SOUND -> BentoTheme.drawSoundIcon(context, cx, cy, iconColor);
			case NONE -> {
				int textWidth = MenuFonts.width(textRenderer, this.getMessage());
				int textX = x + (width - textWidth) / 2;
				int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
				MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, iconColor);
			}
		}
	}

	private static void drawFullscreenIcon(DrawContext context, int cx, int cy, int color) {
		int left = cx - 4;
		int top = cy - 4;
		int right = cx + 4;
		int bottom = cy + 4;
		int arm = 3;

		// Top-left corner
		context.fill(left, top, left + arm, top + 1, color);
		context.fill(left, top, left + 1, top + arm, color);
		// Top-right corner
		context.fill(right - arm, top, right, top + 1, color);
		context.fill(right - 1, top, right, top + arm, color);
		// Bottom-left corner
		context.fill(left, bottom - 1, left + arm, bottom, color);
		context.fill(left, bottom - arm, left + 1, bottom, color);
		// Bottom-right corner
		context.fill(right - arm, bottom - 1, right, bottom, color);
		context.fill(right - 1, bottom - arm, right, bottom, color);
	}

	private void drawDangerCompact(DrawContext context, TextRenderer textRenderer, int x, int y, int width, int height) {
		int radius = Math.min(height / 2, 6);
		float activeHover = Math.min(1.0f, this.hoverProgress + this.pressProgress * 0.45f);
		int bgColor = BentoTheme.withAlpha(BentoTheme.DANGER_BG_HOVER, activeHover);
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
				BentoTheme.withAlpha(BentoTheme.DANGER_BORDER_HOVER, activeHover)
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
				BentoTheme.withAlpha(BentoTheme.BORDER_FOCUS, this.focusProgress)
			);
		}

		int iconColor = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.DANGER_ICON_HOVER, activeHover);
		int textWidth = MenuFonts.width(textRenderer, this.getMessage());
		int textX = x + (width - textWidth) / 2;
		int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, textRenderer, this.getMessage(), textX, textY, iconColor);
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		this.appendDefaultNarrations(builder);
	}
}
