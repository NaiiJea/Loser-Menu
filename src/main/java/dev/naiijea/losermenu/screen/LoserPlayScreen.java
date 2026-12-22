package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.AddServerScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.level.storage.LevelStorage;
import net.minecraft.world.level.storage.LevelSummary;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Custom monochrome frosted-glass Play screen with a segmented Singleplayer / Multiplayer
 * switcher, scrollable local world and saved server lists, and clean fallbacks to vanilla
 * creation/management screens.
 */
public class LoserPlayScreen extends Screen {
	public enum Tab {
		SINGLEPLAYER,
		MULTIPLAYER
	}

	private static final String BRAND_TITLE = "LOSER";
	private static final int TOP_BAR_HEIGHT = 40;
	private static final int UTILITY_BUTTON_SIZE = 24;
	private static final int PANEL_RADIUS = 14;
	private static final int CARD_PADDING = 14;
	private static final int SWITCH_TRACK_HEIGHT = 28;
	private static final int ROW_HEIGHT = 40;
	private static final int ROW_GAP = 6;
	private static final int LIST_PAD = 8;
	private static final int ACTION_HEIGHT = 28;
	private static final float FADE_DURATION_SEC = 0.20f;
	private static final int FADE_SLIDE_PX = 4;
	private static final long DOUBLE_CLICK_MS = 300L;

	private final Screen parent;
	private final LobbySceneController lobbyController;
	private Tab activeTab;
	private boolean hasModMenu;

	// Data state
	private final List<LevelSummary> worlds = new ArrayList<>();
	private boolean loadingWorlds;
	private boolean worldsLoadedOnce;
	private int selectedWorldIndex = -1;

	private @Nullable ServerList serverList;
	private final List<ServerInfo> servers = new ArrayList<>();
	private int selectedServerIndex = -1;

	// Scroll & click state
	private float scrollOffset;
	private float targetScrollOffset;
	private long lastFrameNanos;
	private int lastClickedIndex = -1;
	private long lastClickTimeMs;

	// Layout bounds
	private int margin;
	private int footerY;
	private int cardX;
	private int cardY;
	private int cardWidth;
	private int cardHeight;
	private int switchTrackX;
	private int switchTrackY;
	private int switchTrackWidth;
	private int listX;
	private int listY;
	private int listWidth;
	private int listHeight;

	// Widgets
	private GlassButtonWidget singleplayerTab;
	private GlassButtonWidget multiplayerTab;
	private GlassButtonWidget primaryActionButton;
	private final List<GlassButtonWidget> trackedWidgets = new ArrayList<>();
	private final List<Integer> trackedWidgetBaseY = new ArrayList<>();
	private final List<GlassButtonWidget> actionWidgets = new ArrayList<>();

	// Subtle entry fade
	private boolean attachPending = true;
	private float fadeElapsed;
	private boolean fadeFinished;
	private boolean fadeClockStarted;
	private long lastFadeNanos;

	public LoserPlayScreen(Screen parent, @Nullable LobbySceneController lobbyController, Tab initialTab) {
		super(Text.literal(BRAND_TITLE));
		this.parent = parent;
		this.lobbyController = lobbyController != null ? lobbyController : new LobbySceneController();
		this.activeTab = initialTab != null ? initialTab : Tab.SINGLEPLAYER;
		this.lastFrameNanos = System.nanoTime();
	}

	@Override
	protected void init() {
		this.lobbyController.onScreenAttach(this.client, this.width, this.height);
		this.hasModMenu = FabricLoader.getInstance().isModLoaded("modmenu");
		this.margin = Math.max(16, Math.min(28, this.width / 28));
		this.footerY = this.height - 15;

		this.trackedWidgets.clear();
		this.trackedWidgetBaseY.clear();
		this.actionWidgets.clear();

		if (this.attachPending) {
			this.attachPending = false;
			this.fadeElapsed = 0.0f;
			this.fadeFinished = false;
			this.fadeClockStarted = false;
		}

		this.loadServers();
		if (!this.worldsLoadedOnce && !this.loadingWorlds) {
			this.loadWorldsAsync();
		}

		// Top bar matching LoserTitleScreen
		int brandWidth = MenuFonts.boldWidth(this.textRenderer, BRAND_TITLE);
		int brandRight = this.margin + brandWidth;

		int quitX = this.width - this.margin - UTILITY_BUTTON_SIZE;
		int utilY = (TOP_BAR_HEIGHT - UTILITY_BUTTON_SIZE) / 2;
		int fullscreenX = quitX - 6 - UTILITY_BUTTON_SIZE;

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

		this.addTrackedButton(new GlassButtonWidget(
			navX,
			navY,
			playTabWidth,
			navHeight,
			playLabel,
			GlassButtonWidget.Variant.NAV_TAB,
			true,
			null,
			() -> {
				if (this.primaryActionButton != null) {
					this.setFocused(this.primaryActionButton);
				}
			}
		));
		navX += playTabWidth + navGap;

		if (this.hasModMenu) {
			this.addTrackedButton(new GlassButtonWidget(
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

		this.addTrackedButton(new GlassButtonWidget(
			navX,
			navY,
			optionsTabWidth,
			navHeight,
			optionsLabel,
			GlassButtonWidget.Variant.NAV_TAB,
			false,
			null,
			() -> this.client.setScreen(new LoserSettingsScreen(this.parent, this.lobbyController))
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
		this.addTrackedButton(fullscreenButton);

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
		this.addTrackedButton(quitButton);

		// Centered frosted card layout
		this.cardWidth = Math.min(540, Math.max(300, this.width - this.margin * 2));
		int availableHeight = Math.max(180, this.height - TOP_BAR_HEIGHT - 56);
		this.cardHeight = Math.min(360, availableHeight);
		this.cardX = (this.width - this.cardWidth) / 2;
		this.cardY = TOP_BAR_HEIGHT + Math.max(8, (this.footerY - 12 - TOP_BAR_HEIGHT - this.cardHeight) / 2);

		// Header row: Back button (left) + Segmented Singleplayer/Multiplayer switch (right)
		int headerY = this.cardY + CARD_PADDING;
		Text backLabel = Text.literal("← Back");
		int backWidth = Math.max(58, MenuFonts.width(this.textRenderer, backLabel) + 16);
		GlassButtonWidget backButton = new GlassButtonWidget(
			this.cardX + CARD_PADDING,
			headerY + (SWITCH_TRACK_HEIGHT - 22) / 2,
			backWidth,
			22,
			backLabel,
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			this::close
		);
		this.addTrackedButton(backButton);

		this.switchTrackWidth = Math.min(240, Math.max(168, this.cardWidth - CARD_PADDING * 2 - backWidth - 12));
		this.switchTrackX = this.cardX + this.cardWidth - CARD_PADDING - this.switchTrackWidth;
		this.switchTrackY = headerY;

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
			this.activeTab == Tab.SINGLEPLAYER,
			null,
			() -> this.switchTab(Tab.SINGLEPLAYER)
		);
		this.multiplayerTab = new GlassButtonWidget(
			this.switchTrackX + segPad + segWidth,
			this.switchTrackY + segPad,
			segRightWidth,
			segHeight,
			Text.translatable("menu.multiplayer"),
			GlassButtonWidget.Variant.SEGMENT,
			this.activeTab == Tab.MULTIPLAYER,
			null,
			() -> this.switchTab(Tab.MULTIPLAYER)
		);
		this.addTrackedButton(this.singleplayerTab);
		this.addTrackedButton(this.multiplayerTab);

		// Recessed scrollable list viewport
		this.listX = this.cardX + CARD_PADDING;
		this.listY = headerY + SWITCH_TRACK_HEIGHT + 12;
		this.listWidth = this.cardWidth - CARD_PADDING * 2;
		int actionRowY = this.cardY + this.cardHeight - CARD_PADDING - ACTION_HEIGHT;
		this.listHeight = Math.max(60, actionRowY - 12 - this.listY);

		this.rebuildActionRow(actionRowY);
		this.clampScrollTarget();
		this.scrollOffset = MathHelper.clamp(this.scrollOffset, 0.0f, this.getMaxScroll());
		this.applyFadeToWidgets();
	}

	private void rebuildActionRow(int actionRowY) {
		for (GlassButtonWidget widget : this.actionWidgets) {
			this.remove(widget);
			int idx = this.trackedWidgets.indexOf(widget);
			if (idx >= 0) {
				this.trackedWidgets.remove(idx);
				this.trackedWidgetBaseY.remove(idx);
			}
		}
		this.actionWidgets.clear();

		int x = this.cardX + CARD_PADDING;
		int rightEdge = this.cardX + this.cardWidth - CARD_PADDING;

		if (this.activeTab == Tab.SINGLEPLAYER) {
			int playW = 104;
			this.primaryActionButton = new GlassButtonWidget(
				x,
				actionRowY,
				playW,
				ACTION_HEIGHT,
				Text.literal("Play"),
				GlassButtonWidget.Variant.PRIMARY,
				false,
				"→",
				this::launchSelectedWorld
			);
			this.primaryActionButton.active = this.hasValidSelectedWorld();
			this.addActionButton(this.primaryActionButton);
			x += playW + 8;

			Text newWorldLabel = Text.literal("New World");
			int newWorldW = Math.max(76, MenuFonts.width(this.textRenderer, newWorldLabel) + 18);
			this.addActionButton(new GlassButtonWidget(
				x,
				actionRowY + 3,
				newWorldW,
				22,
				newWorldLabel,
				GlassButtonWidget.Variant.SUBTLE_PILL,
				false,
				null,
				() -> CreateWorldScreen.show(this.client, () -> {
					this.worldsLoadedOnce = false;
					this.client.setScreen(this);
				})
			));

			Text vanillaLabel = Text.literal("Vanilla Worlds →");
			int vanillaW = Math.max(88, MenuFonts.width(this.textRenderer, vanillaLabel) + 16);
			if (rightEdge - vanillaW > x + newWorldW + 8) {
				this.addActionButton(new GlassButtonWidget(
					rightEdge - vanillaW,
					actionRowY + 3,
					vanillaW,
					22,
					vanillaLabel,
					GlassButtonWidget.Variant.SUBTLE_PILL,
					false,
					null,
					() -> this.client.setScreen(new SelectWorldScreen(this))
				));
			}
		} else {
			int joinW = 104;
			this.primaryActionButton = new GlassButtonWidget(
				x,
				actionRowY,
				joinW,
				ACTION_HEIGHT,
				Text.literal("Join"),
				GlassButtonWidget.Variant.PRIMARY,
				false,
				"→",
				this::joinSelectedServer
			);
			this.primaryActionButton.active = this.hasValidSelectedServer();
			this.addActionButton(this.primaryActionButton);
			x += joinW + 8;

			Text addLabel = Text.literal("Add Server");
			int addW = Math.max(74, MenuFonts.width(this.textRenderer, addLabel) + 16);
			this.addActionButton(new GlassButtonWidget(
				x,
				actionRowY + 3,
				addW,
				22,
				addLabel,
				GlassButtonWidget.Variant.SUBTLE_PILL,
				false,
				null,
				this::openAddServerDialog
			));
			x += addW + 6;

			Text refreshLabel = Text.literal("Refresh");
			int refreshW = Math.max(58, MenuFonts.width(this.textRenderer, refreshLabel) + 16);
			this.addActionButton(new GlassButtonWidget(
				x,
				actionRowY + 3,
				refreshW,
				22,
				refreshLabel,
				GlassButtonWidget.Variant.SUBTLE_PILL,
				false,
				null,
				this::refreshServers
			));

			Text vanillaLabel = Text.literal("Vanilla Servers →");
			int vanillaW = Math.max(92, MenuFonts.width(this.textRenderer, vanillaLabel) + 16);
			if (rightEdge - vanillaW > x + refreshW + 8) {
				this.addActionButton(new GlassButtonWidget(
					rightEdge - vanillaW,
					actionRowY + 3,
					vanillaW,
					22,
					vanillaLabel,
					GlassButtonWidget.Variant.SUBTLE_PILL,
					false,
					null,
					() -> this.client.setScreen(new MultiplayerScreen(this))
				));
			}
		}

		this.setInitialFocus(this.primaryActionButton);
	}

	private void addTrackedButton(GlassButtonWidget button) {
		this.trackedWidgets.add(button);
		this.trackedWidgetBaseY.add(button.getY());
		this.addDrawableChild(button);
	}

	private void addActionButton(GlassButtonWidget button) {
		this.actionWidgets.add(button);
		this.addTrackedButton(button);
	}

	private void switchTab(Tab tab) {
		if (this.activeTab == tab) {
			return;
		}
		this.activeTab = tab;
		if (this.singleplayerTab != null) {
			this.singleplayerTab.setSelected(tab == Tab.SINGLEPLAYER);
		}
		if (this.multiplayerTab != null) {
			this.multiplayerTab.setSelected(tab == Tab.MULTIPLAYER);
		}
		this.scrollOffset = 0.0f;
		this.targetScrollOffset = 0.0f;
		this.lastClickedIndex = -1;

		if (tab == Tab.SINGLEPLAYER && !this.worldsLoadedOnce && !this.loadingWorlds) {
			this.loadWorldsAsync();
		} else if (tab == Tab.MULTIPLAYER) {
			this.loadServers();
		}

		int actionRowY = this.cardY + this.cardHeight - CARD_PADDING - ACTION_HEIGHT;
		this.rebuildActionRow(actionRowY);
		this.applyFadeToWidgets();
	}

	private void loadWorldsAsync() {
		if (this.client == null) {
			return;
		}
		this.loadingWorlds = true;
		try {
			LevelStorage storage = this.client.getLevelStorage();
			LevelStorage.LevelList list = storage.getLevelList();
			storage.loadSummaries(list).whenComplete((summaries, throwable) -> this.client.execute(() -> {
				this.loadingWorlds = false;
				this.worldsLoadedOnce = true;
				this.worlds.clear();
				if (throwable != null) {
					LoserMenuClient.LOGGER.warn("Failed to load local world summaries.", throwable);
				} else if (summaries != null) {
					List<LevelSummary> sorted = new ArrayList<>(summaries);
					Collections.sort(sorted);
					this.worlds.addAll(sorted);
				}
				if (this.worlds.isEmpty()) {
					this.selectedWorldIndex = -1;
				} else if (this.selectedWorldIndex < 0 || this.selectedWorldIndex >= this.worlds.size()) {
					this.selectedWorldIndex = 0;
				}
				this.clampScrollTarget();
				this.updatePrimaryActionEnabled();
			}));
		} catch (RuntimeException e) {
			this.loadingWorlds = false;
			this.worldsLoadedOnce = true;
			LoserMenuClient.LOGGER.warn("Failed to query saved worlds.", e);
		}
	}

	private void loadServers() {
		if (this.client == null) {
			return;
		}
		this.servers.clear();
		try {
			ServerList list = new ServerList(this.client);
			list.loadFile();
			this.serverList = list;
			for (int i = 0; i < list.size(); i++) {
				this.servers.add(list.get(i));
			}
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.warn("Failed to load saved server list.", e);
		}
		if (this.servers.isEmpty()) {
			this.selectedServerIndex = -1;
		} else if (this.selectedServerIndex < 0 || this.selectedServerIndex >= this.servers.size()) {
			this.selectedServerIndex = 0;
		}
		this.updatePrimaryActionEnabled();
	}

	private void refreshServers() {
		this.loadServers();
		this.clampScrollTarget();
	}

	private void openAddServerDialog() {
		if (this.client == null) {
			return;
		}
		ServerInfo newServer = new ServerInfo(
			I18n.translate("selectServer.defaultName"),
			"",
			ServerInfo.ServerType.OTHER
		);
		this.client.setScreen(new AddServerScreen(
			this,
			Text.translatable("addServer.title"),
			confirmed -> {
				if (confirmed && !newServer.address.isBlank()) {
					try {
						ServerList list = this.serverList != null ? this.serverList : new ServerList(this.client);
						if (this.serverList == null) {
							list.loadFile();
						}
						list.add(newServer, false);
						list.saveFile();
						this.serverList = list;
					} catch (RuntimeException e) {
						LoserMenuClient.LOGGER.warn("Failed to save new server entry.", e);
					}
				}
				this.loadServers();
				this.client.setScreen(this);
			},
			newServer
		));
	}

	private boolean hasValidSelectedWorld() {
		return this.selectedWorldIndex >= 0 && this.selectedWorldIndex < this.worlds.size();
	}

	private boolean hasValidSelectedServer() {
		return this.selectedServerIndex >= 0 && this.selectedServerIndex < this.servers.size();
	}

	private void updatePrimaryActionEnabled() {
		if (this.primaryActionButton != null) {
			this.primaryActionButton.active = this.activeTab == Tab.SINGLEPLAYER
				? this.hasValidSelectedWorld()
				: this.hasValidSelectedServer();
		}
	}

	private void launchSelectedWorld() {
		if (this.client == null || !this.hasValidSelectedWorld()) {
			return;
		}
		LevelSummary summary = this.worlds.get(this.selectedWorldIndex);
		if (summary.isSelectable() && !summary.isLocked() && !summary.requiresConversion()) {
			try {
				this.client.createIntegratedServerLoader().start(summary.getName(), () -> this.client.setScreen(this));
				return;
			} catch (RuntimeException e) {
				LoserMenuClient.LOGGER.warn("Failed to launch world directly; falling back to vanilla screen.", e);
			}
		}
		this.client.setScreen(new SelectWorldScreen(this));
	}

	private void joinSelectedServer() {
		if (this.client == null || !this.hasValidSelectedServer()) {
			return;
		}
		ServerInfo server = this.servers.get(this.selectedServerIndex);
		if (server.address == null || !ServerAddress.isValid(server.address)) {
			this.client.setScreen(new MultiplayerScreen(this));
			return;
		}
		ConnectScreen.connect(this, this.client, ServerAddress.parse(server.address), server, false, null);
	}

	@Override
	public void close() {
		if (this.client != null) {
			this.client.setScreen(this.parent);
		}
	}

	@Override
	public void removed() {
		this.attachPending = true;
		super.removed();
	}

	private int getItemCount() {
		return this.activeTab == Tab.SINGLEPLAYER ? this.worlds.size() : this.servers.size();
	}

	private float getMaxScroll() {
		int count = this.getItemCount();
		if (count <= 0) {
			return 0.0f;
		}
		int contentHeight = LIST_PAD * 2 + count * ROW_HEIGHT + Math.max(0, count - 1) * ROW_GAP;
		return Math.max(0.0f, contentHeight - this.listHeight);
	}

	private void clampScrollTarget() {
		this.targetScrollOffset = MathHelper.clamp(this.targetScrollOffset, 0.0f, this.getMaxScroll());
	}

	private void ensureRowVisible(int index) {
		if (index < 0) {
			return;
		}
		int rowTop = LIST_PAD + index * (ROW_HEIGHT + ROW_GAP);
		int rowBottom = rowTop + ROW_HEIGHT;
		if (rowTop < this.targetScrollOffset + LIST_PAD) {
			this.targetScrollOffset = Math.max(0.0f, rowTop - LIST_PAD);
		} else if (rowBottom > this.targetScrollOffset + this.listHeight - LIST_PAD) {
			this.targetScrollOffset = rowBottom - this.listHeight + LIST_PAD;
		}
		this.clampScrollTarget();
	}

	private void updateFade() {
		if (this.fadeFinished) {
			return;
		}
		long now = System.nanoTime();
		if (!this.fadeClockStarted) {
			this.fadeClockStarted = true;
			this.lastFadeNanos = now;
			this.applyFadeToWidgets();
			return;
		}
		float dt = Math.max(0.0f, Math.min(0.05f, (now - this.lastFadeNanos) / 1_000_000_000.0f));
		this.lastFadeNanos = now;
		this.fadeElapsed = Math.min(FADE_DURATION_SEC, this.fadeElapsed + dt);
		if (this.fadeElapsed >= FADE_DURATION_SEC) {
			this.fadeFinished = true;
		}
		this.applyFadeToWidgets();
	}

	private float getFadeProgress() {
		if (this.fadeFinished) {
			return 1.0f;
		}
		float t = MathHelper.clamp(this.fadeElapsed / FADE_DURATION_SEC, 0.0f, 1.0f);
		float inv = 1.0f - t;
		return 1.0f - inv * inv * inv;
	}

	private int getFadeOffsetY(float progress) {
		return Math.round((1.0f - progress) * FADE_SLIDE_PX);
	}

	private void applyFadeToWidgets() {
		float progress = this.getFadeProgress();
		int offsetY = this.getFadeOffsetY(progress);
		for (int i = 0; i < this.trackedWidgets.size(); i++) {
			GlassButtonWidget widget = this.trackedWidgets.get(i);
			widget.setRevealAlpha(progress);
			widget.setY(this.trackedWidgetBaseY.get(i) + offsetY);
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		this.updateFade();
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
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.updateFade();
		long now = System.nanoTime();
		float dt = Math.max(0.001f, Math.min(0.05f, (now - this.lastFrameNanos) / 1_000_000_000.0f));
		this.lastFrameNanos = now;
		this.scrollOffset += (this.targetScrollOffset - this.scrollOffset) * (1.0f - (float) Math.exp(-16.0f * dt));
		if (Math.abs(this.targetScrollOffset - this.scrollOffset) < 0.25f) {
			this.scrollOffset = this.targetScrollOffset;
		}

		float alpha = this.getFadeProgress();
		int offsetY = this.getFadeOffsetY(alpha);

		this.renderTopBar(context, alpha, offsetY);
		this.renderCard(context, mouseX, mouseY, alpha, offsetY);
		this.renderFooter(context, alpha, offsetY);
		super.render(context, mouseX, mouseY, delta);
	}

	private void renderTopBar(DrawContext context, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		GlassBackdrop.drawTopStrip(context, this.width, TOP_BAR_HEIGHT, alpha);
		int textY = (TOP_BAR_HEIGHT - this.textRenderer.fontHeight) / 2 + 1 + offsetY;
		MenuFonts.drawBold(context, this.textRenderer, BRAND_TITLE, this.margin, textY, BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha));
	}

	private void renderCard(DrawContext context, int mouseX, int mouseY, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		int cy = this.cardY + offsetY;
		int trackY = this.switchTrackY + offsetY;
		int ly = this.listY + offsetY;

		GlassBackdrop.drawFrostedPanel(
			context,
			this.cardX,
			cy,
			this.cardWidth,
			this.cardHeight,
			PANEL_RADIUS,
			BentoTheme.GLASS_PANEL_BG,
			BentoTheme.BORDER_PANEL,
			BentoTheme.SPECULAR_TOP,
			false,
			alpha
		);

		GlassBackdrop.fillRoundedRect(
			context,
			this.switchTrackX,
			trackY,
			this.switchTrackWidth,
			SWITCH_TRACK_HEIGHT,
			8,
			BentoTheme.withAlpha(BentoTheme.GLASS_SEGMENT_TRACK, alpha)
		);

		GlassBackdrop.fillRoundedRect(
			context,
			this.listX,
			ly,
			this.listWidth,
			this.listHeight,
			10,
			BentoTheme.withAlpha(BentoTheme.GLASS_SEGMENT_TRACK, alpha)
		);

		int count = this.getItemCount();
		if (this.activeTab == Tab.SINGLEPLAYER && this.loadingWorlds && count == 0) {
			this.drawCenteredListMessage(context, "Loading worlds...", ly, alpha);
		} else if (count == 0) {
			String empty = this.activeTab == Tab.SINGLEPLAYER ? "No saved worlds yet" : "No saved servers yet";
			this.drawCenteredListMessage(context, empty, ly, alpha);
		} else {
			context.enableScissor(this.listX, ly, this.listX + this.listWidth, ly + this.listHeight);
			float maxScroll = this.getMaxScroll();
			int scrollbarReserve = maxScroll > 1.0f ? 10 : 0;
			int rowX = this.listX + LIST_PAD;
			int rowW = this.listWidth - LIST_PAD * 2 - scrollbarReserve;

			for (int i = 0; i < count; i++) {
				int rowY = ly + LIST_PAD + i * (ROW_HEIGHT + ROW_GAP) - Math.round(this.scrollOffset);
				if (rowY + ROW_HEIGHT < ly || rowY > ly + this.listHeight) {
					continue;
				}
				boolean hovered = mouseX >= rowX && mouseX <= rowX + rowW
					&& mouseY >= Math.max(ly, rowY) && mouseY <= Math.min(ly + this.listHeight, rowY + ROW_HEIGHT);
				boolean selected = this.activeTab == Tab.SINGLEPLAYER
					? i == this.selectedWorldIndex
					: i == this.selectedServerIndex;

				String title;
				String subtitle;
				String hint = (selected || hovered)
					? (this.activeTab == Tab.SINGLEPLAYER ? "Play →" : "Join →")
					: null;

				if (this.activeTab == Tab.SINGLEPLAYER) {
					LevelSummary summary = this.worlds.get(i);
					title = summary.getDisplayName();
					String mode = summary.isHardcore() ? "Hardcore" : summary.getGameMode().getSimpleTranslatableName().getString();
					String version = summary.getVersion().getString();
					subtitle = mode + (version.isBlank() ? "" : " · " + version) + " · " + summary.getName();
				} else {
					ServerInfo server = this.servers.get(i);
					title = (server.name != null && !server.name.isBlank()) ? server.name : "Minecraft Server";
					subtitle = server.address != null ? server.address : "";
				}

				int bg = selected
					? 0x28FFFFFF
					: (hovered ? BentoTheme.GLASS_CONTROL_HOVER : BentoTheme.GLASS_CONTROL_BG);
				int border = selected
					? BentoTheme.BORDER_HOVER
					: (hovered ? BentoTheme.BORDER_PANEL : BentoTheme.BORDER_SUBTLE);

				GlassBackdrop.fillRoundedRect(context, rowX, rowY, rowW, ROW_HEIGHT, 8, BentoTheme.withAlpha(bg, alpha));
				GlassBackdrop.drawRoundedBorder(context, rowX, rowY, rowW, ROW_HEIGHT, 8, BentoTheme.withAlpha(border, alpha));

				int padX = 12;
				int hintReserve = 0;
				if (hint != null) {
					int hw = MenuFonts.width(this.textRenderer, hint);
					hintReserve = hw + 10;
					int hx = rowX + rowW - padX - hw;
					int hy = rowY + (ROW_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
					MenuFonts.draw(context, this.textRenderer, hint, hx, hy, BentoTheme.withAlpha(selected ? BentoTheme.TEXT_PRIMARY : BentoTheme.TEXT_SECONDARY, alpha));
				}

				int maxTextW = Math.max(24, rowW - padX * 2 - hintReserve);
				String trimmedTitle = MenuFonts.trimToWidth(this.textRenderer, title, maxTextW);
				String trimmedSub = MenuFonts.trimToWidth(this.textRenderer, subtitle, maxTextW);
				int blockH = this.textRenderer.fontHeight * 2 + 2;
				int textY = rowY + (ROW_HEIGHT - blockH) / 2 + 1;
				MenuFonts.drawBold(context, this.textRenderer, trimmedTitle, rowX + padX, textY, BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha));
				MenuFonts.draw(context, this.textRenderer, trimmedSub, rowX + padX, textY + this.textRenderer.fontHeight + 2, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));
			}
			context.disableScissor();

			if (maxScroll > 1.0f) {
				int trackTop = ly + 6;
				int trackH = this.listHeight - 12;
				float visibleRatio = MathHelper.clamp(this.listHeight / (this.listHeight + maxScroll), 0.12f, 1.0f);
				int thumbH = Math.max(20, Math.round(trackH * visibleRatio));
				int thumbY = trackTop + Math.round((this.scrollOffset / maxScroll) * (trackH - thumbH));
				int thumbX = this.listX + this.listWidth - 6;
				GlassBackdrop.fillRoundedRect(context, thumbX, thumbY, 3, thumbH, 2, BentoTheme.withAlpha(0x40FFFFFF, alpha));
			}
		}
	}

	private void drawCenteredListMessage(DrawContext context, String message, int ly, float alpha) {
		int tw = MenuFonts.width(this.textRenderer, message);
		int tx = this.listX + (this.listWidth - tw) / 2;
		int ty = ly + (this.listHeight - this.textRenderer.fontHeight) / 2 + 1;
		MenuFonts.draw(context, this.textRenderer, message, tx, ty, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));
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

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (super.mouseClicked(click, doubled)) {
			return true;
		}
		if (click.button() != 0) {
			return false;
		}
		double mx = click.x();
		double my = click.y();
		if (mx >= this.listX && mx <= this.listX + this.listWidth && my >= this.listY && my <= this.listY + this.listHeight) {
			int count = this.getItemCount();
			if (count <= 0) {
				return false;
			}
			float localY = (float) (my - this.listY - LIST_PAD + this.scrollOffset);
			if (localY < 0.0f) {
				return false;
			}
			int stride = ROW_HEIGHT + ROW_GAP;
			int idx = (int) (localY / stride);
			float inRow = localY - idx * stride;
			if (idx >= 0 && idx < count && inRow <= ROW_HEIGHT) {
				long now = System.currentTimeMillis();
				boolean isDoubleClick = doubled || (idx == this.lastClickedIndex && (now - this.lastClickTimeMs) < DOUBLE_CLICK_MS);
				this.lastClickedIndex = idx;
				this.lastClickTimeMs = now;

				if (this.activeTab == Tab.SINGLEPLAYER) {
					this.selectedWorldIndex = idx;
				} else {
					this.selectedServerIndex = idx;
				}
				this.updatePrimaryActionEnabled();
				this.setFocused(null);

				if (isDoubleClick) {
					if (this.activeTab == Tab.SINGLEPLAYER) {
						this.launchSelectedWorld();
					} else {
						this.joinSelectedServer();
					}
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (mouseX >= this.listX && mouseX <= this.listX + this.listWidth && mouseY >= this.listY && mouseY <= this.listY + this.listHeight) {
			float maxScroll = this.getMaxScroll();
			if (maxScroll > 0.0f) {
				this.targetScrollOffset = MathHelper.clamp(this.targetScrollOffset - (float) verticalAmount * 26.0f, 0.0f, maxScroll);
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		int count = this.getItemCount();
		if (key == GLFW.GLFW_KEY_UP && count > 0) {
			if (this.activeTab == Tab.SINGLEPLAYER) {
				this.selectedWorldIndex = Math.max(0, this.selectedWorldIndex - 1);
				this.ensureRowVisible(this.selectedWorldIndex);
			} else {
				this.selectedServerIndex = Math.max(0, this.selectedServerIndex - 1);
				this.ensureRowVisible(this.selectedServerIndex);
			}
			this.updatePrimaryActionEnabled();
			return true;
		}
		if (key == GLFW.GLFW_KEY_DOWN && count > 0) {
			if (this.activeTab == Tab.SINGLEPLAYER) {
				this.selectedWorldIndex = Math.min(count - 1, this.selectedWorldIndex + 1);
				this.ensureRowVisible(this.selectedWorldIndex);
			} else {
				this.selectedServerIndex = Math.min(count - 1, this.selectedServerIndex + 1);
				this.ensureRowVisible(this.selectedServerIndex);
			}
			this.updatePrimaryActionEnabled();
			return true;
		}
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			Element focused = this.getFocused();
			if (focused == null) {
				if (this.activeTab == Tab.SINGLEPLAYER && this.hasValidSelectedWorld()) {
					this.launchSelectedWorld();
					return true;
				}
				if (this.activeTab == Tab.MULTIPLAYER && this.hasValidSelectedServer()) {
					this.joinSelectedServer();
					return true;
				}
			}
		}
		return super.keyPressed(input);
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
