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
import java.util.ArrayList;
import java.util.List;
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

	private enum RevealMode {
		FULL_LAUNCH,
		RETURN_FADE,
		NONE
	}

	private enum RevealGroup {
		TOP_BAR,
		PLAY_CARD,
		PROFILE_CLUSTER
	}

	private record AnimatedWidget(GlassButtonWidget widget, int baseY, RevealGroup group) {
	}

	private static final String BRAND_TITLE = "LOSER";

	private static final float FULL_LAUNCH_DURATION_SEC = 1.40f;
	private static final float RETURN_FADE_DURATION_SEC = 0.20f;

	private static final float BACKDROP_REVEAL_START = 0.00f;
	private static final float BACKDROP_REVEAL_END = 0.55f;
	private static final float TOP_BAR_REVEAL_START = 0.20f;
	private static final float TOP_BAR_REVEAL_END = 0.70f;
	private static final float PLAY_CARD_REVEAL_START = 0.36f;
	private static final float PLAY_CARD_REVEAL_END = 0.96f;
	private static final float PROFILE_REVEAL_START = 0.50f;
	private static final float PROFILE_REVEAL_END = 1.10f;
	private static final float PLAYER_REVEAL_START = 0.54f;
	private static final float PLAYER_REVEAL_END = 1.14f;
	private static final float FOOTER_REVEAL_START = 0.66f;
	private static final float FOOTER_REVEAL_END = 1.26f;

	private static final int TOP_BAR_SLIDE_PX = 6;
	private static final int PLAY_CARD_SLIDE_PX = 14;
	private static final int PROFILE_SLIDE_PX = 12;
	private static final int PLAYER_SLIDE_PX = 10;
	private static final int FOOTER_SLIDE_PX = 6;
	private static final int RETURN_SLIDE_PX = 4;

	private static boolean sessionLaunchRevealPlayed;

	private static final int TOP_BAR_HEIGHT = 40;
	private static final int CLUSTER_HEIGHT = 44;
	private static final int UTILITY_SECTION_WIDTH = 66;
	private static final int AVATAR_SIZE = 24;
	private static final int PANEL_RADIUS = 14;
	private static final int CLUSTER_RADIUS = 12;
	private static final int CARD_PADDING = 14;
	private static final int COMPACT_CARD_PADDING = 10;
	private static final int SWITCH_TRACK_HEIGHT = 28;
	private static final int PREVIEW_ICON_SIZE = 40;
	private static final int CTA_HEIGHT = 32;
	private static final int FOOTER_BTN_HEIGHT = 20;
	private static final int UTILITY_BUTTON_SIZE = 24;

	private final LobbySceneController lobbyController = new LobbySceneController();

	private PlayMode playMode = PlayMode.SINGLEPLAYER;
	private boolean hasModMenu;
	private int savedWorldCount;
	private int savedServerCount;
	private @Nullable Supplier<SkinTextures> avatarSkinSupplier;

	// Layout coordinates cached for rendering chrome
	private int margin;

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
	private boolean showUtilityControls;
	private int utilityDividerX;
	private int footerY;

	private GlassButtonWidget singleplayerTab;
	private GlassButtonWidget multiplayerTab;
	private GlassButtonWidget playButton;
	private GlassButtonWidget allItemsButton;

	private final List<AnimatedWidget> animatedWidgets = new ArrayList<>();
	private @Nullable PlayerPreviewWidget playerPreviewWidget;
	private int playerStageBaseY;

	private boolean attachPending = true;
	private RevealMode revealMode = RevealMode.NONE;
	private float revealElapsed;
	private boolean revealFinished = true;
	private boolean revealClockStarted;
	private long lastRevealNanos;

	public LoserTitleScreen() {
		super(Text.literal(BRAND_TITLE));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		this.lobbyController.onScreenAttach(this.client, this.width, this.height);
		this.animatedWidgets.clear();
		this.playerPreviewWidget = null;

		if (this.attachPending) {
			this.attachPending = false;
			if (!sessionLaunchRevealPlayed) {
				sessionLaunchRevealPlayed = true;
				this.revealMode = RevealMode.FULL_LAUNCH;
				this.revealElapsed = 0.0f;
				this.revealFinished = false;
				this.revealClockStarted = false;
				this.lobbyController.getPlayerPreviewState().setWalkInDelay(PLAYER_REVEAL_START);
			} else {
				this.revealMode = RevealMode.RETURN_FADE;
				this.revealElapsed = 0.0f;
				this.revealFinished = false;
				this.revealClockStarted = false;
				this.lobbyController.getPlayerPreviewState().setWalkInDelay(0.0f);
			}
		}

		this.hasModMenu = FabricLoader.getInstance().isModLoaded("modmenu");
		this.margin = Math.max(16, Math.min(28, this.width / 28));
		boolean compactHeight = this.height < 280;
		this.loadLocalCounts();
		this.avatarSkinSupplier = this.createSafeAvatarSupplier();

		// Full-width 3-zone top strip layout: Left brand | Center nav | Right utility + quit
		int brandWidth = MenuFonts.boldWidth(this.textRenderer, BRAND_TITLE);
		int brandRight = this.margin + brandWidth;

		// Right zone: [Fullscreen] [Quit]
		int quitX = this.width - this.margin - UTILITY_BUTTON_SIZE;
		int utilY = (TOP_BAR_HEIGHT - UTILITY_BUTTON_SIZE) / 2;
		int fullscreenX = quitX - 6 - UTILITY_BUTTON_SIZE;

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

		this.addAnimatedButton(new GlassButtonWidget(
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
		), RevealGroup.TOP_BAR);
		navX += playTabWidth + navGap;

		if (this.hasModMenu) {
			this.addAnimatedButton(new GlassButtonWidget(
				navX,
				navY,
				modsTabWidth,
				navHeight,
				modsLabel,
				GlassButtonWidget.Variant.NAV_TAB,
				false,
				null,
				this::openModMenuScreen
			), RevealGroup.TOP_BAR);
			navX += modsTabWidth + navGap;
		}

		this.addAnimatedButton(new GlassButtonWidget(
			navX,
			navY,
			optionsTabWidth,
			navHeight,
			optionsLabel,
			GlassButtonWidget.Variant.NAV_TAB,
			false,
			null,
			() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
		), RevealGroup.TOP_BAR);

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
		this.addAnimatedButton(fullscreenButton, RevealGroup.TOP_BAR);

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
		this.addAnimatedButton(quitButton, RevealGroup.TOP_BAR);

		// Footer & bottom-right decluttered play card geometry
		this.footerY = this.height - 15;
		int pad = this.getCardPadding();
		int bottomPad = compactHeight ? 10 : 12;
		int rowGap = compactHeight ? 7 : 11;
		int ctaGap = compactHeight ? 8 : 12;
		int footerGap = compactHeight ? 7 : 10;

		this.playCardWidth = Math.min(252, Math.max(212, (int) (this.width * 0.32f)));
		this.playCardHeight = pad
			+ SWITCH_TRACK_HEIGHT
			+ rowGap
			+ PREVIEW_ICON_SIZE
			+ ctaGap
			+ CTA_HEIGHT
			+ footerGap
			+ FOOTER_BTN_HEIGHT
			+ bottomPad;
		this.playCardX = this.width - this.margin - this.playCardWidth;
		int maxPlayCardY = this.footerY - 12 - this.playCardHeight;
		this.playCardY = Math.min(maxPlayCardY, Math.max(TOP_BAR_HEIGHT + 8, maxPlayCardY));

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
		this.addAnimatedButton(this.singleplayerTab, RevealGroup.PLAY_CARD);
		this.addAnimatedButton(this.multiplayerTab, RevealGroup.PLAY_CARD);

		// Row 2: Clean borderless preview icon tile + vertically centered status copy
		this.previewRowY = this.switchTrackY + SWITCH_TRACK_HEIGHT + rowGap;
		this.previewIconX = this.playCardX + pad;
		this.previewTextX = this.previewIconX + PREVIEW_ICON_SIZE + 12;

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
		this.addAnimatedButton(this.playButton, RevealGroup.PLAY_CARD);

		// Row 4: Minimal footer row inside Play card (count + ghost All worlds/servers link)
		this.footerRowY = ctaY + CTA_HEIGHT + footerGap;
		Text allLabel = this.getAllItemsText();
		int allWidth = Math.min(104, Math.max(72, MenuFonts.width(this.textRenderer, allLabel) + 14));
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
		this.addAnimatedButton(this.allItemsButton, RevealGroup.PLAY_CARD);

		// Bottom-left unified profile & quick utility frosted card
		this.clusterY = this.playCardY + this.playCardHeight - CLUSTER_HEIGHT;
		this.accountCardX = this.margin;
		int maxClusterSpan = Math.max(132, this.playCardX - this.margin - 16);
		if (maxClusterSpan >= 146 + UTILITY_SECTION_WIDTH) {
			this.showUtilityControls = true;
			this.accountCardWidth = Math.min(250, maxClusterSpan);
			this.utilityDividerX = this.accountCardX + this.accountCardWidth - UTILITY_SECTION_WIDTH;

			int utilButtonY = this.clusterY + (CLUSTER_HEIGHT - UTILITY_BUTTON_SIZE) / 2;
			int videoX = this.utilityDividerX + 8;
			int soundX = videoX + UTILITY_BUTTON_SIZE + 2;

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
			this.addAnimatedButton(videoButton, RevealGroup.PROFILE_CLUSTER);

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
			this.addAnimatedButton(soundButton, RevealGroup.PROFILE_CLUSTER);
		} else {
			this.showUtilityControls = false;
			this.accountCardWidth = Math.min(184, maxClusterSpan);
		}

		// Grounded 3D player model stage with floating nameplate
		int availableAboveCard = this.playCardY - TOP_BAR_HEIGHT - 16;
		int stageX;
		int stageY;
		int stageWidth;
		int stageHeight;

		if (availableAboveCard >= 156) {
			stageHeight = Math.min(212, availableAboveCard);
			stageWidth = Math.min(this.playCardWidth, Math.max(128, (int) (stageHeight * 0.85f)));
			stageX = this.playCardX + (this.playCardWidth - stageWidth) / 2;
			stageY = this.playCardY - 8 - stageHeight;
		} else {
			int openRight = this.playCardX - 16;
			int openWidth = Math.max(100, openRight - this.margin);
			int availableHeight = Math.max(104, this.clusterY - TOP_BAR_HEIGHT - 14);
			stageHeight = Math.min(196, availableHeight);
			stageWidth = Math.min(168, Math.max(100, (int) (stageHeight * 0.85f)));
			stageX = this.margin + Math.max(0, (openWidth - stageWidth) / 2);
			stageY = TOP_BAR_HEIGHT + Math.max(6, (this.clusterY - TOP_BAR_HEIGHT - stageHeight) / 2);
		}

		this.playerStageBaseY = stageY;
		this.playerPreviewWidget = new PlayerPreviewWidget(
			stageX,
			stageY,
			stageWidth,
			stageHeight,
			this.client,
			this.lobbyController.getPlayerPreviewState()
		);
		this.addDrawableChild(this.playerPreviewWidget);

		this.setInitialFocus(this.playButton);
		this.applyRevealToWidgets();
	}

	private void addAnimatedButton(GlassButtonWidget button, RevealGroup group) {
		this.animatedWidgets.add(new AnimatedWidget(button, button.getY(), group));
		this.addDrawableChild(button);
	}

	@Override
	public void removed() {
		this.attachPending = true;
		this.lobbyController.onScreenDetach(this.client);
		super.removed();
	}

	private void updateRevealAnimation() {
		if (this.revealFinished) {
			return;
		}
		long now = System.nanoTime();
		if (!this.revealClockStarted) {
			this.revealClockStarted = true;
			this.lastRevealNanos = now;
			this.applyRevealToWidgets();
			return;
		}
		float dt = Math.max(0.0f, Math.min(0.05f, (now - this.lastRevealNanos) / 1_000_000_000.0f));
		this.lastRevealNanos = now;

		float duration = this.revealMode == RevealMode.FULL_LAUNCH ? FULL_LAUNCH_DURATION_SEC : RETURN_FADE_DURATION_SEC;
		this.revealElapsed = Math.min(duration, this.revealElapsed + dt);
		if (this.revealElapsed >= duration) {
			this.revealFinished = true;
		}
		this.applyRevealToWidgets();
	}

	private float getGroupProgress(RevealGroup group) {
		return switch (this.revealMode) {
			case FULL_LAUNCH -> switch (group) {
				case TOP_BAR -> easedWindow(this.revealElapsed, TOP_BAR_REVEAL_START, TOP_BAR_REVEAL_END);
				case PLAY_CARD -> easedWindow(this.revealElapsed, PLAY_CARD_REVEAL_START, PLAY_CARD_REVEAL_END);
				case PROFILE_CLUSTER -> easedWindow(this.revealElapsed, PROFILE_REVEAL_START, PROFILE_REVEAL_END);
			};
			case RETURN_FADE -> easedWindow(this.revealElapsed, 0.0f, RETURN_FADE_DURATION_SEC);
			case NONE -> 1.0f;
		};
	}

	private int getGroupOffsetY(RevealGroup group, float progress) {
		int slidePx = switch (this.revealMode) {
			case FULL_LAUNCH -> switch (group) {
				case TOP_BAR -> TOP_BAR_SLIDE_PX;
				case PLAY_CARD -> PLAY_CARD_SLIDE_PX;
				case PROFILE_CLUSTER -> PROFILE_SLIDE_PX;
			};
			case RETURN_FADE -> RETURN_SLIDE_PX;
			case NONE -> 0;
		};
		return Math.round((1.0f - progress) * slidePx);
	}

	private float getPlayerProgress() {
		return switch (this.revealMode) {
			case FULL_LAUNCH -> easedWindow(this.revealElapsed, PLAYER_REVEAL_START, PLAYER_REVEAL_END);
			case RETURN_FADE -> easedWindow(this.revealElapsed, 0.0f, RETURN_FADE_DURATION_SEC);
			case NONE -> 1.0f;
		};
	}

	private int getPlayerOffsetY(float progress) {
		int slidePx = switch (this.revealMode) {
			case FULL_LAUNCH -> PLAYER_SLIDE_PX;
			case RETURN_FADE -> RETURN_SLIDE_PX;
			case NONE -> 0;
		};
		return Math.round((1.0f - progress) * slidePx);
	}

	private float getFooterProgress() {
		return switch (this.revealMode) {
			case FULL_LAUNCH -> easedWindow(this.revealElapsed, FOOTER_REVEAL_START, FOOTER_REVEAL_END);
			case RETURN_FADE -> easedWindow(this.revealElapsed, 0.0f, RETURN_FADE_DURATION_SEC);
			case NONE -> 1.0f;
		};
	}

	private int getFooterOffsetY(float progress) {
		int slidePx = switch (this.revealMode) {
			case FULL_LAUNCH -> FOOTER_SLIDE_PX;
			case RETURN_FADE -> RETURN_SLIDE_PX;
			case NONE -> 0;
		};
		return Math.round((1.0f - progress) * slidePx);
	}

	private void applyRevealToWidgets() {
		float topBarProgress = this.getGroupProgress(RevealGroup.TOP_BAR);
		int topBarOffsetY = this.getGroupOffsetY(RevealGroup.TOP_BAR, topBarProgress);

		float playCardProgress = this.getGroupProgress(RevealGroup.PLAY_CARD);
		int playCardOffsetY = this.getGroupOffsetY(RevealGroup.PLAY_CARD, playCardProgress);

		float profileProgress = this.getGroupProgress(RevealGroup.PROFILE_CLUSTER);
		int profileOffsetY = this.getGroupOffsetY(RevealGroup.PROFILE_CLUSTER, profileProgress);

		for (AnimatedWidget entry : this.animatedWidgets) {
			float progress = switch (entry.group()) {
				case TOP_BAR -> topBarProgress;
				case PLAY_CARD -> playCardProgress;
				case PROFILE_CLUSTER -> profileProgress;
			};
			int offsetY = switch (entry.group()) {
				case TOP_BAR -> topBarOffsetY;
				case PLAY_CARD -> playCardOffsetY;
				case PROFILE_CLUSTER -> profileOffsetY;
			};
			entry.widget().setRevealAlpha(progress);
			entry.widget().setY(entry.baseY() + offsetY);
		}

		if (this.playerPreviewWidget != null) {
			float playerProgress = this.getPlayerProgress();
			this.playerPreviewWidget.setRevealAlpha(playerProgress);
			this.playerPreviewWidget.setY(this.playerStageBaseY + this.getPlayerOffsetY(playerProgress));
		}
	}

	private static float easedWindow(float elapsed, float start, float end) {
		if (elapsed <= start) {
			return 0.0f;
		}
		if (elapsed >= end || end <= start) {
			return 1.0f;
		}
		float t = (elapsed - start) / (end - start);
		float inv = 1.0f - t;
		return 1.0f - inv * inv * inv;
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

	private int getCardPadding() {
		return this.height < 280 ? COMPACT_CARD_PADDING : CARD_PADDING;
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
		if (this.allItemsButton != null) {
			int pad = this.getCardPadding();
			Text allLabel = this.getAllItemsText();
			int allWidth = Math.min(104, Math.max(72, MenuFonts.width(this.textRenderer, allLabel) + 14));
			this.allItemsButton.setMessage(allLabel);
			this.allItemsButton.setWidth(allWidth);
			this.allItemsButton.setX(this.playCardX + this.playCardWidth - pad - allWidth);
		}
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
		this.updateRevealAnimation();
		this.lobbyController.renderBackground(
			context,
			this.client,
			this.width,
			this.height,
			mouseX,
			mouseY,
			delta,
			() -> this.renderPanoramaBackground(context, delta)
		);

		if (this.revealMode == RevealMode.FULL_LAUNCH) {
			float backdropProgress = easedWindow(this.revealElapsed, BACKDROP_REVEAL_START, BACKDROP_REVEAL_END);
			if (backdropProgress < 0.999f) {
				float veilAlpha = 1.0f - backdropProgress;
				context.fill(0, 0, this.width, this.height, BentoTheme.withAlpha(BentoTheme.LAUNCH_VEIL_BASE, veilAlpha));
				context.fillGradient(
					0,
					0,
					this.width,
					this.height,
					BentoTheme.withAlpha(BentoTheme.LAUNCH_VEIL_FROST_TOP, veilAlpha),
					BentoTheme.LAUNCH_VEIL_FROST_BOTTOM
				);
			}
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.updateRevealAnimation();

		float topBarProgress = this.getGroupProgress(RevealGroup.TOP_BAR);
		int topBarOffsetY = this.getGroupOffsetY(RevealGroup.TOP_BAR, topBarProgress);

		float playCardProgress = this.getGroupProgress(RevealGroup.PLAY_CARD);
		int playCardOffsetY = this.getGroupOffsetY(RevealGroup.PLAY_CARD, playCardProgress);

		float profileProgress = this.getGroupProgress(RevealGroup.PROFILE_CLUSTER);
		int profileOffsetY = this.getGroupOffsetY(RevealGroup.PROFILE_CLUSTER, profileProgress);

		float footerProgress = this.getFooterProgress();
		int footerOffsetY = this.getFooterOffsetY(footerProgress);

		this.renderTopBarChrome(context, topBarProgress, topBarOffsetY);
		this.renderPlayCardChrome(context, playCardProgress, playCardOffsetY);
		this.renderBottomLeftCluster(context, profileProgress, profileOffsetY);
		this.renderFooter(context, footerProgress, footerOffsetY);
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

	private void renderTopBarChrome(DrawContext context, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		GlassBackdrop.drawTopStrip(context, this.width, TOP_BAR_HEIGHT, alpha);

		int textY = (TOP_BAR_HEIGHT - this.textRenderer.fontHeight) / 2 + 1 + offsetY;
		MenuFonts.drawBold(context, this.textRenderer, BRAND_TITLE, this.margin, textY, BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha));
	}

	private void renderPlayCardChrome(DrawContext context, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		int pad = this.getCardPadding();
		int cardY = this.playCardY + offsetY;
		int trackY = this.switchTrackY + offsetY;
		int iconRowY = this.previewRowY + offsetY;
		int cardFooterY = this.footerRowY + offsetY;

		GlassBackdrop.drawFrostedPanel(
			context,
			this.playCardX,
			cardY,
			this.playCardWidth,
			this.playCardHeight,
			PANEL_RADIUS,
			BentoTheme.GLASS_PANEL_BG,
			BentoTheme.BORDER_PANEL,
			BentoTheme.SPECULAR_TOP,
			false,
			alpha
		);

		// Segmented switcher recessed track (borderless for cleaner nesting)
		GlassBackdrop.fillRoundedRect(
			context,
			this.switchTrackX,
			trackY,
			this.switchTrackWidth,
			SWITCH_TRACK_HEIGHT,
			8,
			BentoTheme.withAlpha(BentoTheme.GLASS_SEGMENT_TRACK, alpha)
		);

		// Clean borderless preview icon tile
		GlassBackdrop.fillRoundedRect(
			context,
			this.previewIconX,
			iconRowY,
			PREVIEW_ICON_SIZE,
			PREVIEW_ICON_SIZE,
			10,
			BentoTheme.withAlpha(BentoTheme.PREVIEW_ICON_BG, alpha)
		);

		int iconCx = this.previewIconX + PREVIEW_ICON_SIZE / 2;
		int iconCy = iconRowY + PREVIEW_ICON_SIZE / 2;
		int iconColor = BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha);
		if (this.playMode == PlayMode.SINGLEPLAYER) {
			BentoTheme.drawWorldIcon(context, iconCx, iconCy, iconColor);
		} else {
			BentoTheme.drawGlobeIcon(context, iconCx, iconCy, iconColor);
		}

		// Status copy vertically centered beside the icon tile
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

		int copyHeight = this.textRenderer.fontHeight * 2 + 3;
		int copyY = iconRowY + (PREVIEW_ICON_SIZE - copyHeight) / 2 + 1;
		MenuFonts.drawBold(context, this.textRenderer, trimmedTitle, this.previewTextX, copyY, BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha));
		MenuFonts.draw(context, this.textRenderer, trimmedSubtitle, this.previewTextX, copyY + this.textRenderer.fontHeight + 3, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));

		// Compact card footer count label (left-aligned with All worlds/servers ghost button)
		String countLabel = count + " saved";
		int countY = cardFooterY + (FOOTER_BTN_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, this.textRenderer, countLabel, this.playCardX + pad, countY, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));
	}

	private void renderBottomLeftCluster(DrawContext context, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		Session session = this.client != null ? this.client.getSession() : null;
		String username = session != null && session.getUsername() != null && !session.getUsername().isBlank()
			? session.getUsername()
			: "Player";
		boolean online = isOnlineSession(session);
		String statusText = online ? "Online · Session" : "Offline · Local";

		int cardY = this.clusterY + offsetY;

		// Single unified frosted card for account summary + optional quick utility controls
		GlassBackdrop.drawFrostedPanel(
			context,
			this.accountCardX,
			cardY,
			this.accountCardWidth,
			CLUSTER_HEIGHT,
			CLUSTER_RADIUS,
			BentoTheme.GLASS_PANEL_BG,
			BentoTheme.BORDER_PANEL,
			BentoTheme.SPECULAR_TOP,
			false,
			alpha
		);

		int avatarX = this.accountCardX + 10;
		int avatarY = cardY + (CLUSTER_HEIGHT - AVATAR_SIZE) / 2;
		if (alpha > 0.05f) {
			this.renderAvatar(context, avatarX, avatarY, alpha);
		}

		// Subtle online/offline status dot with card-matched halo
		int dotSize = 6;
		int dotX = avatarX + AVATAR_SIZE - dotSize + 1;
		int dotY = avatarY + AVATAR_SIZE - dotSize + 1;
		GlassBackdrop.fillRoundedRect(context, dotX - 1, dotY - 1, dotSize + 2, dotSize + 2, 4, BentoTheme.withAlpha(0xCC0C1018, alpha));
		BentoTheme.drawStatusDot(context, dotX, dotY, dotSize, BentoTheme.withAlpha(online ? BentoTheme.STATUS_ONLINE : BentoTheme.STATUS_OFFLINE, alpha));

		int textX = avatarX + AVATAR_SIZE + 10;
		int textRight = this.showUtilityControls ? this.utilityDividerX - 8 : this.accountCardX + this.accountCardWidth - 10;
		int maxTextWidth = Math.max(24, textRight - textX);
		String trimmedName = MenuFonts.trimToWidth(this.textRenderer, username, maxTextWidth);
		String trimmedStatus = MenuFonts.trimToWidth(this.textRenderer, statusText, maxTextWidth);

		int blockHeight = this.textRenderer.fontHeight * 2 + 2;
		int textY = cardY + (CLUSTER_HEIGHT - blockHeight) / 2 + 1;
		MenuFonts.drawBold(context, this.textRenderer, trimmedName, textX, textY, BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha));
		MenuFonts.draw(context, this.textRenderer, trimmedStatus, textX, textY + this.textRenderer.fontHeight + 2, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));

		if (this.showUtilityControls) {
			int sepTop = cardY + (CLUSTER_HEIGHT - 18) / 2;
			context.fill(this.utilityDividerX, sepTop, this.utilityDividerX + 1, sepTop + 18, BentoTheme.withAlpha(BentoTheme.DIVIDER_SUBTLE, alpha));
		}
	}

	private void renderAvatar(DrawContext context, int x, int y, float alpha) {
		GlassBackdrop.fillRoundedRect(context, x, y, AVATAR_SIZE, AVATAR_SIZE, 5, BentoTheme.withAlpha(BentoTheme.PREVIEW_ICON_BG, alpha));
		boolean drawn = false;
		if (this.avatarSkinSupplier != null) {
			try {
				SkinTextures textures = this.avatarSkinSupplier.get();
				if (textures != null) {
					PlayerSkinDrawer.draw(context, textures, x, y, AVATAR_SIZE);
					if (alpha < 0.99f) {
						GlassBackdrop.fillRoundedRect(context, x, y, AVATAR_SIZE, AVATAR_SIZE, 5, BentoTheme.withAlpha(0xFF0C1018, 1.0f - alpha));
					}
					drawn = true;
				}
			} catch (RuntimeException ignored) {
				// Fall through to subtle fallback square
			}
		}

		if (!drawn) {
			GlassBackdrop.fillRoundedRect(context, x, y, AVATAR_SIZE, AVATAR_SIZE, 5, BentoTheme.withAlpha(BentoTheme.GLASS_CONTROL_HOVER, alpha));
		}
	}

	private void renderFooter(DrawContext context, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		GlassBackdrop.drawFooterEdgeGradient(context, this.width, this.height, alpha);

		String versionText = "  ·  Fabric " + SharedConstants.getGameVersion().name();
		String rightText = "Not affiliated with Mojang AB";

		int brandWidth = MenuFonts.boldWidth(this.textRenderer, BRAND_TITLE);
		int versionWidth = MenuFonts.width(this.textRenderer, versionText);
		int rightWidth = MenuFonts.width(this.textRenderer, rightText);
		int y = this.footerY + offsetY;

		MenuFonts.drawBold(context, this.textRenderer, BRAND_TITLE, this.margin, y, BentoTheme.withAlpha(BentoTheme.TEXT_SECONDARY, alpha));
		MenuFonts.draw(context, this.textRenderer, versionText, this.margin + brandWidth, y, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));

		if (this.margin + brandWidth + versionWidth + 16 < this.width - this.margin - rightWidth) {
			MenuFonts.draw(context, this.textRenderer, rightText, this.width - this.margin - rightWidth, y, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));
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
