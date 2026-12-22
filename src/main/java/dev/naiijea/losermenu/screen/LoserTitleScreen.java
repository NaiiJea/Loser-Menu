package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;

import java.lang.reflect.Constructor;

/**
 * Polyfrost PolyPlus / OneClient-inspired main menu replacing the vanilla TitleScreen.
 */
public class LoserTitleScreen extends Screen {
	private enum PlayMode {
		SINGLEPLAYER,
		MULTIPLAYER
	}

	private static final int TOP_BAR_HEIGHT = 40;
	private static final int PLAY_CARD_HEIGHT = 112;
	private static final int STATUS_PILL_HEIGHT = 24;
	private static final int PANEL_RADIUS = 10;
	private static final int CARD_PADDING = 14;
	private static final int SWITCH_TRACK_HEIGHT = 28;
	private static final int CTA_HEIGHT = 32;
	private static final int UTILITY_BUTTON_SIZE = 24;

	private PlayMode playMode = PlayMode.SINGLEPLAYER;
	private boolean hasModMenu;

	// Layout coordinates cached for rendering chrome
	private int margin;
	private int rightDividerX;

	private int playCardX;
	private int playCardY;
	private int playCardWidth;
	private int switchTrackX;
	private int switchTrackY;
	private int switchTrackWidth;
	private int infoLineY;

	private int statusPillX;
	private int statusPillY;
	private int footerY;

	private GlassButtonWidget singleplayerTab;
	private GlassButtonWidget multiplayerTab;
	private GlassButtonWidget playButton;

	public LoserTitleScreen() {
		super(Text.literal("Loser Menu"));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		this.hasModMenu = FabricLoader.getInstance().isModLoaded("modmenu");
		this.margin = Math.max(16, Math.min(28, this.width / 28));

		// Full-width 3-zone top strip layout: Left brand | Center nav | Right utility + quit
		String brandText = "LOSER MENU";
		int brandWidth = MenuFonts.boldWidth(this.textRenderer, brandText);
		int brandRight = this.margin + brandWidth;

		// Right zone: [Fullscreen] | [Quit]
		int quitX = this.width - this.margin - UTILITY_BUTTON_SIZE;
		int utilY = (TOP_BAR_HEIGHT - UTILITY_BUTTON_SIZE) / 2;
		this.rightDividerX = quitX - 7;
		int fullscreenX = this.rightDividerX - 6 - UTILITY_BUTTON_SIZE;

		// Center zone: Play, optional Mods, Options
		int navHeight = 24;
		int navY = (TOP_BAR_HEIGHT - navHeight) / 2;
		int navGap = 10;

		Text playLabel = Text.literal("Play");
		Text modsLabel = Text.literal("Mods");
		Text optionsLabel = Text.translatable("menu.options");

		int playTabWidth = MenuFonts.width(this.textRenderer, playLabel) + 18;
		int modsTabWidth = this.hasModMenu ? MenuFonts.width(this.textRenderer, modsLabel) + 18 : 0;
		int optionsTabWidth = MenuFonts.width(this.textRenderer, optionsLabel) + 18;

		int totalNavWidth = playTabWidth + navGap + optionsTabWidth + (this.hasModMenu ? modsTabWidth + navGap : 0);
		int minNavX = brandRight + 12;
		int maxNavX = Math.max(minNavX, fullscreenX - 12 - totalNavWidth);
		int navX = Math.max(minNavX, Math.min(maxNavX, (this.width - totalNavWidth) / 2));

		this.addDrawableChild(new GlassButtonWidget(
			navX,
			navY,
			playTabWidth,
			navHeight,
			playLabel,
			GlassButtonWidget.Variant.NAV_TAB,
			true,
			null,
			() -> {
				if (this.playButton != null) {
					this.setFocused(this.playButton);
				}
			}
		));
		navX += playTabWidth + navGap;

		if (this.hasModMenu) {
			this.addDrawableChild(new GlassButtonWidget(
				navX,
				navY,
				modsTabWidth,
				navHeight,
				modsLabel,
				GlassButtonWidget.Variant.NAV_TAB,
				false,
				null,
				this::openModMenuScreen
			));
			navX += modsTabWidth + navGap;
		}

		this.addDrawableChild(new GlassButtonWidget(
			navX,
			navY,
			optionsTabWidth,
			navHeight,
			optionsLabel,
			GlassButtonWidget.Variant.NAV_TAB,
			false,
			null,
			() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
		));

		GlassButtonWidget fullscreenButton = new GlassButtonWidget(
			fullscreenX,
			utilY,
			UTILITY_BUTTON_SIZE,
			UTILITY_BUTTON_SIZE,
			Text.empty(),
			GlassButtonWidget.Variant.ICON_UTILITY,
			false,
			null,
			this::toggleFullscreen
		);
		fullscreenButton.setTooltip(Tooltip.of(Text.literal("Toggle Fullscreen")));
		this.addDrawableChild(fullscreenButton);

		GlassButtonWidget quitButton = new GlassButtonWidget(
			quitX,
			utilY,
			UTILITY_BUTTON_SIZE,
			UTILITY_BUTTON_SIZE,
			Text.literal("×"),
			GlassButtonWidget.Variant.DANGER_COMPACT,
			false,
			null,
			() -> this.client.scheduleStop()
		);
		quitButton.setTooltip(Tooltip.of(Text.translatable("menu.quit")));
		this.addDrawableChild(quitButton);

		// Footer & bottom-right floating play card geometry
		this.footerY = this.height - 15;
		this.playCardWidth = Math.min(256, Math.max(204, (int) (this.width * 0.34f)));
		this.playCardX = this.width - this.margin - this.playCardWidth;
		this.playCardY = Math.max(TOP_BAR_HEIGHT + 12, this.footerY - 12 - PLAY_CARD_HEIGHT);

		// Segmented switcher inside play card with airy padding
		this.switchTrackX = this.playCardX + CARD_PADDING;
		this.switchTrackY = this.playCardY + CARD_PADDING;
		this.switchTrackWidth = this.playCardWidth - CARD_PADDING * 2;

		int segPad = 3;
		int segWidth = (this.switchTrackWidth - segPad * 2) / 2;
		int segRightWidth = this.switchTrackWidth - segPad * 2 - segWidth;
		int segHeight = SWITCH_TRACK_HEIGHT - segPad * 2;

		this.singleplayerTab = new GlassButtonWidget(
			this.switchTrackX + segPad,
			this.switchTrackY + segPad,
			segWidth,
			segHeight,
			Text.translatable("menu.singleplayer"),
			GlassButtonWidget.Variant.SEGMENT,
			this.playMode == PlayMode.SINGLEPLAYER,
			null,
			() -> this.setPlayMode(PlayMode.SINGLEPLAYER)
		);
		this.multiplayerTab = new GlassButtonWidget(
			this.switchTrackX + segPad + segWidth,
			this.switchTrackY + segPad,
			segRightWidth,
			segHeight,
			Text.translatable("menu.multiplayer"),
			GlassButtonWidget.Variant.SEGMENT,
			this.playMode == PlayMode.MULTIPLAYER,
			null,
			() -> this.setPlayMode(PlayMode.MULTIPLAYER)
		);
		this.addDrawableChild(this.singleplayerTab);
		this.addDrawableChild(this.multiplayerTab);

		this.infoLineY = this.switchTrackY + SWITCH_TRACK_HEIGHT + 8;

		int ctaY = this.playCardY + PLAY_CARD_HEIGHT - CARD_PADDING - CTA_HEIGHT;
		this.playButton = new GlassButtonWidget(
			this.playCardX + CARD_PADDING,
			ctaY,
			this.playCardWidth - CARD_PADDING * 2,
			CTA_HEIGHT,
			this.getPrimaryCtaText(),
			GlassButtonWidget.Variant.PRIMARY,
			false,
			"→",
			this::launchSelectedMode
		);
		this.addDrawableChild(this.playButton);

		// Bottom-left subtle utility status pill
		this.statusPillX = this.margin;
		this.statusPillY = this.playCardY + PLAY_CARD_HEIGHT - STATUS_PILL_HEIGHT;

		// Right / center-right 3D player model stage grounded above the Play card
		int availableAboveCard = this.playCardY - TOP_BAR_HEIGHT - 16;
		int stageX;
		int stageY;
		int stageWidth;
		int stageHeight;

		if (availableAboveCard >= 84) {
			stageHeight = Math.min(196, availableAboveCard);
			stageWidth = Math.min(this.playCardWidth, Math.max(96, (int) (stageHeight * 0.90f)));
			stageX = this.playCardX + (this.playCardWidth - stageWidth) / 2;
			stageY = this.playCardY - 6 - stageHeight;
		} else {
			int availableHeight = Math.max(90, this.statusPillY - TOP_BAR_HEIGHT - 10);
			stageHeight = Math.min(144, availableHeight);
			stageWidth = Math.min(130, Math.max(84, (int) (stageHeight * 0.8f)));
			stageX = Math.max(this.margin, this.playCardX - stageWidth - 16);
			stageY = TOP_BAR_HEIGHT + Math.max(4, (this.statusPillY - TOP_BAR_HEIGHT - stageHeight) / 2);
		}

		this.addDrawableChild(new PlayerPreviewWidget(stageX, stageY, stageWidth, stageHeight, this.client));

		this.setInitialFocus(this.playButton);
	}

	private void setPlayMode(PlayMode mode) {
		this.playMode = mode;
		if (this.singleplayerTab != null) {
			this.singleplayerTab.setSelected(mode == PlayMode.SINGLEPLAYER);
		}
		if (this.multiplayerTab != null) {
			this.multiplayerTab.setSelected(mode == PlayMode.MULTIPLAYER);
		}
		if (this.playButton != null) {
			this.playButton.setMessage(this.getPrimaryCtaText());
		}
	}

	private Text getPrimaryCtaText() {
		return this.playMode == PlayMode.SINGLEPLAYER
			? Text.literal("Play")
			: Text.literal("Choose a server");
	}

	private void launchSelectedMode() {
		if (this.playMode == PlayMode.SINGLEPLAYER) {
			this.client.setScreen(new SelectWorldScreen(this));
		} else {
			this.client.setScreen(new MultiplayerScreen(this));
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		boolean panoramaRendered = false;
		if (this.client != null && this.client.gameRenderer != null) {
			try {
				this.renderPanoramaBackground(context, delta);
				panoramaRendered = true;
			} catch (RuntimeException e) {
				LoserMenuClient.LOGGER.debug("Panorama background unavailable; using gradient fallback.", e);
			}
		}

		GlassBackdrop.renderBackdrop(context, this.width, this.height, this.client, panoramaRendered, true);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderTopBarChrome(context);
		this.renderPlayCardChrome(context);
		this.renderStatusPill(context);
		this.renderFooter(context);
		super.render(context, mouseX, mouseY, delta);
	}

	private void toggleFullscreen() {
		if (this.client == null || this.client.getWindow() == null) {
			return;
		}
		this.client.getWindow().toggleFullscreen();
		if (this.client.options != null) {
			this.client.options.getFullscreen().setValue(this.client.getWindow().isFullscreen());
		}
	}

	private void renderTopBarChrome(DrawContext context) {
		GlassBackdrop.drawTopStrip(context, this.width, TOP_BAR_HEIGHT);

		int textY = (TOP_BAR_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		MenuFonts.drawBold(context, this.textRenderer, "LOSER MENU", this.margin, textY, BentoTheme.TEXT_PRIMARY);

		int dividerTop = (TOP_BAR_HEIGHT - 12) / 2;
		context.fill(this.rightDividerX, dividerTop, this.rightDividerX + 1, dividerTop + 12, BentoTheme.DIVIDER_SUBTLE);
	}

	private void renderPlayCardChrome(DrawContext context) {
		GlassBackdrop.drawFrostedPanel(
			context,
			this.playCardX,
			this.playCardY,
			this.playCardWidth,
			PLAY_CARD_HEIGHT,
			PANEL_RADIUS,
			BentoTheme.GLASS_PANEL_BG,
			BentoTheme.BORDER_PANEL,
			BentoTheme.SPECULAR_TOP,
			false
		);

		// Segmented switcher recessed track
		GlassBackdrop.fillRoundedRect(
			context,
			this.switchTrackX,
			this.switchTrackY,
			this.switchTrackWidth,
			SWITCH_TRACK_HEIGHT,
			8,
			BentoTheme.GLASS_SEGMENT_TRACK
		);
		GlassBackdrop.drawRoundedBorder(
			context,
			this.switchTrackX,
			this.switchTrackY,
			this.switchTrackWidth,
			SWITCH_TRACK_HEIGHT,
			8,
			BentoTheme.BORDER_SUBTLE
		);

		String infoLine = this.playMode == PlayMode.SINGLEPLAYER
			? "Local worlds & saves"
			: "Saved servers & LAN games";
		MenuFonts.draw(context, this.textRenderer, infoLine, this.playCardX + CARD_PADDING + 2, this.infoLineY, BentoTheme.TEXT_MUTED);
	}

	private void renderStatusPill(DrawContext context) {
		Session session = this.client != null ? this.client.getSession() : null;
		String username = session != null && session.getUsername() != null ? session.getUsername() : "Player";
		boolean online = isOnlineSession(session);
		String statusSuffix = online ? " · Online" : " · Offline";

		int maxPillWidth = Math.max(60, this.playCardX - this.statusPillX - 12);
		int dotSize = 5;
		int padX = 10;
		int reserved = padX * 2 + dotSize + 6;
		int suffixWidth = MenuFonts.width(this.textRenderer, statusSuffix);
		String displayName = username;
		if (reserved + MenuFonts.width(this.textRenderer, displayName) + suffixWidth > maxPillWidth) {
			int allowedNameWidth = Math.max(16, maxPillWidth - reserved - suffixWidth);
			displayName = MenuFonts.trimToWidth(this.textRenderer, displayName, allowedNameWidth);
		}

		int nameWidth = MenuFonts.width(this.textRenderer, displayName);
		int pillWidth = Math.min(maxPillWidth, reserved + nameWidth + suffixWidth);

		GlassBackdrop.drawFrostedPill(
			context,
			this.statusPillX,
			this.statusPillY,
			pillWidth,
			STATUS_PILL_HEIGHT,
			BentoTheme.GLASS_PILL_BG,
			BentoTheme.BORDER_PILL
		);

		int dotX = this.statusPillX + padX;
		int dotY = this.statusPillY + (STATUS_PILL_HEIGHT - dotSize) / 2;
		BentoTheme.drawStatusDot(context, dotX, dotY, dotSize, online ? BentoTheme.STATUS_ONLINE : BentoTheme.STATUS_OFFLINE);

		int textX = dotX + dotSize + 6;
		int textY = this.statusPillY + (STATUS_PILL_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, this.textRenderer, displayName, textX, textY, BentoTheme.TEXT_SECONDARY);
		if (textX + nameWidth + suffixWidth <= this.statusPillX + pillWidth - 4) {
			MenuFonts.draw(context, this.textRenderer, statusSuffix, textX + nameWidth, textY, BentoTheme.TEXT_MUTED);
		}
	}

	private void renderFooter(DrawContext context) {
		GlassBackdrop.drawFooterEdgeGradient(context, this.width, this.height);

		String brandText = "LOSER MENU";
		String versionText = "  ·  Fabric " + SharedConstants.getGameVersion().name();
		String rightText = "Not affiliated with Mojang AB";

		int brandWidth = MenuFonts.boldWidth(this.textRenderer, brandText);
		int versionWidth = MenuFonts.width(this.textRenderer, versionText);
		int rightWidth = MenuFonts.width(this.textRenderer, rightText);

		MenuFonts.drawBold(context, this.textRenderer, brandText, this.margin, this.footerY, BentoTheme.TEXT_SECONDARY);
		MenuFonts.draw(context, this.textRenderer, versionText, this.margin + brandWidth, this.footerY, BentoTheme.TEXT_MUTED);

		if (this.margin + brandWidth + versionWidth + 16 < this.width - this.margin - rightWidth) {
			MenuFonts.draw(context, this.textRenderer, rightText, this.width - this.margin - rightWidth, this.footerY, BentoTheme.TEXT_MUTED);
		}
	}

	private static boolean isOnlineSession(@org.jetbrains.annotations.Nullable Session session) {
		if (session == null) {
			return false;
		}
		if (session.getXuid().isPresent() && !session.getXuid().get().isEmpty()) {
			return true;
		}
		String accessToken = session.getAccessToken();
		return accessToken != null && !accessToken.isBlank() && !"0".equals(accessToken);
	}

	private void openModMenuScreen() {
		try {
			Class<?> modsScreenClass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
			Constructor<?> constructor = modsScreenClass.getConstructor(Screen.class);
			Screen modsScreen = (Screen) constructor.newInstance(this);
			this.client.setScreen(modsScreen);
		} catch (ReflectiveOperationException e) {
			LoserMenuClient.LOGGER.warn("Failed to open ModMenu screen.", e);
		}
	}
}
