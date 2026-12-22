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
 * Interactive monochrome Bento card button with smooth hover/focus transitions.
 */
public class BentoCardWidget extends PressableWidget {
	private static final int CARD_RADIUS = 7;
	private static final int PADDING_X = 12;

	private final @Nullable Text subtitle;
	private final @Nullable String trailingHint;
	private final boolean primary;
	private final Runnable onPressAction;

	private float hoverProgress;

	public BentoCardWidget(
		int x,
		int y,
		int width,
		int height,
		Text title,
		@Nullable Text subtitle,
		@Nullable String trailingHint,
		boolean primary,
		Runnable onPressAction
	) {
		super(x, y, width, height, title);
		this.subtitle = subtitle;
		this.trailingHint = trailingHint;
		this.primary = primary;
		this.onPressAction = onPressAction;
	}

	@Override
	public void onPress(AbstractInput input) {
		this.onPressAction.run();
	}

	@Override
	protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		boolean active = this.isHovered() || this.isFocused();
		float step = Math.max(0.05f, Math.min(0.45f, deltaTicks * 0.35f));
		if (active) {
			this.hoverProgress = Math.min(1.0f, this.hoverProgress + step);
		} else {
			this.hoverProgress = Math.max(0.0f, this.hoverProgress - step);
		}

		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();

		int bgIdle = this.primary ? BentoTheme.GLASS_BG_PRIMARY : BentoTheme.GLASS_BG;
		int bgActive = this.primary ? BentoTheme.GLASS_BG_PRIMARY_HOVER : BentoTheme.GLASS_BG_HOVER;
		int borderIdle = this.primary ? BentoTheme.BORDER_PRIMARY : BentoTheme.BORDER_IDLE;

		int bgColor = BentoTheme.lerpColor(bgIdle, bgActive, this.hoverProgress);
		int borderColor = BentoTheme.lerpColor(borderIdle, BentoTheme.BORDER_HOVER, this.hoverProgress);
		int specularColor = BentoTheme.lerpColor(BentoTheme.SPECULAR_IDLE, BentoTheme.SPECULAR_HOVER, this.hoverProgress);

		BentoTheme.drawBentoSurface(context, x, y, width, height, CARD_RADIUS, bgColor, borderColor, specularColor, this.isFocused());

		if (this.primary) {
			int barColor = BentoTheme.lerpColor(BentoTheme.ACCENT_BAR_IDLE, BentoTheme.ACCENT_BAR_HOVER, this.hoverProgress);
			int barHeight = Math.max(12, height - 28);
			int barY = y + (height - barHeight) / 2;
			context.fill(x + 1, barY, x + 3, barY + barHeight, barColor);
		}

		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		int textX = x + PADDING_X + (this.primary ? 3 : 0);
		int titleColor = BentoTheme.lerpColor(BentoTheme.TEXT_PRIMARY, BentoTheme.TEXT_HOVER, this.hoverProgress);

		if (this.subtitle != null) {
			int blockHeight = textRenderer.fontHeight + 4 + textRenderer.fontHeight;
			int textY = y + (height - blockHeight) / 2;
			context.drawText(textRenderer, this.getMessage(), textX, textY, titleColor, false);

			int subColor = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_SECONDARY, this.hoverProgress);
			context.drawText(textRenderer, this.subtitle, textX, textY + textRenderer.fontHeight + 4, subColor, false);
		} else {
			int textY = y + (height - textRenderer.fontHeight) / 2 + 1;
			context.drawText(textRenderer, this.getMessage(), textX, textY, titleColor, false);
		}

		if (this.trailingHint != null && !this.trailingHint.isEmpty()) {
			int hintWidth = textRenderer.getWidth(this.trailingHint);
			int hintX = x + width - PADDING_X - hintWidth;
			int hintY = y + (height - textRenderer.fontHeight) / 2 + 1;
			int hintColor = BentoTheme.lerpColor(BentoTheme.TEXT_MUTED, BentoTheme.TEXT_PRIMARY, this.hoverProgress);
			context.drawText(textRenderer, this.trailingHint, hintX, hintY, hintColor, false);
		}
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		this.appendDefaultNarrations(builder);
	}
}
