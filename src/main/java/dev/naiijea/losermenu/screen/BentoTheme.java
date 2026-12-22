package dev.naiijea.losermenu.screen;

import net.minecraft.client.gui.DrawContext;

/**
 * Polyfrost PolyPlus / OneClient-inspired frosted-glass design tokens blended with
 * Loser-Launcher's monochrome Monolith palette.
 */
public final class BentoTheme {
	// Fallback backdrop gradient (when 3D panorama renderer is unavailable)
	public static final int FALLBACK_TOP = 0xFF0A0D14;
	public static final int FALLBACK_MID = 0xFF101521;
	public static final int FALLBACK_BOTTOM = 0xFF07090F;

	// Atmospheric panorama scrim & subtle vignettes
	public static final int SCRIM_TINT = 0x1207090F;
	public static final int FALLBACK_BLUR_WASH = 0x2407090F;
	public static final int SCRIM_TOP = 0x7A05070C;
	public static final int SCRIM_BOTTOM = 0x8A05070C;
	public static final int SCRIM_CLEAR = 0x0005070C;
	public static final int VIGNETTE_CORNER_ALPHA = 0x0B;

	// Full-width borderless top strip & soft edge gradients
	public static final int TOP_BAR_BG = 0x8206080E;
	public static final int TOP_BAR_BG_BOTTOM = 0x5E06080E;
	public static final int TOP_BAR_HAIRLINE = 0x18FFFFFF;
	public static final int TOP_EDGE_FEATHER = 0x3E05070C;
	public static final int FOOTER_EDGE_GRADIENT = 0x9E05070C;

	// Translucent frosted-glass surfaces
	public static final int GLASS_PANEL_BG = 0x820B0D13;
	public static final int GLASS_PILL_BG = 0x5A0A0D12;
	public static final int PREVIEW_ICON_BG = 0x5A070A10;
	public static final int SUBTLE_PILL_BG = 0x18FFFFFF;
	public static final int SUBTLE_PILL_HOVER = 0x2AFFFFFF;
	public static final int NAMEPLATE_BG = 0xA40A0E16;
	public static final int GLASS_CONTROL_BG = 0x12FFFFFF;
	public static final int GLASS_CONTROL_HOVER = 0x20FFFFFF;
	public static final int GLASS_SEGMENT_TRACK = 0x4807090D;
	public static final int GLASS_SEGMENT_ACTIVE = 0x24FFFFFF;
	public static final int GLASS_SHEEN_TOP = 0x0CFFFFFF;
	public static final int GLASS_SHEEN_PILL = 0x07FFFFFF;
	public static final int GLASS_SHEEN_BOTTOM = 0x00FFFFFF;

	// Restrained hairline borders & specular highlights
	public static final int BORDER_SUBTLE = 0x12FFFFFF;
	public static final int BORDER_PANEL = 0x14FFFFFF;
	public static final int BORDER_PILL = 0x10FFFFFF;
	public static final int BORDER_SEGMENT = 0x1CFFFFFF;
	public static final int BORDER_HOVER = 0x28FFFFFF;
	public static final int BORDER_FOCUS = 0x88F5F5F7;
	public static final int SPECULAR_TOP = 0x12FFFFFF;
	public static final int SPECULAR_PILL = 0x0AFFFFFF;
	public static final int DIVIDER_SUBTLE = 0x18FFFFFF;

	// Primary CTA (crisp monochrome white/silver matching Loser-Launcher)
	public static final int CTA_BG_IDLE = 0xEBF1F3F6;
	public static final int CTA_BG_HOVER = 0xFFFFFFFF;
	public static final int CTA_TEXT = 0xFF0A0C10;
	public static final int CTA_BORDER_IDLE = 0x2EFFFFFF;
	public static final int CTA_BORDER_HOVER = 0x66FFFFFF;
	public static final int CTA_SHEEN_TOP = 0x42FFFFFF;

	// Navigation active indicator (monochrome)
	public static final int NAV_INDICATOR = 0xDCF5F5F7;

	// Quit / danger subtle hover accent
	public static final int DANGER_BG_HOVER = 0x5C991B1B;
	public static final int DANGER_BORDER_HOVER = 0x3EFCA5A5;
	public static final int DANGER_ICON_HOVER = 0xFFFECACA;

	// Status indicators
	public static final int STATUS_ONLINE = 0xE64ADE80;
	public static final int STATUS_OFFLINE = 0xE6FBBF24;

	// Typography
	public static final int TEXT_PRIMARY = 0xFFF5F6F8;
	public static final int TEXT_HOVER = 0xFFFFFFFF;
	public static final int TEXT_SECONDARY = 0xFFC0C6D0;
	public static final int TEXT_MUTED = 0xFF9098A6;

	// Stage shadow
	public static final int STAGE_SHADOW_OUTER = 0x1A000000;
	public static final int STAGE_SHADOW_INNER = 0x2E000000;

	private static final int[] SHADOW_COLORS = {
		0x18000000,
		0x10000000,
		0x09000000,
		0x04000000
	};

	private static final int[] PILL_SHADOW_COLORS = {
		0x0E000000,
		0x07000000
	};

	private static final int[] GLOW_ALPHAS = {
		0x1E,
		0x12,
		0x08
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

		// Soft vertical scrim behind the top strip and bottom bar/footer
		int topHeight = Math.max(1, (height * 24) / 100);
		context.fillGradient(0, 0, width, topHeight, SCRIM_TOP, SCRIM_CLEAR);

		int bottomHeight = Math.max(1, (height * 34) / 100);
		context.fillGradient(0, height - bottomHeight, width, height, SCRIM_CLEAR, SCRIM_BOTTOM);

		// Subtle corner vignettes so white text stays crisp over bright panorama areas
		int cornerW = Math.max(110, (width * 38) / 100);
		int cornerH = Math.max(84, (height * 34) / 100);
		drawCornerVignette(context, 0, height, cornerW, cornerH, true, true);
		drawCornerVignette(context, width, height, cornerW, cornerH, false, true);

		int topCornerW = Math.max(96, (width * 30) / 100);
		int topCornerH = Math.max(48, (height * 18) / 100);
		drawCornerVignette(context, 0, 0, topCornerW, topCornerH, true, false);
		drawCornerVignette(context, width, 0, topCornerW, topCornerH, false, false);
	}

	private static void drawCornerVignette(
		DrawContext context,
		int anchorX,
		int anchorY,
		int radiusX,
		int radiusY,
		boolean isLeft,
		boolean isBottom
	) {
		float w = Math.max(24.0f, radiusX * 0.72f);
		float h = Math.max(24.0f, radiusY * 0.72f);
		float feather = Math.max(w, h) * 0.65f;
		float x = isLeft ? anchorX - w * 0.35f : anchorX - w * 0.65f;
		float y = isBottom ? anchorY - h * 0.65f : anchorY - h * 0.35f;
		float r = Math.min(w, h) * 0.5f;
		int color = (0x36 << 24) | 0x05070C;
		SdfRenderer.drawSoftShadow(context, x, y, w, h, r, feather, color);
	}

	public static int withAlpha(int color, float alphaScale) {
		float clamped = Math.max(0.0f, Math.min(1.0f, alphaScale));
		int a = Math.round(((color >>> 24) & 0xFF) * clamped);
		return (a << 24) | (color & 0x00FFFFFF);
	}

	public static void drawTopStrip(DrawContext context, int width, int height) {
		if (width <= 0 || height <= 0) {
			return;
		}
		context.fillGradient(0, 0, width, height, TOP_BAR_BG, TOP_BAR_BG_BOTTOM);
		context.fill(0, height - 1, width, height, TOP_BAR_HAIRLINE);
		context.fillGradient(0, height, width, height + 26, TOP_EDGE_FEATHER, SCRIM_CLEAR);
	}

	public static void drawFooterEdgeGradient(DrawContext context, int width, int height) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int topY = Math.max(0, height - 46);
		context.fillGradient(0, topY, width, height, SCRIM_CLEAR, FOOTER_EDGE_GRADIENT);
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

		int a = Math.max(0, Math.min(255, Math.round(aA + (aB - aA) * clamped)));
		int r = Math.max(0, Math.min(255, Math.round(rA + (rB - rA) * clamped)));
		int g = Math.max(0, Math.min(255, Math.round(gA + (gB - gA) * clamped)));
		int b = Math.max(0, Math.min(255, Math.round(bA + (bB - bA) * clamped)));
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

		// Subtle frosted sheen clipped smoothly to the panel's rounded corners
		SdfRenderer.fillRoundedRectGradient(
			context,
			x,
			y,
			width,
			height,
			clampedRadius,
			GLASS_SHEEN_TOP,
			GLASS_SHEEN_BOTTOM
		);

		// Delicate top inner specular highlight
		if (width > clampedRadius * 2 + 2) {
			context.fill(x + clampedRadius, y + 1, x + width - clampedRadius, y + 2, specularColor);
		}

		drawRoundedBorder(context, x, y, width, height, clampedRadius, borderColor);

		if (focused) {
			drawRoundedBorder(
				context,
				x - 2,
				y - 2,
				width + 4,
				height + 4,
				clampedRadius + 2,
				SdfRenderer.focusBorderThickness(),
				BORDER_FOCUS
			);
		}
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
		int radius = clampRadius(width, height, height / 2);

		SdfRenderer.drawSoftShadow(context, x, y + 1, width, height, radius, 4.0f, 0x22000000);

		fillRoundedRect(context, x, y, width, height, radius, bgColor);

		if (height > 6) {
			SdfRenderer.fillRoundedRectGradient(
				context,
				x,
				y,
				width,
				height,
				radius,
				GLASS_SHEEN_PILL,
				GLASS_SHEEN_BOTTOM
			);
		}

		if (width > radius * 2 + 2) {
			context.fill(x + radius, y + 1, x + width - radius, y + 2, SPECULAR_PILL);
		}

		drawRoundedBorder(context, x, y, width, height, radius, borderColor);
	}

	public static void drawStatusDot(DrawContext context, int x, int y, int size, int color) {
		SdfRenderer.fillRoundedRect(context, x, y, size, size, size * 0.5f, color);
	}

	/**
	 * Draws a crisp anti-aliased wireframe cube icon representing a singleplayer world.
	 */
	public static void drawWorldIcon(DrawContext context, int cx, int cy, int color) {
		MenuIcons.draw(context, MenuIcons.IconType.WORLD, cx, cy, 16, color);
	}

	/**
	 * Draws a crisp anti-aliased globe icon representing multiplayer servers.
	 */
	public static void drawGlobeIcon(DrawContext context, int cx, int cy, int color) {
		MenuIcons.draw(context, MenuIcons.IconType.GLOBE, cx, cy, 16, color);
	}

	/**
	 * Draws a crisp anti-aliased monitor icon representing video settings.
	 */
	public static void drawVideoIcon(DrawContext context, int cx, int cy, int color) {
		MenuIcons.draw(context, MenuIcons.IconType.VIDEO, cx, cy, 12, color);
	}

	/**
	 * Draws a crisp anti-aliased speaker cone and sound waves icon representing audio settings.
	 */
	public static void drawSoundIcon(DrawContext context, int cx, int cy, int color) {
		MenuIcons.draw(context, MenuIcons.IconType.SOUND, cx, cy, 12, color);
	}

	public static void drawSoftGlow(DrawContext context, int x, int y, int width, int height, int radius, float intensity) {
		if (intensity <= 0.01f) {
			return;
		}
		float clamped = Math.max(0.0f, Math.min(1.0f, intensity));
		int alpha = Math.round(0x30 * clamped);
		if (alpha <= 0) {
			return;
		}
		SdfRenderer.drawSoftShadow(context, x, y, width, height, radius, 6.0f, (alpha << 24) | 0x00FFFFFF);
	}

	public static void drawSoftShadow(DrawContext context, int x, int y, int width, int height, int radius) {
		SdfRenderer.drawSoftShadow(context, x, y + 2, width, height, radius, 8.0f, 0x38000000);
	}

	public static void fillRoundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int r = clampRadius(width, height, radius);
		SdfRenderer.fillRoundedRect(context, x, y, width, height, r, color);
	}

	/**
	 * Draws an anti-aliased hairline rounded border using the SDF shader.
	 */
	public static void drawRoundedBorder(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		drawRoundedBorder(context, x, y, width, height, radius, SdfRenderer.hairlineThickness(), color);
	}

	/**
	 * Draws an anti-aliased rounded border with explicit thickness (in GUI pixels).
	 */
	public static void drawRoundedBorder(
		DrawContext context,
		int x,
		int y,
		int width,
		int height,
		int radius,
		float thickness,
		int color
	) {
		if (width <= 1 || height <= 1) {
			return;
		}
		int r = clampRadius(width, height, radius);
		SdfRenderer.drawRoundedBorder(context, x, y, width, height, r, thickness, color);
	}

	private static int clampRadius(int width, int height, int radius) {
		return Math.max(0, Math.min(radius, Math.min(width, height) / 2));
	}
}
