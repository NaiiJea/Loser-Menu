package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.ControlsOptionsScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.SoundOptionsScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom monochrome frosted-glass Settings screen linking directly to Minecraft's
 * standard settings pages with a clean Vanilla Options fallback.
 */
public class LoserSettingsScreen extends Screen {
	private static final String BRAND_TITLE = "LOSER";
	private static final int TOP_BAR_HEIGHT = 40;
	private static final int UTILITY_BUTTON_SIZE = 24;
	private static final int PANEL_RADIUS = 14;
	private static final int CARD_PADDING = 18;
	private static final int OPTION_HEIGHT = 46;
	private static final int OPTION_GAP = 10;
	private static final float FADE_DURATION_SEC = 0.20f;
	private static final int FADE_SLIDE_PX = 4;

	private final Screen parent;
	private final LobbySceneController lobbyController;
	private boolean hasModMenu;

	private int margin;
	private int footerY;
	private int cardX;
	private int cardY;
	private int cardWidth;
	private int cardHeight;

	private final List<GlassButtonWidget> trackedWidgets = new ArrayList<>();
	private final List<Integer> trackedWidgetBaseY = new ArrayList<>();

	private boolean attachPending = true;
	private float fadeElapsed;
	private boolean fadeFinished;
	private boolean fadeClockStarted;
	private long lastFadeNanos;

	public LoserSettingsScreen(Screen parent, @Nullable LobbySceneController lobbyController) {
		super(Text.literal(BRAND_TITLE));
		this.parent = parent;
		this.lobbyController = lobbyController != null ? lobbyController : new LobbySceneController();
	}

	@Override
	protected void init() {
		this.lobbyController.onScreenAttach(this.client, this.width, this.height);
		this.hasModMenu = FabricLoader.getInstance().isModLoaded("modmenu");
		this.margin = Math.max(16, Math.min(28, this.width / 28));
		this.footerY = this.height - 15;

		this.trackedWidgets.clear();
		this.trackedWidgetBaseY.clear();

		if (this.attachPending) {
			this.attachPending = false;
			this.fadeElapsed = 0.0f;
			this.fadeFinished = false;
			this.fadeClockStarted = false;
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
			false,
			null,
			() -> this.client.setScreen(new LoserPlayScreen(this.parent, this.lobbyController, LoserPlayScreen.Tab.SINGLEPLAYER))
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
			true,
			null,
			() -> {}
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

		// Centered monochrome frosted settings card
		int headerHeight = this.textRenderer.fontHeight * 2 + 4;
		int gridHeight = OPTION_HEIGHT * 3 + OPTION_GAP * 2;
		int footerRowHeight = 22;

		this.cardWidth = Math.min(480, Math.max(280, this.width - this.margin * 2));
		this.cardHeight = CARD_PADDING + headerHeight + 16 + gridHeight + 16 + footerRowHeight + CARD_PADDING;
		this.cardX = (this.width - this.cardWidth) / 2;
		this.cardY = TOP_BAR_HEIGHT + Math.max(8, (this.footerY - 12 - TOP_BAR_HEIGHT - this.cardHeight) / 2);

		int gridX = this.cardX + CARD_PADDING;
		int gridY = this.cardY + CARD_PADDING + headerHeight + 16;
		int colWidth = (this.cardWidth - CARD_PADDING * 2 - OPTION_GAP) / 2;
		int rightColX = gridX + colWidth + OPTION_GAP;

		GlassButtonWidget videoButton = this.createOptionCard(
			gridX,
			gridY,
			colWidth,
			"Video",
			"Display, graphics & shaders",
			() -> this.client.setScreen(new VideoOptionsScreen(this, this.client, this.client.options))
		);
		this.createOptionCard(
			rightColX,
			gridY,
			colWidth,
			"Audio",
			"Music, volume & output device",
			() -> this.client.setScreen(new SoundOptionsScreen(this, this.client.options))
		);
		this.createOptionCard(
			gridX,
			gridY + OPTION_HEIGHT + OPTION_GAP,
			colWidth,
			"Controls",
			"Keybinds & mouse sensitivity",
			() -> this.client.setScreen(new ControlsOptionsScreen(this, this.client.options))
		);
		this.createOptionCard(
			rightColX,
			gridY + OPTION_HEIGHT + OPTION_GAP,
			colWidth,
			"Language",
			"Interface locale & font",
			() -> this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager()))
		);
		this.createOptionCard(
			gridX,
			gridY + (OPTION_HEIGHT + OPTION_GAP) * 2,
			colWidth,
			"Resource Packs",
			"Textures, audio & pack order",
			() -> this.client.setScreen(new PackScreen(
				this.client.getResourcePackManager(),
				manager -> {
					this.client.options.refreshResourcePacks(manager);
					this.client.setScreen(this);
				},
				this.client.getResourcePackDir(),
				Text.translatable("resourcePack.title")
			))
		);
		this.createOptionCard(
			rightColX,
			gridY + (OPTION_HEIGHT + OPTION_GAP) * 2,
			colWidth,
			"Accessibility",
			"Text, contrast & narration",
			() -> this.client.setScreen(new AccessibilityOptionsScreen(this, this.client.options))
		);

		int bottomY = gridY + gridHeight + 16;
		Text backLabel = Text.literal("← Back");
		int backWidth = Math.max(58, MenuFonts.width(this.textRenderer, backLabel) + 16);
		this.addTrackedButton(new GlassButtonWidget(
			gridX,
			bottomY,
			backWidth,
			footerRowHeight,
			backLabel,
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			this::close
		));

		Text vanillaLabel = Text.literal("Vanilla Options...");
		int vanillaWidth = Math.max(96, MenuFonts.width(this.textRenderer, vanillaLabel) + 16);
		this.addTrackedButton(new GlassButtonWidget(
			this.cardX + this.cardWidth - CARD_PADDING - vanillaWidth,
			bottomY,
			vanillaWidth,
			footerRowHeight,
			vanillaLabel,
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
		));

		this.setInitialFocus(videoButton);
		this.applyFadeToWidgets();
	}

	private GlassButtonWidget createOptionCard(int x, int y, int width, String title, String subtitle, Runnable action) {
		GlassButtonWidget button = new GlassButtonWidget(
			x,
			y,
			width,
			OPTION_HEIGHT,
			Text.literal(title),
			GlassButtonWidget.Variant.CARD_OPTION,
			false,
			"→",
			action
		);
		button.setSubtitle(subtitle);
		this.addTrackedButton(button);
		return button;
	}

	private void addTrackedButton(GlassButtonWidget button) {
		this.trackedWidgets.add(button);
		this.trackedWidgetBaseY.add(button.getY());
		this.addDrawableChild(button);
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
		float alpha = this.getFadeProgress();
		int offsetY = this.getFadeOffsetY(alpha);

		this.renderTopBar(context, alpha, offsetY);
		this.renderCard(context, alpha, offsetY);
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

	private void renderCard(DrawContext context, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		int cy = this.cardY + offsetY;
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

		int headerX = this.cardX + CARD_PADDING;
		int headerY = cy + CARD_PADDING;
		MenuFonts.drawBold(context, this.textRenderer, "Settings", headerX, headerY, BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha));
		MenuFonts.draw(
			context,
			this.textRenderer,
			"Graphics, audio, controls, and packs",
			headerX,
			headerY + this.textRenderer.fontHeight + 4,
			BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha)
		);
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
