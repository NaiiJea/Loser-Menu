package dev.naiijea.losermenu.screen;

import com.mojang.authlib.GameProfile;
import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.SoundOptionsScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.session.Session;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Polyfrost PolyPlus / OneClient-inspired main menu replacing the vanilla TitleScreen.
 */
public class LoserTitleScreen extends Screen {
	private enum PlayMode {
		SINGLEPLAYER,
		MULTIPLAYER
	}

	private static final int TOP_BAR_HEIGHT = 40;
	private static final int CLUSTER_HEIGHT = 44;
	private static final int UTILITY_CARD_WIDTH = 68;
	private static final int CLUSTER_GAP = 8;
	private static final int AVATAR_SIZE = 24;
	private static final int PANEL_RADIUS = 12;
	private static final int CLUSTER_RADIUS = 10;
	private static final int CARD_PADDING = 14;
	private static final int SWITCH_TRACK_HEIGHT = 28;
	private static final int PREVIEW_ICON_SIZE = 46;
	private static final int CTA_HEIGHT = 32;
	private static final int FOOTER_BTN_HEIGHT = 20;
	private static final int UTILITY_BUTTON_SIZE = 24;

	private PlayMode playMode = PlayMode.SINGLEPLAYER;
	private boolean hasModMenu;
	private int savedWorldCount;
	private int savedServerCount;
	private @Nullable Supplier<SkinTextures> avatarSkinSupplier;

	// Layout coordinates cached for rendering chrome
	private int margin;
	private int rightDividerX;

	private int playCardX;
	private int playCardY;
	private int playCardWidth;
	private int playCardHeight;
	private int switchTrackX;
	private int switchTrackY;
	private int switchTrackWidth;
	private int previewRowY;
	private int previewIconX;
	private int previewTextX;
	private int footerRowY;

	private int clusterY;
	private int accountCardX;
	private int accountCardWidth;
	private boolean showUtilityCard;
	private int utilityCardX;
	private int footerY;

	private GlassButtonWidget singleplayerTab;
	private GlassButtonWidget multiplayerTab;
	private GlassButtonWidget quickActionButton;
	private GlassButtonWidget playButton;
	private GlassButtonWidget allItemsButton;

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
		boolean compactHeight = this.height < 280;
		this.loadLocalCounts();
		this.avatarSkinSupplier = this.createSafeAvatarSupplier();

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
			GlassButtonWidget.Icon.FULLSCREEN,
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
			Text.translatable("menu.quit"),
			GlassButtonWidget.Variant.DANGER_COMPACT,
			GlassButtonWidget.Icon.CLOSE,
			false,
			null,
			() -> this.client.scheduleStop()
		);
		quitButton.setTooltip(Tooltip.of(Text.translatable("menu.quit")));
		this.addDrawableChild(quitButton);

		// Footer & bottom-right expanded play card geometry (responsive for compact & 1280x720+)
		this.footerY = this.height - 15;
		this.playCardWidth = Math.min(264, Math.max(216, (int) (this.width * 0.34f)));
		this.playCardHeight = compactHeight ? 166 : 192;
		this.playCardX = this.width - this.margin - this.playCardWidth;
		this.playCardY = Math.max(TOP_BAR_HEIGHT + 8, this.footerY - 12 - this.playCardHeight);

		int pad = compactHeight ? 11 : CARD_PADDING;
		int rowGap = compactHeight ? 8 : 12;
		int ctaGap = compactHeight ? 10 : 18;

		// Row 1: Segmented switcher inside play card
		this.switchTrackX = this.playCardX + pad;
		this.switchTrackY = this.playCardY + pad;
		this.switchTrackWidth = this.playCardWidth - pad * 2;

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

		// Row 2: Central preview icon + status copy + quick-action pill
		this.previewRowY = this.switchTrackY + SWITCH_TRACK_HEIGHT + rowGap;
		this.previewIconX = this.playCardX + pad;
		this.previewTextX = this.previewIconX + PREVIEW_ICON_SIZE + 12;

		Text quickLabel = this.getQuickActionText();
		int quickWidth = Math.min(110, Math.max(76, MenuFonts.width(this.textRenderer, quickLabel) + 18));
		int quickY = this.previewRowY + PREVIEW_ICON_SIZE - 18;
		this.quickActionButton = new GlassButtonWidget(
			this.previewTextX,
			quickY,
			quickWidth,
			18,
			quickLabel,
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			this::launchSelectedMode
		);
		this.addDrawableChild(this.quickActionButton);

		// Row 3: Prominent primary CTA pill
		int ctaY = this.previewRowY + PREVIEW_ICON_SIZE + ctaGap;
		this.playButton = new GlassButtonWidget(
			this.playCardX + pad,
			ctaY,
			this.playCardWidth - pad * 2,
			CTA_HEIGHT,
			this.getPrimaryCtaText(),
			GlassButtonWidget.Variant.PRIMARY,
			false,
			"→",
			this::launchSelectedMode
		);
		this.addDrawableChild(this.playButton);

		// Row 4: Compact footer row inside Play card (count + All worlds/servers shortcut)
		this.footerRowY = Math.min(this.playCardY + this.playCardHeight - pad - FOOTER_BTN_HEIGHT, ctaY + CTA_HEIGHT + rowGap);
		Text allLabel = this.getAllItemsText();
		int allWidth = Math.min(104, Math.max(72, MenuFonts.width(this.textRenderer, allLabel) + 16));
		int allX = this.playCardX + this.playCardWidth - pad - allWidth;
		this.allItemsButton = new GlassButtonWidget(
			allX,
			this.footerRowY,
			allWidth,
			FOOTER_BTN_HEIGHT,
			allLabel,
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			this::launchSelectedMode
		);
		this.addDrawableChild(this.allItemsButton);

		// Bottom-left cohesive cluster: Account/status summary card + optional quick utility slot
		this.clusterY = this.playCardY + this.playCardHeight - CLUSTER_HEIGHT;
		this.accountCardX = this.margin;
		int maxClusterSpan = Math.max(120, this.playCardX - this.margin - 14);
		if (maxClusterSpan >= 132 + CLUSTER_GAP + UTILITY_CARD_WIDTH) {
			this.showUtilityCard = true;
			this.accountCardWidth = Math.min(184, maxClusterSpan - CLUSTER_GAP - UTILITY_CARD_WIDTH);
			this.utilityCardX = this.accountCardX + this.accountCardWidth + CLUSTER_GAP;

			int utilButtonY = this.clusterY + (CLUSTER_HEIGHT - UTILITY_BUTTON_SIZE) / 2;
			int videoX = this.utilityCardX + 8;
			int soundX = videoX + UTILITY_BUTTON_SIZE + 4;

			GlassButtonWidget videoButton = new GlassButtonWidget(
				videoX,
				utilButtonY,
				UTILITY_BUTTON_SIZE,
				UTILITY_BUTTON_SIZE,
				Text.empty(),
				GlassButtonWidget.Variant.ICON_UTILITY,
				GlassButtonWidget.Icon.VIDEO,
				false,
				null,
				() -> this.client.setScreen(new VideoOptionsScreen(this, this.client, this.client.options))
			);
			videoButton.setTooltip(Tooltip.of(Text.translatable("options.video")));
			this.addDrawableChild(videoButton);

			GlassButtonWidget soundButton = new GlassButtonWidget(
				soundX,
				utilButtonY,
				UTILITY_BUTTON_SIZE,
				UTILITY_BUTTON_SIZE,
				Text.empty(),
				GlassButtonWidget.Variant.ICON_UTILITY,
				GlassButtonWidget.Icon.SOUND,
				false,
				null,
				() -> this.client.setScreen(new SoundOptionsScreen(this, this.client.options))
			);
			soundButton.setTooltip(Tooltip.of(Text.translatable("options.sounds")));
			this.addDrawableChild(soundButton);
		} else {
			this.showUtilityCard = false;
			this.accountCardWidth = Math.min(184, maxClusterSpan);
		}

		// Right / center-right 3D player model stage with subtle nameplate
		int availableAboveCard = this.playCardY - TOP_BAR_HEIGHT - 14;
		int stageX;
		int stageY;
		int stageWidth;
		int stageHeight;

		if (availableAboveCard >= 150) {
			stageHeight = Math.min(204, availableAboveCard);
			stageWidth = Math.min(this.playCardWidth, Math.max(124, (int) (stageHeight * 0.85f)));
			stageX = this.playCardX + (this.playCardWidth - stageWidth) / 2;
			stageY = this.playCardY - 6 - stageHeight;
		} else {
			int availableHeight = Math.max(96, this.clusterY - TOP_BAR_HEIGHT - 12);
			stageHeight = Math.min(184, availableHeight);
			stageWidth = Math.min(164, Math.max(96, (int) (stageHeight * 0.85f)));
			stageX = Math.max(this.margin + 8, this.playCardX - stageWidth - 20);
			stageY = TOP_BAR_HEIGHT + Math.max(4, (this.clusterY - TOP_BAR_HEIGHT - stageHeight) / 2);
		}

		this.addDrawableChild(new PlayerPreviewWidget(stageX, stageY, stageWidth, stageHeight, this.client));

		this.setInitialFocus(this.playButton);
	}

	private @Nullable Supplier<SkinTextures> createSafeAvatarSupplier() {
		if (this.client == null) {
			return null;
		}
		try {
			GameProfile profile = this.client.getGameProfile();
			if (profile != null && this.client.getSkinProvider() != null) {
				Supplier<SkinTextures> provider = this.client.getSkinProvider().supplySkinTextures(profile, false);
				return () -> {
					try {
						SkinTextures textures = provider.get();
						if (textures != null) {
							return textures;
						}
					} catch (RuntimeException ignored) {
						// Fall back to default skin below
					}
					return safeDefaultSkin(profile);
				};
			}
			return () -> safeDefaultSkin(profile);
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.debug("Failed to initialize avatar skin supplier.", e);
			return DefaultSkinHelper::getSteve;
		}
	}

	private static SkinTextures safeDefaultSkin(@Nullable GameProfile profile) {
		try {
			return profile != null
				? DefaultSkinHelper.getSkinTextures(profile)
				: DefaultSkinHelper.getSkinTextures(new UUID(0L, 0L));
		} catch (RuntimeException ignored) {
			return DefaultSkinHelper.getSteve();
		}
	}

	private void loadLocalCounts() {
		if (this.client == null) {
			this.savedWorldCount = 0;
			this.savedServerCount = 0;
			return;
		}

		try {
			this.savedWorldCount = this.client.getLevelStorage().getLevelList().levels().size();
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.debug("Failed to count saved worlds.", e);
			this.savedWorldCount = 0;
		}

		try {
			ServerList serverList = new ServerList(this.client);
			serverList.loadFile();
			this.savedServerCount = serverList.size();
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.debug("Failed to count saved servers.", e);
			this.savedServerCount = 0;
		}
	}

	private void setPlayMode(PlayMode mode) {
		this.playMode = mode;
		if (this.singleplayerTab != null) {
			this.singleplayerTab.setSelected(mode == PlayMode.SINGLEPLAYER);
		}
		if (this.multiplayerTab != null) {
			this.multiplayerTab.setSelected(mode == PlayMode.MULTIPLAYER);
		}
		if (this.quickActionButton != null) {
			Text quickLabel = this.getQuickActionText();
			this.quickActionButton.setMessage(quickLabel);
			this.quickActionButton.setWidth(Math.min(110, Math.max(76, MenuFonts.width(this.textRenderer, quickLabel) + 18)));
		}
		if (this.playButton != null) {
			this.playButton.setMessage(this.getPrimaryCtaText());
		}
		if (this.allItemsButton != null) {
			int pad = this.height < 280 ? 11 : CARD_PADDING;
			Text allLabel = this.getAllItemsText();
			int allWidth = Math.min(104, Math.max(72, MenuFonts.width(this.textRenderer, allLabel) + 16));
			this.allItemsButton.setMessage(allLabel);
			this.allItemsButton.setWidth(allWidth);
			this.allItemsButton.setX(this.playCardX + this.playCardWidth - pad - allWidth);
		}
	}

	private Text getQuickActionText() {
		return this.playMode == PlayMode.SINGLEPLAYER
			? Text.literal("+ New world")
			: Text.literal("+ Add server");
	}

	private Text getPrimaryCtaText() {
		return this.playMode == PlayMode.SINGLEPLAYER
			? Text.literal("Play")
			: Text.literal("Choose a server");
	}

	private Text getAllItemsText() {
		return this.playMode == PlayMode.SINGLEPLAYER
			? Text.literal("All worlds →")
			: Text.literal("All servers →");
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
		this.renderBottomLeftCluster(context);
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
		int pad = this.height < 280 ? 11 : CARD_PADDING;
		GlassBackdrop.drawFrostedPanel(
			context,
			this.playCardX,
			this.playCardY,
			this.playCardWidth,
			this.playCardHeight,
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

		// Central preview icon tile
		GlassBackdrop.fillRoundedRect(
			context,
			this.previewIconX,
			this.previewRowY,
			PREVIEW_ICON_SIZE,
			PREVIEW_ICON_SIZE,
			8,
			BentoTheme.PREVIEW_ICON_BG
		);
		GlassBackdrop.drawRoundedBorder(
			context,
			this.previewIconX,
			this.previewRowY,
			PREVIEW_ICON_SIZE,
			PREVIEW_ICON_SIZE,
			8,
			BentoTheme.BORDER_SUBTLE
		);

		int iconCx = this.previewIconX + PREVIEW_ICON_SIZE / 2;
		int iconCy = this.previewRowY + PREVIEW_ICON_SIZE / 2;
		if (this.playMode == PlayMode.SINGLEPLAYER) {
			BentoTheme.drawWorldIcon(context, iconCx, iconCy, BentoTheme.TEXT_PRIMARY);
		} else {
			BentoTheme.drawGlobeIcon(context, iconCx, iconCy, BentoTheme.TEXT_PRIMARY);
		}

		// Status copy next to the icon tile
		int count = this.playMode == PlayMode.SINGLEPLAYER ? this.savedWorldCount : this.savedServerCount;
		String statusTitle;
		String statusSubtitle;
		if (this.playMode == PlayMode.SINGLEPLAYER) {
			statusTitle = count == 0 ? "No worlds yet" : (count == 1 ? "1 saved world" : count + " saved worlds");
			statusSubtitle = count == 0 ? "Create one to start playing" : "Ready for local play";
		} else {
			statusTitle = count == 0 ? "No servers yet" : (count == 1 ? "1 saved server" : count + " saved servers");
			statusSubtitle = count == 0 ? "Add one to start playing" : "Saved servers & LAN";
		}

		int maxCopyWidth = Math.max(40, this.playCardX + this.playCardWidth - pad - this.previewTextX);
		String trimmedTitle = MenuFonts.trimToWidth(this.textRenderer, statusTitle, maxCopyWidth);
		String trimmedSubtitle = MenuFonts.trimToWidth(this.textRenderer, statusSubtitle, maxCopyWidth);

		MenuFonts.drawBold(context, this.textRenderer, trimmedTitle, this.previewTextX, this.previewRowY + 2, BentoTheme.TEXT_PRIMARY);
		MenuFonts.draw(context, this.textRenderer, trimmedSubtitle, this.previewTextX, this.previewRowY + 14, BentoTheme.TEXT_MUTED);

		// Compact card footer count label (left-aligned with All worlds/servers pill)
		String countLabel = count + " saved";
		int countY = this.footerRowY + (FOOTER_BTN_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, this.textRenderer, countLabel, this.playCardX + pad, countY, BentoTheme.TEXT_MUTED);
	}

	private void renderBottomLeftCluster(DrawContext context) {
		Session session = this.client != null ? this.client.getSession() : null;
		String username = session != null && session.getUsername() != null && !session.getUsername().isBlank()
			? session.getUsername()
			: "Player";
		boolean online = isOnlineSession(session);
		String statusText = online ? "Online · Session" : "Offline · Local";

		// Account / status summary frosted card
		GlassBackdrop.drawFrostedPanel(
			context,
			this.accountCardX,
			this.clusterY,
			this.accountCardWidth,
			CLUSTER_HEIGHT,
			CLUSTER_RADIUS,
			BentoTheme.GLASS_PANEL_BG,
			BentoTheme.BORDER_PANEL,
			BentoTheme.SPECULAR_TOP,
			false
		);

		int avatarX = this.accountCardX + 10;
		int avatarY = this.clusterY + (CLUSTER_HEIGHT - AVATAR_SIZE) / 2;
		this.renderAvatar(context, avatarX, avatarY);

		// Small online/offline status dot with crisp dark ring at avatar bottom-right
		int dotSize = 6;
		int dotX = avatarX + AVATAR_SIZE - dotSize + 1;
		int dotY = avatarY + AVATAR_SIZE - dotSize + 1;
		GlassBackdrop.fillRoundedRect(context, dotX - 1, dotY - 1, dotSize + 2, dotSize + 2, 4, 0xFF0B0D13);
		BentoTheme.drawStatusDot(context, dotX, dotY, dotSize, online ? BentoTheme.STATUS_ONLINE : BentoTheme.STATUS_OFFLINE);

		int textX = avatarX + AVATAR_SIZE + 10;
		int maxTextWidth = Math.max(24, (this.accountCardX + this.accountCardWidth - 10) - textX);
		String trimmedName = MenuFonts.trimToWidth(this.textRenderer, username, maxTextWidth);
		String trimmedStatus = MenuFonts.trimToWidth(this.textRenderer, statusText, maxTextWidth);

		int blockHeight = this.textRenderer.fontHeight * 2 + 2;
		int textY = this.clusterY + (CLUSTER_HEIGHT - blockHeight) / 2 + 1;
		MenuFonts.drawBold(context, this.textRenderer, trimmedName, textX, textY, BentoTheme.TEXT_PRIMARY);
		MenuFonts.draw(context, this.textRenderer, trimmedStatus, textX, textY + this.textRenderer.fontHeight + 2, BentoTheme.TEXT_MUTED);

		// Quick utility slot card (Video & Sound shortcuts)
		if (this.showUtilityCard) {
			GlassBackdrop.drawFrostedPanel(
				context,
				this.utilityCardX,
				this.clusterY,
				UTILITY_CARD_WIDTH,
				CLUSTER_HEIGHT,
				CLUSTER_RADIUS,
				BentoTheme.GLASS_PANEL_BG,
				BentoTheme.BORDER_PANEL,
				BentoTheme.SPECULAR_TOP,
				false
			);
		}
	}

	private void renderAvatar(DrawContext context, int x, int y) {
		GlassBackdrop.fillRoundedRect(context, x - 1, y - 1, AVATAR_SIZE + 2, AVATAR_SIZE + 2, 4, BentoTheme.PREVIEW_ICON_BG);
		boolean drawn = false;
		if (this.avatarSkinSupplier != null) {
			try {
				SkinTextures textures = this.avatarSkinSupplier.get();
				if (textures != null) {
					PlayerSkinDrawer.draw(context, textures, x, y, AVATAR_SIZE);
					drawn = true;
				}
			} catch (RuntimeException ignored) {
				// Fall through to subtle fallback square
			}
		}

		if (!drawn) {
			GlassBackdrop.fillRoundedRect(context, x, y, AVATAR_SIZE, AVATAR_SIZE, 3, BentoTheme.GLASS_CONTROL_HOVER);
		}
		GlassBackdrop.drawRoundedBorder(context, x - 1, y - 1, AVATAR_SIZE + 2, AVATAR_SIZE + 2, 4, BentoTheme.BORDER_SUBTLE);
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

	private static boolean isOnlineSession(@Nullable Session session) {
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
