package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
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

	private static final int TOP_BAR_HEIGHT = 32;
	private static final int PLAY_CARD_HEIGHT = 96;
	private static final int STATUS_PILL_HEIGHT = 26;
	private static final int PANEL_RADIUS = 8;
	private static final int CARD_PADDING = 10;

	private PlayMode playMode = PlayMode.SINGLEPLAYER;
	private boolean hasModMenu;

	// Layout coordinates cached for rendering chrome
	private int margin;
	private int topBarX;
	private int topBarY;
	private int topBarWidth;
	private int dividerX;

	private int playCardX;
	private int playCardY;
	private int playCardWidth;
	private int switchTrackX;
	private int switchTrackY;
	private int switchTrackWidth;
	private int switchTrackHeight;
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
		this.margin = Math.max(12, Math.min(24, this.width / 32));

		// Top bar geometry
		this.topBarX = this.margin;
		this.topBarY = 12;
		this.topBarWidth = Math.max(220, this.width - this.margin * 2);

		String brandText = "LOSER MENU";
		int brandWidth = this.textRenderer.getWidth(brandText);
		this.dividerX = this.topBarX + 12 + brandWidth + 10;

		int navX = this.dividerX + 9;
		int navY = this.topBarY + 5;
		int navHeight = TOP_BAR_HEIGHT - 10;
		int navGap = 4;

		this.addDrawableChild(new GlassButtonWidget(
			navX,
			navY,
			this.textRenderer.getWidth("Play") + 16,
			navHeight,
			Text.literal("Play"),
			GlassButtonWidget.Variant.NAV_TAB,
			true,
			null,
			() -> {
				if (this.playButton != null) {
					this.setFocused(this.playButton);
				}
			}
		));
		navX += this.textRenderer.getWidth("Play") + 16 + navGap;

		if (this.hasModMenu) {
			int modsWidth = this.textRenderer.getWidth("Mods") + 16;
			this.addDrawableChild(new GlassButtonWidget(
				navX,
				navY,
				modsWidth,
				navHeight,
				Text.literal("Mods"),
				GlassButtonWidget.Variant.NAV_TAB,
				false,
				null,
				this::openModMenuScreen
			));
			navX += modsWidth + navGap;
		}

		Text optionsLabel = Text.translatable("menu.options");
		int optionsWidth = this.textRenderer.getWidth(optionsLabel) + 16;
		this.addDrawableChild(new GlassButtonWidget(
			navX,
			navY,
			optionsWidth,
			navHeight,
			optionsLabel,
			GlassButtonWidget.Variant.NAV_TAB,
			false,
			null,
			() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
		));

		// Compact Quit action on top-right
		Text quitLabel = Text.literal("× ").append(Text.translatable("menu.quit"));
		int quitWidth = Math.max(52, this.textRenderer.getWidth(quitLabel) + 16);
		int quitX = this.topBarX + this.topBarWidth - 6 - quitWidth;
		this.addDrawableChild(new GlassButtonWidget(
			quitX,
			navY,
			quitWidth,
			navHeight,
			quitLabel,
			GlassButtonWidget.Variant.DANGER_COMPACT,
			false,
			null,
			() -> this.client.scheduleStop()
		));

		// Footer & bottom-right floating play card geometry
		this.footerY = this.height - 16;
		this.playCardWidth = Math.min(248, Math.max(196, (int) (this.width * 0.34f)));
		this.playCardX = this.width - this.margin - this.playCardWidth;
		this.playCardY = Math.max(this.topBarY + TOP_BAR_HEIGHT + 12, this.footerY - 10 - PLAY_CARD_HEIGHT);

		// Segmented switcher inside play card
		this.switchTrackX = this.playCardX + CARD_PADDING;
		this.switchTrackY = this.playCardY + CARD_PADDING;
		this.switchTrackWidth = this.playCardWidth - CARD_PADDING * 2;
		this.switchTrackHeight = 24;

		int segPad = 2;
		int segWidth = (this.switchTrackWidth - segPad * 2) / 2;
		int segRightWidth = this.switchTrackWidth - segPad * 2 - segWidth;
		int segHeight = this.switchTrackHeight - segPad * 2;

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

		this.infoLineY = this.switchTrackY + this.switchTrackHeight + 9;

		int ctaHeight = 30;
		int ctaY = this.playCardY + PLAY_CARD_HEIGHT - CARD_PADDING - ctaHeight;
		this.playButton = new GlassButtonWidget(
			this.playCardX + CARD_PADDING,
			ctaY,
			this.playCardWidth - CARD_PADDING * 2,
			ctaHeight,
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

		// Right / center-right 3D player model stage
		int topContentBottom = this.topBarY + TOP_BAR_HEIGHT;
		int availableAboveCard = this.playCardY - topContentBottom - 12;
		int stageX;
		int stageY;
		int stageWidth;
		int stageHeight;

		if (availableAboveCard >= 110) {
			stageHeight = Math.min(185, availableAboveCard);
			stageWidth = Math.min(170, Math.max(110, (int) (stageHeight * 0.85f)));
			stageX = this.playCardX + (this.playCardWidth - stageWidth) / 2;
			stageY = this.playCardY - 8 - stageHeight;
		} else {
			stageHeight = Math.max(90, Math.min(150, this.footerY - topContentBottom - 24));
			stageWidth = Math.min(130, Math.max(84, (int) (stageHeight * 0.8f)));
			stageX = Math.max(this.margin, this.playCardX - stageWidth - 16);
			stageY = topContentBottom + Math.max(8, (this.footerY - topContentBottom - stageHeight) / 2);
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

		if (!panoramaRendered) {
			BentoTheme.drawFallbackBackdrop(context, this.width, this.height);
		}

		BentoTheme.drawPanoramaScrim(context, this.width, this.height);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderTopBarChrome(context);
		this.renderPlayCardChrome(context);
		this.renderStatusPill(context);
		this.renderFooter(context);
		super.render(context, mouseX, mouseY, delta);
	}

	private void renderTopBarChrome(DrawContext context) {
		BentoTheme.drawGlassPanel(
			context,
			this.topBarX,
			this.topBarY,
			this.topBarWidth,
			TOP_BAR_HEIGHT,
			PANEL_RADIUS,
			BentoTheme.GLASS_BAR_BG,
			BentoTheme.BORDER_SUBTLE,
			BentoTheme.SPECULAR_TOP,
			false
		);

		int textY = this.topBarY + (TOP_BAR_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		context.drawText(this.textRenderer, "LOSER MENU", this.topBarX + 12, textY, BentoTheme.TEXT_PRIMARY, false);

		context.fill(this.dividerX, this.topBarY + 8, this.dividerX + 1, this.topBarY + TOP_BAR_HEIGHT - 8, BentoTheme.DIVIDER_SUBTLE);
	}

	private void renderPlayCardChrome(DrawContext context) {
		BentoTheme.drawGlassPanel(
			context,
			this.playCardX,
			this.playCardY,
			this.playCardWidth,
			PLAY_CARD_HEIGHT,
			PANEL_RADIUS,
			BentoTheme.GLASS_PANEL_BG,
			BentoTheme.BORDER_SUBTLE,
			BentoTheme.SPECULAR_TOP,
			false
		);

		// Segmented switcher recessed track
		BentoTheme.fillRoundedRect(
			context,
			this.switchTrackX,
			this.switchTrackY,
			this.switchTrackWidth,
			this.switchTrackHeight,
			6,
			BentoTheme.GLASS_SEGMENT_TRACK
		);
		BentoTheme.drawRoundedBorder(
			context,
			this.switchTrackX,
			this.switchTrackY,
			this.switchTrackWidth,
			this.switchTrackHeight,
			6,
			BentoTheme.BORDER_SUBTLE
		);

		String infoLine = this.playMode == PlayMode.SINGLEPLAYER
			? "Local worlds & saves"
			: "Saved servers & LAN games";
		context.drawText(this.textRenderer, infoLine, this.playCardX + CARD_PADDING + 2, this.infoLineY, BentoTheme.TEXT_MUTED, false);
	}

	private void renderStatusPill(DrawContext context) {
		Session session = this.client != null ? this.client.getSession() : null;
		String username = session != null && session.getUsername() != null ? session.getUsername() : "Player";
		boolean online = isOnlineSession(session);
		String statusSuffix = online ? " · Online" : " · Offline";

		int maxPillWidth = Math.max(60, this.playCardX - this.statusPillX - 10);
		int dotSize = 6;
		int padX = 10;
		int reserved = padX * 2 + dotSize + 6;
		int suffixWidth = this.textRenderer.getWidth(statusSuffix);
		String displayName = username;
		if (reserved + this.textRenderer.getWidth(displayName) + suffixWidth > maxPillWidth) {
			int allowedNameWidth = Math.max(16, maxPillWidth - reserved - suffixWidth);
			displayName = this.textRenderer.trimToWidth(displayName, allowedNameWidth);
		}

		int nameWidth = this.textRenderer.getWidth(displayName);
		int pillWidth = Math.min(maxPillWidth, reserved + nameWidth + suffixWidth);

		BentoTheme.drawGlassPanel(
			context,
			this.statusPillX,
			this.statusPillY,
			pillWidth,
			STATUS_PILL_HEIGHT,
			STATUS_PILL_HEIGHT / 2,
			BentoTheme.GLASS_PILL_BG,
			BentoTheme.BORDER_SUBTLE,
			BentoTheme.SPECULAR_TOP,
			false
		);

		int dotX = this.statusPillX + padX;
		int dotY = this.statusPillY + (STATUS_PILL_HEIGHT - dotSize) / 2;
		BentoTheme.drawStatusDot(context, dotX, dotY, dotSize, online ? BentoTheme.STATUS_ONLINE : BentoTheme.STATUS_OFFLINE);

		int textX = dotX + dotSize + 6;
		int textY = this.statusPillY + (STATUS_PILL_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		context.drawText(this.textRenderer, displayName, textX, textY, BentoTheme.TEXT_PRIMARY, false);
		if (textX + nameWidth + suffixWidth <= this.statusPillX + pillWidth - 4) {
			context.drawText(this.textRenderer, statusSuffix, textX + nameWidth, textY, BentoTheme.TEXT_MUTED, false);
		}
	}

	private void renderFooter(DrawContext context) {
		String leftText = "Loser Menu · Fabric " + SharedConstants.getGameVersion().name();
		String rightText = "Not affiliated with Mojang AB";
		int rightWidth = this.textRenderer.getWidth(rightText);

		context.drawText(this.textRenderer, leftText, this.margin, this.footerY, BentoTheme.TEXT_MUTED, false);
		if (this.margin + this.textRenderer.getWidth(leftText) + 16 < this.width - this.margin - rightWidth) {
			context.drawText(this.textRenderer, rightText, this.width - this.margin - rightWidth, this.footerY, BentoTheme.TEXT_MUTED, false);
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
