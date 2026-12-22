package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.jetbrains.annotations.Nullable;

/**
 * Reusable frosted-glass panel, rounded-rect, and safe background blur helpers.
 */
public final class GlassBackdrop {
	private static boolean blurFailureLogged;

	private GlassBackdrop() {
	}

	/**
	 * Applies Minecraft's menu background blur when available and enabled in options.
	 * Falls back silently to {@code false} (logging once) if post-effect shaders fail.
	 */
	public static boolean applySafeBackgroundBlur(DrawContext context, @Nullable MinecraftClient client) {
		if (client == null || client.options == null) {
			return false;
		}
		if (client.options.getMenuBackgroundBlurrinessValue() < 1) {
			return false;
		}
		try {
			context.applyBlur();
			return true;
		} catch (RuntimeException | Error e) {
			if (!blurFailureLogged) {
				blurFailureLogged = true;
				LoserMenuClient.LOGGER.warn("Menu background blur unavailable; falling back to frosted scrim.", e);
			}
			return false;
		}
	}

	/**
	 * Renders the screen backdrop: fallback gradient when the panorama is unavailable,
	 * optional safe background blur (or subtle frosted scrim fallback), and atmospheric vignettes.
	 */
	public static void renderBackdrop(
		DrawContext context,
		int width,
		int height,
		@Nullable MinecraftClient client,
		boolean panoramaRendered,
		boolean enableBlur
	) {
		if (!panoramaRendered) {
			BentoTheme.drawFallbackBackdrop(context, width, height);
		}

		if (enableBlur) {
			boolean blurred = applySafeBackgroundBlur(context, client);
			if (!blurred) {
				context.fill(0, 0, width, height, BentoTheme.FALLBACK_BLUR_WASH);
			}
		}

		BentoTheme.drawPanoramaScrim(context, width, height);
	}

	public static void drawTopStrip(DrawContext context, int width, int height) {
		BentoTheme.drawTopStrip(context, width, height);
	}

	public static void drawTopStrip(DrawContext context, int width, int height, float alpha) {
		BentoTheme.drawTopStrip(context, width, height, alpha);
	}

	public static void drawFooterEdgeGradient(DrawContext context, int width, int height) {
		BentoTheme.drawFooterEdgeGradient(context, width, height);
	}

	public static void drawFooterEdgeGradient(DrawContext context, int width, int height, float alpha) {
		BentoTheme.drawFooterEdgeGradient(context, width, height, alpha);
	}

	public static void drawFrostedPanel(
		DrawContext context,
		int x,
		int y,
		int width,
		int height,
		int radius,
		int bgColor,
		int borderColor,
		int specularColor,
		boolean focused
	) {
		BentoTheme.drawGlassPanel(context, x, y, width, height, radius, bgColor, borderColor, specularColor, focused);
	}

	public static void drawFrostedPanel(
		DrawContext context,
		int x,
		int y,
		int width,
		int height,
		int radius,
		int bgColor,
		int borderColor,
		int specularColor,
		boolean focused,
		float alpha
	) {
		BentoTheme.drawGlassPanel(context, x, y, width, height, radius, bgColor, borderColor, specularColor, focused, alpha);
	}

	public static void drawFrostedPill(
		DrawContext context,
		int x,
		int y,
		int width,
		int height,
		int bgColor,
		int borderColor
	) {
		BentoTheme.drawFrostedPill(context, x, y, width, height, bgColor, borderColor);
	}

	public static void fillRoundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		BentoTheme.fillRoundedRect(context, x, y, width, height, radius, color);
	}

	public static void drawRoundedBorder(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		BentoTheme.drawRoundedBorder(context, x, y, width, height, radius, color);
	}

	public static void drawRoundedBorder(DrawContext context, int x, int y, int width, int height, int radius, float thickness, int color) {
		BentoTheme.drawRoundedBorder(context, x, y, width, height, radius, thickness, color);
	}
}
