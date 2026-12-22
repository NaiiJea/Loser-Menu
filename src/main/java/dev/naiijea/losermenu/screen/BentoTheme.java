package dev.naiijea.losermenu.screen;

import net.minecraft.client.gui.DrawContext;

/**
 * Polyfrost PolyPlus / OneClient-inspired translucent frosted-glass design tokens
 * and 2D {@link DrawContext} helpers for {@link LoserTitleScreen}.
 */
public final class BentoTheme {
	// Fallback backdrop gradient (when 3D panorama renderer is unavailable)
	public static final int FALLBACK_TOP = 0xFF0A0D14;
	public static final int FALLBACK_MID = 0xFF101521;
	public static final int FALLBACK_BOTTOM = 0xFF07090F;

	// Atmospheric panorama scrim
	public static final int SCRIM_TINT = 0x26080B12;
	public static final int SCRIM_TOP = 0x7A070A10;
	public static final int SCRIM_BOTTOM = 0x9906080D;
	public static final int SCRIM_CLEAR = 0x00070A10;

	// Translucent frosted-glass surfaces
	public static final int GLASS_PANEL_BG = 0xAA0C1018;
	public static final int GLASS_BAR_BG = 0xB80B0F17;
	public static final int GLASS_PILL_BG = 0xA80C1018;
	public static final int GLASS_CONTROL_BG = 0x66161C28;
	public static final int GLASS_CONTROL_HOVER = 0x9920293A;
	public static final int GLASS_SEGMENT_TRACK = 0x66090C12;
	public static final int GLASS_SEGMENT_ACTIVE = 0xCC1E283A;
	public static final int GLASS_SHEEN_TOP = 0x16FFFFFF;
	public static final int GLASS_SHEEN_BOTTOM = 0x00FFFFFF;

	// Borders & highlights
	public static final int BORDER_SUBTLE = 0x22FFFFFF;
	public static final int BORDER_HOVER = 0x44FFFFFF;
	public static final int BORDER_ACTIVE = 0x55FFFFFF;
	public static final int BORDER_FOCUS = 0xB87DD3FC;
	public static final int SPECULAR_TOP = 0x1EFFFFFF;
	public static final int DIVIDER_SUBTLE = 0x1FFFFFFF;

	// Primary CTA accent (cool blue)
	public static final int ACCENT_PRIMARY_IDLE = 0xE62F7CF6;
	public static final int ACCENT_PRIMARY_HOVER = 0xFF478DFB;
	public static final int ACCENT_PRIMARY_BORDER = 0x6693C5FD;
	public static final int ACCENT_PRIMARY_TOP = 0x38FFFFFF;

	// Quit / danger subtle hover accent
	public static final int DANGER_BG_HOVER = 0xAA7F1D1D;
	public static final int DANGER_BORDER_HOVER = 0x66FCA5A5;

	// Status indicators
	public static final int STATUS_ONLINE = 0xFF4ADE80;
	public static final int STATUS_OFFLINE = 0xFFF59E0B;

	// Typography
	public static final int TEXT_PRIMARY = 0xFFF8FAFC;
	public static final int TEXT_HOVER = 0xFFFFFFFF;
	public static final int TEXT_SECONDARY = 0xFFB8C0CC;
	public static final int TEXT_MUTED = 0xFF8A94A6;

	// Stage shadow
	public static final int STAGE_SHADOW_OUTER = 0x22000000;
	public static final int STAGE_SHADOW_INNER = 0x3A000000;

	private static final int[] SHADOW_COLORS = {
		0x24000000,
		0x18000000,
		0x0F000000,
		0x07000000
	};

	private BentoTheme() {
	}

	public static void drawFallbackBackdrop(DrawContext context, int width, int height) {
		int midY = Math.max(1, height / 2);
		context.fillGradient(0, 0, width, midY, FALLBACK_TOP, FALLBACK_MID);
		context.fillGradient(0, midY, width, height, FALLBACK_MID, FALLBACK_BOTTOM);
	}

	public static void drawPanoramaScrim(DrawContext context, int width, int height) {
		context.fill(0, 0, width, height, SCRIM_TINT);

		int topHeight = Math.max(1, (height * 28) / 100);
		context.fillGradient(0, 0, width, topHeight, SCRIM_TOP, SCRIM_CLEAR);

		int bottomHeight = Math.max(1, (height * 36) / 100);
		context.fillGradient(0, height - bottomHeight, width, height, SCRIM_CLEAR, SCRIM_BOTTOM);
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
		int b = Math.round(bB + (bB - bA) * clamped);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static void drawGlassPanel(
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

		// Subtle frosted sheen across the upper half of the panel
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

	public static void drawStatusDot(DrawContext context, int x, int y, int size, int color) {
		int radius = Math.max(1, size / 2);
		fillRoundedRect(context, x, y, size, size, radius, color);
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
