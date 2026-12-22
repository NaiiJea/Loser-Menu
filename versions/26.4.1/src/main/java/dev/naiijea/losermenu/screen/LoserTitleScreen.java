package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.User;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Constructor;

/**
 * Loser-Launcher themed title screen for Minecraft 26.4.1 (unobfuscated Fabric, Java 25).
 * Features rounded obsidian/glass panels, a pill-shaped white primary CTA button,
 * crisp geometric icons, and the bundled lush cave panorama with gradient fallback.
 */
public class LoserTitleScreen extends Screen {
	private static final String BRAND_TITLE = "LOSER";
	private static final Identifier LOGO_TEXTURE =
		Identifier.fromNamespaceAndPath(LoserMenuClient.MOD_ID, "textures/gui/loser_logo.png");
	private static final Style SANS_STYLE =
		Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(LoserMenuClient.MOD_ID, "sans")));
	private static final Style SANS_BOLD_STYLE =
		Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(LoserMenuClient.MOD_ID, "sans_bold")));

	// Monochrome obsidian/glass palette matching Loser-Launcher
	private static final int FALLBACK_TOP = 0xFF0E1722;
	private static final int FALLBACK_BOTTOM = 0xFF090C11;
	private static final int TOP_FADE = 0x5506080B;
	private static final int BOTTOM_FADE = 0x6606080B;
	private static final int CLEAR = 0x0006080B;

	private static final int PANEL_BG = 0xB8090B0E;
	private static final int TRACK_BG = 0x7006070A;
	private static final int SEGMENT_ACTIVE = 0x26FFFFFF;
	private static final int CONTROL_BG = 0x18FFFFFF;
	private static final int CONTROL_HOVER = 0x2AFFFFFF;
	private static final int BORDER_PANEL = 0x26FFFFFF;
	private static final int BORDER_SUBTLE = 0x18FFFFFF;
	private static final int BORDER_HOVER = 0x38FFFFFF;
	private static final int DIVIDER = 0x1EFFFFFF;

	private static final int CTA_IDLE = 0xF5F5F6F8;
	private static final int CTA_HOVER = 0xFFFFFFFF;
	private static final int CTA_TEXT = 0xFF090A0D;
	private static final int DANGER_HOVER = 0x66991B1B;
	private static final int DANGER_TEXT = 0xFFFECACA;

	private static final int STATUS_ONLINE = 0xE64ADE80;
	private static final int STATUS_OFFLINE = 0xE6FBBF24;
	private static final int TEXT_PRIMARY = 0xFFF5F6F8;
	private static final int TEXT_SECONDARY = 0xFFC2C6CE;
	private static final int TEXT_MUTED = 0xFF878D99;

	private static final int TOP_BAR_H = 40;
	private static final int LOGO_SIZE = 16;
	private static final int LOGO_GAP = 7;
	private static final int NAV_W = 66;
	private static final int NAV_H = 24;
	private static final int NAV_GAP = 8;
	private static final int UTIL_SIZE = 24;
	private static final int CARD_W = 244;
	private static final int PROFILE_W = 244;
	private static final int PROFILE_H = 44;
	private static final int SWITCH_H = 28;
	private static final int CTA_H = 32;

	private boolean multiplayerSelected;
	private final boolean hasModMenu;

	// Layout cache
	private int margin;
	private int navY;
	private int playTabX;
	private int modsTabX;
	private int optionsTabX;
	private int fsX;
	private int quitX;
	private int utilY;

	private int cardX;
	private int cardY;
	private int cardW;
	private int cardH;
	private int switchY;
	private int switchW;
	private int spTabX;
	private int mpTabX;
	private int ctaX;
	private int ctaY;
	private int ctaW;

	private int profileX;
	private int profileY;
	private int profileW;
	private int profileUtilY;
	private int dividerX;
	private int videoX;
	private int soundX;

	public LoserTitleScreen() {
		super(Component.literal(BRAND_TITLE));
		this.hasModMenu = FabricLoader.getInstance().isModLoaded("modmenu");
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		this.margin = Math.max(16, Math.min(28, this.width / 28));

		this.utilY = (TOP_BAR_H - UTIL_SIZE) / 2;
		this.quitX = this.width - this.margin - UTIL_SIZE;
		this.fsX = this.quitX - 6 - UTIL_SIZE;

		int tabCount = this.hasModMenu ? 3 : 2;
		int totalNavW = tabCount * NAV_W + (tabCount - 1) * NAV_GAP;
		int navX = (this.width - totalNavW) / 2;
		this.navY = (TOP_BAR_H - NAV_H) / 2;
		this.playTabX = navX;
		navX += NAV_W + NAV_GAP;
		if (this.hasModMenu) {
			this.modsTabX = navX;
			navX += NAV_W + NAV_GAP;
		} else {
			this.modsTabX = -1000;
		}
		this.optionsTabX = navX;

		int pad = 14;
		this.cardW = Math.min(CARD_W, Math.max(196, this.width - this.margin * 2));
		this.cardH = pad + SWITCH_H + 12 + 38 + 12 + CTA_H + pad;
		this.cardX = this.width - this.margin - this.cardW;
		this.cardY = this.height - 24 - this.cardH;

		this.switchY = this.cardY + pad;
		this.switchW = this.cardW - pad * 2;
		this.spTabX = this.cardX + pad + 3;
		this.mpTabX = this.cardX + pad + this.switchW / 2;

		this.ctaX = this.cardX + pad;
		this.ctaY = this.cardY + this.cardH - pad - CTA_H;
		this.ctaW = this.switchW;

		this.profileW = Math.min(PROFILE_W, Math.max(160, this.cardX - this.margin - 16));
		this.profileX = this.margin;
		this.profileY = this.cardY + this.cardH - PROFILE_H;
		this.profileUtilY = this.profileY + (PROFILE_H - UTIL_SIZE) / 2;
		this.dividerX = this.profileX + this.profileW - 64;
		this.videoX = this.dividerX + 7;
		this.soundX = this.videoX + UTIL_SIZE + 2;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		try {
			this.extractPanorama(graphics);
		} catch (RuntimeException e) {
			graphics.fillGradient(0, 0, this.width, this.height, FALLBACK_TOP, FALLBACK_BOTTOM);
		}
		graphics.fillGradient(0, 0, this.width, TOP_BAR_H + 24, TOP_FADE, CLEAR);
		graphics.fillGradient(0, this.height - 52, this.width, this.height, CLEAR, BOTTOM_FADE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		this.extractBackground(graphics);

		int mouseX = (int) this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
		int mouseY = (int) this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());

		this.renderTopBar(graphics, mouseX, mouseY);
		this.renderPlayCard(graphics, mouseX, mouseY);
		this.renderProfileCard(graphics, mouseX, mouseY);
		this.renderFooter(graphics);
		super.extractRenderState(graphics);
	}

	private void renderTopBar(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int logoY = (TOP_BAR_H - LOGO_SIZE) / 2;
		g.blit(GuiPipeline.TEXTURED, LOGO_TEXTURE, this.margin, logoY, 0.0f, 0.0f, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE);

		int titleX = this.margin + LOGO_SIZE + LOGO_GAP;
		int titleY = (TOP_BAR_H - this.font.lineHeight) / 2 + 1;
		g.text(this.font, bold(BRAND_TITLE), titleX, titleY, TEXT_PRIMARY, false);

		drawNavTab(g, "Play", this.playTabX, this.navY, true, hit(mouseX, mouseY, this.playTabX, this.navY, NAV_W, NAV_H));
		if (this.hasModMenu) {
			drawNavTab(g, "Mods", this.modsTabX, this.navY, false, hit(mouseX, mouseY, this.modsTabX, this.navY, NAV_W, NAV_H));
		}
		drawNavTab(g, "Options", this.optionsTabX, this.navY, false, hit(mouseX, mouseY, this.optionsTabX, this.navY, NAV_W, NAV_H));

		boolean fsHover = hit(mouseX, mouseY, this.fsX, this.utilY, UTIL_SIZE, UTIL_SIZE);
		if (fsHover) {
			fillRoundedRect(g, this.fsX, this.utilY, UTIL_SIZE, UTIL_SIZE, 6, CONTROL_HOVER);
		}
		drawFullscreenIcon(g, this.fsX + UTIL_SIZE / 2, this.utilY + UTIL_SIZE / 2, fsHover ? TEXT_PRIMARY : TEXT_SECONDARY);

		boolean qHover = hit(mouseX, mouseY, this.quitX, this.utilY, UTIL_SIZE, UTIL_SIZE);
		if (qHover) {
			fillRoundedRect(g, this.quitX, this.utilY, UTIL_SIZE, UTIL_SIZE, 6, DANGER_HOVER);
		}
		drawCloseIcon(g, this.quitX + UTIL_SIZE / 2, this.utilY + UTIL_SIZE / 2, qHover ? DANGER_TEXT : TEXT_SECONDARY);
	}

	private void drawNavTab(GuiGraphicsExtractor g, String label, int x, int y, boolean active, boolean hovered) {
		int color = active ? TEXT_PRIMARY : (hovered ? TEXT_PRIMARY : TEXT_SECONDARY);
		Component comp = sans(label);
		int tw = this.font.width(comp);
		int tx = x + (NAV_W - tw) / 2;
		int ty = y + (NAV_H - this.font.lineHeight) / 2 + 1;
		g.text(this.font, comp, tx, ty, color, false);
		if (active) {
			fillRoundedRect(g, tx, ty + this.font.lineHeight + 2, tw, 2, 1, TEXT_PRIMARY);
		}
	}

	private void renderPlayCard(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		drawGlassCard(g, this.cardX, this.cardY, this.cardW, this.cardH, 14, PANEL_BG, BORDER_PANEL);

		int trackX = this.cardX + 14;
		fillRoundedRect(g, trackX, this.switchY, this.switchW, SWITCH_H, 8, TRACK_BG);

		int halfW = (this.switchW - 6) / 2;
		int segH = SWITCH_H - 6;
		boolean spHover = hit(mouseX, mouseY, this.spTabX, this.switchY + 3, halfW, segH);
		boolean mpHover = hit(mouseX, mouseY, this.mpTabX, this.switchY + 3, halfW, segH);

		if (!this.multiplayerSelected) {
			fillRoundedRect(g, this.spTabX, this.switchY + 3, halfW, segH, 6, SEGMENT_ACTIVE);
		} else if (spHover) {
			fillRoundedRect(g, this.spTabX, this.switchY + 3, halfW, segH, 6, CONTROL_BG);
		}
		if (this.multiplayerSelected) {
			fillRoundedRect(g, this.mpTabX, this.switchY + 3, halfW, segH, 6, SEGMENT_ACTIVE);
		} else if (mpHover) {
			fillRoundedRect(g, this.mpTabX, this.switchY + 3, halfW, segH, 6, CONTROL_BG);
		}

		drawCenteredText(g, sans("Singleplayer"), this.spTabX + halfW / 2, this.switchY + 3 + (segH - this.font.lineHeight) / 2 + 1, !this.multiplayerSelected ? TEXT_PRIMARY : TEXT_MUTED);
		drawCenteredText(g, sans("Multiplayer"), this.mpTabX + halfW / 2, this.switchY + 3 + (segH - this.font.lineHeight) / 2 + 1, this.multiplayerSelected ? TEXT_PRIMARY : TEXT_MUTED);

		int rowY = this.switchY + SWITCH_H + 12;
		int iconBox = 38;
		fillRoundedRect(g, trackX, rowY, iconBox, iconBox, 10, CONTROL_BG);
		if (this.multiplayerSelected) {
			drawGlobeIcon(g, trackX + iconBox / 2, rowY + iconBox / 2, TEXT_PRIMARY);
		} else {
			drawCubeIcon(g, trackX + iconBox / 2, rowY + iconBox / 2, TEXT_PRIMARY);
		}

		int textX = trackX + iconBox + 12;
		int textY = rowY + (iconBox - (this.font.lineHeight * 2 + 3)) / 2 + 1;
		g.text(this.font, bold(this.multiplayerSelected ? "Multiplayer" : "Singleplayer"), textX, textY, TEXT_PRIMARY, false);
		g.text(this.font, sans(this.multiplayerSelected ? "Servers & PvP" : "Local worlds"), textX, textY + this.font.lineHeight + 3, TEXT_MUTED, false);

		// True white pill primary action button
		boolean ctaHover = hit(mouseX, mouseY, this.ctaX, this.ctaY, this.ctaW, CTA_H);
		fillRoundedRect(g, this.ctaX, this.ctaY, this.ctaW, CTA_H, CTA_H / 2, ctaHover ? CTA_HOVER : CTA_IDLE);

		Component ctaText = bold(this.multiplayerSelected ? "Servers" : "Play");
		int triW = 7;
		int gap = 7;
		int labelW = this.font.width(ctaText);
		int groupX = this.ctaX + (this.ctaW - (triW + gap + labelW)) / 2;
		drawPlayTriangle(g, groupX, this.ctaY + CTA_H / 2, CTA_TEXT);
		g.text(this.font, ctaText, groupX + triW + gap, this.ctaY + (CTA_H - this.font.lineHeight) / 2 + 1, CTA_TEXT, false);
	}

	private void renderProfileCard(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		drawGlassCard(g, this.profileX, this.profileY, this.profileW, PROFILE_H, 12, PANEL_BG, BORDER_PANEL);

		User user = this.minecraft.getUser();
		String name = user != null && user.getName() != null && !user.getName().isBlank() ? user.getName() : "Player";
		boolean online = user != null && user.getAccessToken() != null && !user.getAccessToken().isBlank() && !"0".equals(user.getAccessToken());

		// Rounded avatar badge with user initial
		int avatarSize = 24;
		int avatarX = this.profileX + 10;
		int avatarY = this.profileY + (PROFILE_H - avatarSize) / 2;
		fillRoundedRect(g, avatarX, avatarY, avatarSize, avatarSize, 5, CONTROL_HOVER);
		String initial = name.substring(0, 1).toUpperCase();
		drawCenteredText(g, bold(initial), avatarX + avatarSize / 2, avatarY + (avatarSize - this.font.lineHeight) / 2 + 1, TEXT_PRIMARY);

		// Status dot
		fillRoundedRect(g, avatarX + avatarSize - 5, avatarY + avatarSize - 5, 6, 6, 3, online ? STATUS_ONLINE : STATUS_OFFLINE);

		int textX = avatarX + avatarSize + 10;
		int textY = this.profileY + (PROFILE_H - (this.font.lineHeight * 2 + 2)) / 2 + 1;
		int maxTextW = Math.max(24, this.dividerX - 8 - textX);
		String trimmed = this.font.plainSubstrByWidth(name, maxTextW);
		g.text(this.font, bold(trimmed), textX, textY, TEXT_PRIMARY, false);
		g.text(this.font, sans(online ? "Online" : "Offline"), textX, textY + this.font.lineHeight + 2, TEXT_MUTED, false);

		// Hairline divider
		int divTop = this.profileY + (PROFILE_H - 18) / 2;
		g.fill(this.dividerX, divTop, this.dividerX + 1, divTop + 18, DIVIDER);

		boolean vHover = hit(mouseX, mouseY, this.videoX, this.profileUtilY, UTIL_SIZE, UTIL_SIZE);
		if (vHover) {
			fillRoundedRect(g, this.videoX, this.profileUtilY, UTIL_SIZE, UTIL_SIZE, 6, CONTROL_HOVER);
		}
		drawMonitorIcon(g, this.videoX + UTIL_SIZE / 2, this.profileUtilY + UTIL_SIZE / 2, vHover ? TEXT_PRIMARY : TEXT_SECONDARY);

		boolean sHover = hit(mouseX, mouseY, this.soundX, this.profileUtilY, UTIL_SIZE, UTIL_SIZE);
		if (sHover) {
			fillRoundedRect(g, this.soundX, this.profileUtilY, UTIL_SIZE, UTIL_SIZE, 6, CONTROL_HOVER);
		}
		drawSpeakerIcon(g, this.soundX + UTIL_SIZE / 2, this.profileUtilY + UTIL_SIZE / 2, sHover ? TEXT_PRIMARY : TEXT_SECONDARY);
	}

	private void renderFooter(GuiGraphicsExtractor g) {
		int y = this.height - 13;
		String left = "LOSER  \u00B7  Fabric " + SharedConstants.getCurrentVersion().name();
		String right = "Not affiliated with Mojang AB";
		g.text(this.font, sans(left), this.margin, y, TEXT_MUTED, false);
		int rw = this.font.width(sans(right));
		if (this.margin + 150 < this.width - this.margin - rw) {
			g.text(this.font, sans(right), this.width - this.margin - rw, y, TEXT_MUTED, false);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (!event.isLeftMouse()) {
			return super.mouseClicked(event, doubled);
		}
		int mx = (int) event.x();
		int my = (int) event.y();

		if (this.hasModMenu && hit(mx, my, this.modsTabX, this.navY, NAV_W, NAV_H)) {
			openModMenu();
			return true;
		}
		if (hit(mx, my, this.optionsTabX, this.navY, NAV_W, NAV_H)) {
			this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options));
			return true;
		}
		if (hit(mx, my, this.fsX, this.utilY, UTIL_SIZE, UTIL_SIZE)) {
			boolean next = !Boolean.TRUE.equals(this.minecraft.options.fullscreen().get());
			this.minecraft.options.fullscreen().set(next);
			this.minecraft.getWindow().setFullscreen(next);
			return true;
		}
		if (hit(mx, my, this.quitX, this.utilY, UTIL_SIZE, UTIL_SIZE)) {
			this.minecraft.stop();
			return true;
		}

		int halfW = (this.switchW - 6) / 2;
		int segH = SWITCH_H - 6;
		if (hit(mx, my, this.spTabX, this.switchY + 3, halfW, segH)) {
			this.multiplayerSelected = false;
			return true;
		}
		if (hit(mx, my, this.mpTabX, this.switchY + 3, halfW, segH)) {
			this.multiplayerSelected = true;
			return true;
		}

		if (hit(mx, my, this.ctaX, this.ctaY, this.ctaW, CTA_H)) {
			if (this.multiplayerSelected) {
				this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
			} else {
				this.minecraft.gui.setScreen(new SelectWorldScreen(this));
			}
			return true;
		}

		if (hit(mx, my, this.videoX, this.profileUtilY, UTIL_SIZE, UTIL_SIZE)) {
			this.minecraft.gui.setScreen(new VideoSettingsScreen(this, this.minecraft, this.minecraft.options));
			return true;
		}
		if (hit(mx, my, this.soundX, this.profileUtilY, UTIL_SIZE, UTIL_SIZE)) {
			this.minecraft.gui.setScreen(new SoundOptionsScreen(this, this.minecraft.options));
			return true;
		}

		return super.mouseClicked(event, doubled);
	}

	private void openModMenu() {
		try {
			Class<?> cls = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
			Constructor<?> ctor = cls.getConstructor(Screen.class);
			this.minecraft.gui.setScreen((Screen) ctor.newInstance(this));
		} catch (ReflectiveOperationException e) {
			LoserMenuClient.LOGGER.warn("Failed to open ModMenu screen.", e);
		}
	}

	private void drawCenteredText(GuiGraphicsExtractor g, Component text, int cx, int y, int color) {
		g.text(this.font, text, cx - this.font.width(text) / 2, y, color, false);
	}

	private static void drawGlassCard(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int bg, int border) {
		fillRoundedRect(g, x, y, w, h, r, bg);
		// Subtle 1px hairline border following the rounded corners
		g.fill(x + r, y, x + w - r, y + 1, border);
		g.fill(x + r, y + h - 1, x + w - r, y + h, border);
		g.fill(x, y + r, x + 1, y + h - r, border);
		g.fill(x + w - 1, y + r, x + w, y + h - r, border);
		for (int i = 0; i < r; i++) {
			int dy = r - i;
			int inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			int prevInset = i == 0 ? r : r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - (dy + 1) * (dy + 1))));
			int start = Math.min(inset, prevInset);
			int end = Math.max(inset, prevInset) + 1;
			g.fill(x + start, y + i, x + end, y + i + 1, border);
			g.fill(x + w - end, y + i, x + w - start, y + i + 1, border);
			g.fill(x + start, y + h - 1 - i, x + end, y + h - i, border);
			g.fill(x + w - end, y + h - 1 - i, x + w - start, y + h - i, border);
		}
	}

	private static void fillRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) {
			return;
		}
		int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
		if (r == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		g.fill(x, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r; i++) {
			double dy = (r - 0.5) - i;
			int inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
		}
	}

	private static void drawPlayTriangle(GuiGraphicsExtractor g, int x, int cy, int color) {
		g.fill(x, cy - 4, x + 2, cy + 4, color);
		g.fill(x + 2, cy - 3, x + 4, cy + 3, color);
		g.fill(x + 4, cy - 2, x + 6, cy + 2, color);
		g.fill(x + 6, cy - 1, x + 7, cy + 1, color);
	}

	private static void drawFullscreenIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
		g.fill(cx - 4, cy - 4, cx - 1, cy - 3, color);
		g.fill(cx - 4, cy - 4, cx - 3, cy - 1, color);
		g.fill(cx + 1, cy - 4, cx + 4, cy - 3, color);
		g.fill(cx + 3, cy - 4, cx + 4, cy - 1, color);
		g.fill(cx - 4, cy + 3, cx - 1, cy + 4, color);
		g.fill(cx - 4, cy + 1, cx - 3, cy + 4, color);
		g.fill(cx + 1, cy + 3, cx + 4, cy + 4, color);
		g.fill(cx + 3, cy + 1, cx + 4, cy + 4, color);
	}

	private static void drawCloseIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
		for (int i = -3; i <= 3; i++) {
			g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
			g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
		}
	}

	private static void drawMonitorIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
		g.fill(cx - 5, cy - 4, cx + 5, cy - 3, color);
		g.fill(cx - 5, cy + 1, cx + 5, cy + 2, color);
		g.fill(cx - 5, cy - 3, cx - 4, cy + 1, color);
		g.fill(cx + 4, cy - 3, cx + 5, cy + 1, color);
		g.fill(cx - 1, cy + 2, cx + 1, cy + 4, color);
		g.fill(cx - 3, cy + 3, cx + 3, cy + 4, color);
	}

	private static void drawSpeakerIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
		g.fill(cx - 4, cy - 2, cx - 2, cy + 2, color);
		g.fill(cx - 2, cy - 3, cx - 1, cy + 3, color);
		g.fill(cx - 1, cy - 4, cx, cy + 4, color);
		g.fill(cx + 2, cy - 2, cx + 3, cy + 2, color);
		g.fill(cx + 4, cy - 3, cx + 5, cy + 3, color);
	}

	private static void drawCubeIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
		// Minimalist isometric wireframe cube
		g.fill(cx - 5, cy - 3, cx - 4, cy + 3, color);
		g.fill(cx + 4, cy - 3, cx + 5, cy + 3, color);
		for (int i = 0; i <= 4; i++) {
			g.fill(cx - i, cy - 6 + i / 2, cx - i + 1, cy - 5 + i / 2, color);
			g.fill(cx + i, cy - 6 + i / 2, cx + i + 1, cy - 5 + i / 2, color);
			g.fill(cx - i, cy + 5 - i / 2, cx - i + 1, cy + 6 - i / 2, color);
			g.fill(cx + i, cy + 5 - i / 2, cx + i + 1, cy + 6 - i / 2, color);
		}
		g.fill(cx, cy, cx + 1, cy + 5, color);
	}

	private static void drawGlobeIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
		g.fill(cx - 3, cy - 5, cx + 3, cy - 4, color);
		g.fill(cx - 3, cy + 4, cx + 3, cy + 5, color);
		g.fill(cx - 5, cy - 3, cx - 4, cy + 3, color);
		g.fill(cx + 4, cy - 3, cx + 5, cy + 3, color);
		g.fill(cx - 4, cy - 4, cx - 3, cy - 3, color);
		g.fill(cx + 3, cy - 4, cx + 4, cy - 3, color);
		g.fill(cx - 4, cy + 3, cx - 3, cy + 4, color);
		g.fill(cx + 3, cy + 3, cx + 4, cy + 4, color);
		g.fill(cx - 4, cy, cx + 4, cy + 1, color);
		g.fill(cx, cy - 4, cx + 1, cy + 4, color);
	}

	private static Component sans(String text) {
		return Component.literal(text).setStyle(SANS_STYLE);
	}

	private static Component bold(String text) {
		return Component.literal(text).setStyle(SANS_BOLD_STYLE);
	}

	private static boolean hit(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
