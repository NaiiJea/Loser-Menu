package dev.naiijea.losermenu.screen;

import net.minecraft.client.gui.DrawContext;

/**
 * Monochrome frosted-glass Bento design tokens and 2D {@link DrawContext} helpers
 * matching Loser-Launcher's Monolith aesthetic.
 */
public final class BentoTheme {
	// Backdrop
	public static final int BG_BASE = 0xFF050505;
	public static final int VIGNETTE_TOP = 0x12FFFFFF;
	public static final int VIGNETTE_BOTTOM = 0x00000000;
	public static final int DOT_GRID = 0x0EFFFFFF;
	public static final int DOT_GRID_SPACING = 16;

	// Smoked-glass surfaces
	public static final int GLASS_BG = 0xCC101012;
	public static final int GLASS_BG_HOVER = 0xE216161A;
	public static final int GLASS_BG_PRIMARY = 0xDC16161A;
	public static final int GLASS_BG_PRIMARY_HOVER = 0xEE1E1E24;
	public static final int GLASS_SHEEN_TOP = 0x0EFFFFFF;
	public static final int GLASS_SHEEN_BOTTOM = 0x00FFFFFF;

	// Borders & highlights
	public static final int BORDER_IDLE = 0x1AFFFFFF;
	public static final int BORDER_HOVER = 0x40FFFFFF;
	public static final int BORDER_PRIMARY = 0x2EFFFFFF;
	public static final int BORDER_FOCUS = 0x88FFFFFF;
	public static final int SPECULAR_IDLE = 0x14FFFFFF;
	public static final int SPECULAR_HOVER = 0x26FFFFFF;

	// Typography
	public static final int TEXT_PRIMARY = 0xFFF5F5F7;
	public static final int TEXT_HOVER = 0xFFFFFFFF;
	public static final int TEXT_SECONDARY = 0xFF9A9AA2;
	public static final int TEXT_MUTED = 0xFF6E6E77;

	// Pills & accents
	public static final int PILL_BG = 0x14FFFFFF;
	public static final int PILL_BORDER = 0x22FFFFFF;
	public static final int ACCENT_BAR_IDLE = 0x70F5F5F7;
	public static final int ACCENT_BAR_HOVER = 0xFFFFFFFF;

	private static final int[] SHADOW_COLORS = {
		0x24000000,
		0x18000000,
		0x0F000000,
		0x07000000
	};

	private BentoTheme() {
	}

	public static void drawMonolithBackdrop(DrawContext context, int width, int height) {
		context.fill(0, 0, width, height, BG_BASE);

		int vignetteHeight = Math.max(1, (height * 45) / 100);
		context.fillGradient(0, 0, width, vignetteHeight, VIGNETTE_TOP, VIGNETTE_BOTTOM);

		for (int y = DOT_GRID_SPACING / 2; y < height; y += DOT_GRID_SPACING) {
			for (int x = DOT_GRID_SPACING / 2; x < width; x += DOT_GRID_SPACING) {
				context.fill(x, y, x + 1, y + 1, DOT_GRID);
			}
		}
	}

	public static int lerpColor(int colorA, int colorB, float t) {
		float clamped = Math.max(0.0f, Math.min(1.0f, t));
		int aA = (colorA >>> 24) & 0xFF;
		int rA = (colorA >>> 16) & 0xFF;
		int gA = (colorA >>> 8) & 0xFF;
		int bA = colorA & 0xFF;

		int aB = (colorB >>> 24) & 0xFF;
		int rB = (colorB >>> 16) & 0xFF;
		int gB = (colorB >>> 8) & 0xFF;
		int bB = colorB & 0xFF;

		int a = Math.round(aA + (aB - aA) * clamped);
		int r = Math.round(rA + (rB - rA) * clamped);
		int g = Math.round(gA + (gB - gA) * clamped);
		int b = Math.round(bA + (bB - bA) * clamped);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static void drawBentoSurface(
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
		int clampedRadius = clampRadius(width, height, radius);

		drawSoftShadow(context, x, y, width, height, clampedRadius);
		fillRoundedRect(context, x, y, width, height, clampedRadius, bgColor);

		// Subtle frosted sheen across the upper half of the card
		int sheenHeight = Math.max(2, height / 2);
		int sheenInset = Math.max(1, clampedRadius / 2);
		if (width > sheenInset * 2 && sheenHeight > 1) {
			context.fillGradient(
				x + sheenInset,
				y + 1,
				x + width - sheenInset,
				y + 1 + sheenHeight,
				GLASS_SHEEN_TOP,
				GLASS_SHEEN_BOTTOM
			);
		}

		// Crisp 1px top inner specular highlight
		if (width > clampedRadius * 2 + 2) {
			context.fill(x + clampedRadius, y + 1, x + width - clampedRadius, y + 2, specularColor);
		}

		drawRoundedBorder(context, x, y, width, height, clampedRadius, borderColor);

		if (focused) {
			drawRoundedBorder(context, x - 2, y - 2, width + 4, height + 4, clampedRadius + 2, BORDER_FOCUS);
		}
	}

	public static void drawSoftShadow(DrawContext context, int x, int y, int width, int height, int radius) {
		for (int i = SHADOW_COLORS.length - 1; i >= 0; i--) {
			int spread = i + 1;
			int offsetY = Math.min(3, (i + 2) / 2);
			fillRoundedRect(
				context,
				x - spread,
				y + offsetY - (spread / 2),
				width + spread * 2,
				height + spread,
				radius + spread,
				SHADOW_COLORS[i]
			);
		}
	}

	public static void fillRoundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int r = clampRadius(width, height, radius);
		if (r <= 0) {
			context.fill(x, y, x + width, y + height, color);
			return;
		}

		// Middle solid body
		if (height > r * 2) {
			context.fill(x, y + r, x + width, y + height - r, color);
		}

		// Rounded top and bottom corner scanlines
		for (int row = 0; row < r; row++) {
			int inset = cornerInset(r, row);
			int rowStart = x + inset;
			int rowEnd = x + width - inset;
			if (rowStart < rowEnd) {
				context.fill(rowStart, y + row, rowEnd, y + row + 1, color);
				context.fill(rowStart, y + height - 1 - row, rowEnd, y + height - row, color);
			}
		}
	}

	public static void drawRoundedBorder(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		if (width <= 1 || height <= 1) {
			return;
		}
		int r = clampRadius(width, height, radius);
		int right = x + width;
		int bottom = y + height;

		// Straight top and bottom edges
		context.fill(x + r, y, right - r, y + 1, color);
		context.fill(x + r, bottom - 1, right - r, bottom, color);

		// Straight left and right edges
		context.fill(x, y + r, x + 1, bottom - r, color);
		context.fill(right - 1, y + r, right, bottom - r, color);

		// Corner arcs
		int prevInset = r;
		for (int row = 0; row < r; row++) {
			int inset = cornerInset(r, row);
			int nextInset = (row + 1 < r) ? cornerInset(r, row + 1) : 0;
			int spanEnd = Math.max(inset + 1, Math.min(prevInset, inset + Math.max(1, inset - nextInset)));
			prevInset = inset;

			// Top-left & top-right
			context.fill(x + inset, y + row, x + spanEnd, y + row + 1, color);
			context.fill(right - spanEnd, y + row, right - inset, y + row + 1, color);

			// Bottom-left & bottom-right
			context.fill(x + inset, bottom - 1 - row, x + spanEnd, bottom - row, color);
			context.fill(right - spanEnd, bottom - 1 - row, right - inset, bottom - row, color);
		}
	}

	private static int clampRadius(int width, int height, int radius) {
		return Math.max(0, Math.min(radius, Math.min(width, height) / 2));
	}

	private static int cornerInset(int radius, int row) {
		double dy = radius - row - 0.5;
		double dx = Math.sqrt(Math.max(0.0, (double) radius * radius - dy * dy));
		return Math.max(0, radius - (int) Math.ceil(dx));
	}
}
