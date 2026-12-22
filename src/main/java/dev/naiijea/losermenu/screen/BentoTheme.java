package dev.naiijea.losermenu.screen;

import net.minecraft.client.gui.DrawContext;

/**
 * Shared monochrome obsidian/glass design tokens and layout metrics matching
 * Loser-Launcher's visual language across all custom menu screens.
 */
public final class BentoTheme {
	// Atmospheric fallback backdrop gradient (when panorama/world renderer is unavailable)
	public static final int FALLBACK_TOP = 0xFF1A2538;
	public static final int FALLBACK_MID = 0xFF24344D;
	public static final int FALLBACK_BOTTOM = 0xFF111826;

	// Atmospheric contrast fades (neutral obsidian)
	public static final int FALLBACK_BLUR_WASH = 0x1608090C;
	public static final int TOP_FADE_START = 0x4806080B;
	public static final int SCRIM_BOTTOM = 0x5007080A;
	public static final int SCRIM_CLEAR = 0x0007080A;

	// Soft bottom edge gradient
	public static final int FOOTER_EDGE_GRADIENT = 0x5807080A;

	// Monochrome/frosted startup launch veil
	public static final int LAUNCH_VEIL_BASE = 0xFF07080A;
	public static final int LAUNCH_VEIL_FROST_TOP = 0x18FFFFFF;
	public static final int LAUNCH_VEIL_FROST_BOTTOM = 0x00FFFFFF;

	// Deep translucent obsidian frosted-glass surfaces
	public static final int GLASS_PANEL_BG = 0xAD090B0E;
	public static final int PREVIEW_ICON_BG = 0x1AFFFFFF;
	public static final int SUBTLE_PILL_HOVER = 0x1EFFFFFF;
	public static final int NAMEPLATE_BG = 0xA8090B0E;
	public static final int GLASS_CONTROL_BG = 0x14FFFFFF;
	public static final int GLASS_CONTROL_HOVER = 0x24FFFFFF;
	public static final int LIST_ROW_SELECTED_BG = 0x2AFFFFFF;
	public static final int GLASS_SEGMENT_TRACK = 0x6606070A;
	public static final int GLASS_SEGMENT_ACTIVE = 0x26FFFFFF;
	public static final int SEGMENT_ACTIVE_HOVER = 0x34FFFFFF;
	public static final int GLASS_SHEEN_TOP = 0x0AFFFFFF;
	public static final int GLASS_SHEEN_BOTTOM = 0x00FFFFFF;

	// Restrained hairline borders
	public static final int BORDER_SUBTLE = 0x16FFFFFF;
	public static final int BORDER_PANEL = 0x22FFFFFF;
	public static final int BORDER_PILL = 0x1EFFFFFF;
	public static final int BORDER_HOVER = 0x34FFFFFF;
	public static final int BORDER_FOCUS = 0x99F5F6F8;
	public static final int DIVIDER_SUBTLE = 0x1CFFFFFF;

	// Primary CTA (crisp monochrome white pill with dark text/icon matching Loser-Launcher)
	public static final int CTA_BG_IDLE = 0xF5F5F6F8;
	public static final int CTA_BG_HOVER = 0xFFFFFFFF;
	public static final int CTA_BG_PRESS = 0xFFE2E5EA;
	public static final int CTA_TEXT = 0xFF090A0D;
	public static final int CTA_BORDER_IDLE = 0x33FFFFFF;
	public static final int CTA_BORDER_HOVER = 0x66FFFFFF;
	public static final int CTA_SHEEN_TOP = 0x30FFFFFF;

	// Navigation active indicator (crisp pure white underline)
	public static final int NAV_INDICATOR = 0xFFF5F6F8;

	// Quit / danger subtle hover accent
	public static final int DANGER_BG_HOVER = 0x5C991B1B;
	public static final int DANGER_BORDER_HOVER = 0x3EFCA5A5;
	public static final int DANGER_ICON_HOVER = 0xFFFECACA;

	// Status & utility accents
	public static final int STATUS_ONLINE = 0xE64ADE80;
	public static final int STATUS_OFFLINE = 0xE6FBBF24;
	public static final int SCROLLBAR_THUMB = 0x42FFFFFF;
	public static final int AVATAR_DOT_HALO = 0xD9090B0E;
	public static final int AVATAR_FADE_MASK = 0xFF090B0E;

	// Typography
	public static final int TEXT_PRIMARY = 0xFFF5F6F8;
	public static final int TEXT_HOVER = 0xFFFFFFFF;
	public static final int TEXT_SECONDARY = 0xFFB8BDC7;
	public static final int TEXT_MUTED = 0xFF878D99;

	// Fixed shared layout dimensions (no dynamic resizing on hover/tab switch)
	public static final int TOP_BAR_HEIGHT = 40;
	public static final int BRAND_MARK_SIZE = 16;
	public static final int BRAND_MARK_GAP = 7;
	public static final int UTILITY_BUTTON_SIZE = 24;
	public static final int NAV_TAB_HEIGHT = 24;
	public static final int NAV_TAB_WIDTH = 72;
	public static final int NAV_GAP = 8;

	public static final int PANEL_RADIUS = 14;
	public static final int CLUSTER_RADIUS = 12;
	public static final int CARD_OPTION_RADIUS = 10;
	public static final int CONTROL_RADIUS = 6;

	public static final int PLAY_CARD_WIDTH = 244;
	public static final int ALL_ITEMS_BUTTON_WIDTH = 94;
	public static final int PROFILE_CLUSTER_WIDTH = 244;
	public static final int CLUSTER_HEIGHT = 44;

	public static final int PLAY_SCREEN_CARD_WIDTH = 520;
	public static final int PLAY_SCREEN_CARD_HEIGHT = 344;

	public static final int SETTINGS_SCREEN_CARD_WIDTH = 468;
	public static final int OPTION_CARD_HEIGHT = 48;
	public static final int OPTION_CARD_GAP = 10;

	public static final int BACK_BUTTON_WIDTH = 66;
	public static final int BACK_BUTTON_HEIGHT = 22;
	public static final int PRIMARY_ACTION_WIDTH = 104;
	public static final int PRIMARY_ACTION_HEIGHT = 28;
	public static final int SECONDARY_ACTION_WIDTH = 86;
	public static final int REFRESH_ACTION_WIDTH = 68;
	public static final int VANILLA_LINK_WIDTH = 114;
	public static final int SWITCH_TRACK_WIDTH = 220;

	// Stage shadow
	public static final int STAGE_SHADOW_OUTER = 0x22000000;
	public static final int STAGE_SHADOW_INNER = 0x3E000000;

	private BentoTheme() {
	}

	public static void drawFallbackBackdrop(DrawContext context, int width, int height) {
		int midY = Math.max(1, height / 2);
		MenuRenderAdapter.fillGradient(context, 0, 0, width, midY, FALLBACK_TOP, FALLBACK_MID);
		MenuRenderAdapter.fillGradient(context, 0, midY, width, height, FALLBACK_MID, FALLBACK_BOTTOM);
	}

	public static void drawPanoramaScrim(DrawContext context, int width, int height) {
		int bottomHeight = Math.max(1, (height * 22) / 100);
		MenuRenderAdapter.fillGradient(context, 0, height - bottomHeight, width, height, SCRIM_CLEAR, SCRIM_BOTTOM);
	}

	public static int withAlpha(int color, float alphaScale) {
		float clamped = Math.max(0.0f, Math.min(1.0f, alphaScale));
		int a = Math.round(((color >>> 24) & 0xFF) * clamped);
		return (a << 24) | (color & 0x00FFFFFF);
	}

	public static void drawTopStrip(DrawContext context, int width, int height, float alpha) {
		if (width <= 0 || height <= 0 || alpha <= 0.01f) {
			return;
		}
		int fadeHeight = Math.max(height + 24, 60);
		MenuRenderAdapter.fillGradient(context, 0, 0, width, fadeHeight, withAlpha(TOP_FADE_START, alpha), SCRIM_CLEAR);
	}

	public static void drawFooterEdgeGradient(DrawContext context, int width, int height, float alpha) {
		if (width <= 0 || height <= 0 || alpha <= 0.01f) {
			return;
		}
		int topY = Math.max(0, height - 46);
		MenuRenderAdapter.fillGradient(context, 0, topY, width, height, SCRIM_CLEAR, withAlpha(FOOTER_EDGE_GRADIENT, alpha));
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
		boolean focused,
		float alpha
	) {
		if (alpha <= 0.01f) {
			return;
		}
		int clampedRadius = clampRadius(width, height, radius);

		drawSoftShadow(context, x, y, width, height, clampedRadius, alpha);
		fillRoundedRect(context, x, y, width, height, clampedRadius, withAlpha(bgColor, alpha));

		SdfRenderer.fillRoundedRectGradient(
			context,
			x,
			y,
			width,
			height,
			clampedRadius,
			withAlpha(GLASS_SHEEN_TOP, alpha),
			GLASS_SHEEN_BOTTOM
		);

		drawRoundedBorder(context, x, y, width, height, clampedRadius, withAlpha(borderColor, alpha));

		if (focused) {
			drawRoundedBorder(
				context,
				x - 2,
				y - 2,
				width + 4,
				height + 4,
				clampedRadius + 2,
				SdfRenderer.focusBorderThickness(),
				withAlpha(BORDER_FOCUS, alpha)
			);
		}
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

	public static void drawSoftShadow(DrawContext context, int x, int y, int width, int height, int radius, float alpha) {
		if (alpha <= 0.01f) {
			return;
		}
		SdfRenderer.drawSoftShadow(context, x, y + 2, width, height, radius, 8.0f, withAlpha(0x38000000, alpha));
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
