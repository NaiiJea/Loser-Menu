package dev.naiijea.losermenu.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.ControlsOptionsScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.SoundOptionsScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom monochrome frosted-glass Settings screen linking directly to Minecraft's
 * standard settings pages with a clean Vanilla Options fallback.
 */
public class LoserSettingsScreen extends Screen {
	private static final String BRAND_TITLE = MenuChrome.BRAND_TITLE;
	private static final int TOP_BAR_HEIGHT = BentoTheme.TOP_BAR_HEIGHT;
	private static final int PANEL_RADIUS = BentoTheme.PANEL_RADIUS;
	private static final int CARD_PADDING = 18;
	private static final int OPTION_HEIGHT = BentoTheme.OPTION_CARD_HEIGHT;
	private static final int OPTION_GAP = BentoTheme.OPTION_CARD_GAP;
	private static final float FADE_DURATION_SEC = 0.20f;
	private static final int FADE_SLIDE_PX = 4;

	private final Screen parent;
	private final LobbySceneController lobbyController;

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
		this.margin = MenuChrome.margin(this.width);
		this.footerY = MenuChrome.footerY(this.height);

		this.trackedWidgets.clear();
		this.trackedWidgetBaseY.clear();

		if (this.attachPending) {
			this.attachPending = false;
			this.fadeElapsed = 0.0f;
			this.fadeFinished = false;
			this.fadeClockStarted = false;
		}

		// Shared top bar chrome
		for (GlassButtonWidget button : MenuChrome.createTopBarButtons(
			this,
			this.client,
			this.textRenderer,
			this.width,
			MenuChrome.TopNavTab.OPTIONS,
			() -> this.client.setScreen(new LoserPlayScreen(this.parent, this.lobbyController, LoserPlayScreen.Tab.SINGLEPLAYER)),
			() -> this.setFocused(null)
		)) {
			this.addTrackedButton(button);
		}

		// Centered monochrome frosted settings card (fixed launcher-matched dimensions)
		int headerHeight = this.textRenderer.fontHeight * 2 + 4;
		int gridHeight = OPTION_HEIGHT * 3 + OPTION_GAP * 2;
		int footerRowHeight = BentoTheme.BACK_BUTTON_HEIGHT;

		int desiredCardHeight = CARD_PADDING + headerHeight + 16 + gridHeight + 16 + footerRowHeight + CARD_PADDING;
		int maxAvailableHeight = Math.max(180, this.footerY - 12 - TOP_BAR_HEIGHT - 16);
		this.cardWidth = Math.min(BentoTheme.SETTINGS_SCREEN_CARD_WIDTH, Math.max(280, this.width - this.margin * 2));
		this.cardHeight = Math.min(desiredCardHeight, maxAvailableHeight);
		this.cardX = (this.width - this.cardWidth) / 2;
		this.cardY = TOP_BAR_HEIGHT + Math.max(8, (this.footerY - 12 - TOP_BAR_HEIGHT - this.cardHeight) / 2);

		int verticalOverhead = CARD_PADDING + headerHeight + 16 + 16 + footerRowHeight + CARD_PADDING;
		int effectiveGridHeight = Math.max(96, this.cardHeight - verticalOverhead);
		int effectiveOptionHeight = Math.min(OPTION_HEIGHT, Math.max(28, (effectiveGridHeight - OPTION_GAP * 2) / 3));
		int effectiveGap = Math.min(OPTION_GAP, Math.max(4, (effectiveGridHeight - effectiveOptionHeight * 3) / 2));
		int gridY = this.cardY + CARD_PADDING + headerHeight + Math.max(8, (effectiveGridHeight - (effectiveOptionHeight * 3 + effectiveGap * 2)) / 2 + 12);
		int gridX = this.cardX + CARD_PADDING;
		int colWidth = (this.cardWidth - CARD_PADDING * 2 - OPTION_GAP) / 2;
		int rightColX = gridX + colWidth + OPTION_GAP;

		this.createOptionCard(
			gridX,
			gridY,
			colWidth,
			effectiveOptionHeight,
			"Video",
			"Display, graphics & shaders",
			() -> this.client.setScreen(new VideoOptionsScreen(this, this.client, this.client.options))
		);
		this.createOptionCard(
			rightColX,
			gridY,
			colWidth,
			effectiveOptionHeight,
			"Audio",
			"Music, volume & output device",
			() -> this.client.setScreen(new SoundOptionsScreen(this, this.client.options))
		);
		this.createOptionCard(
			gridX,
			gridY + effectiveOptionHeight + effectiveGap,
			colWidth,
			effectiveOptionHeight,
			"Controls",
			"Keybinds & mouse sensitivity",
			() -> this.client.setScreen(new ControlsOptionsScreen(this, this.client.options))
		);
		this.createOptionCard(
			rightColX,
			gridY + effectiveOptionHeight + effectiveGap,
			colWidth,
			effectiveOptionHeight,
			"Language",
			"Interface locale & font",
			() -> this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager()))
		);
		this.createOptionCard(
			gridX,
			gridY + (effectiveOptionHeight + effectiveGap) * 2,
			colWidth,
			effectiveOptionHeight,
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
			gridY + (effectiveOptionHeight + effectiveGap) * 2,
			colWidth,
			effectiveOptionHeight,
			"Accessibility",
			"Text, contrast & narration",
			() -> this.client.setScreen(new AccessibilityOptionsScreen(this, this.client.options))
		);

		int bottomY = this.cardY + this.cardHeight - CARD_PADDING - footerRowHeight;
		this.addTrackedButton(new GlassButtonWidget(
			gridX,
			bottomY,
			BentoTheme.BACK_BUTTON_WIDTH,
			footerRowHeight,
			Text.literal("← Back"),
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			this::close
		));

		int vanillaWidth = BentoTheme.VANILLA_LINK_WIDTH;
		this.addTrackedButton(new GlassButtonWidget(
			this.cardX + this.cardWidth - CARD_PADDING - vanillaWidth,
			bottomY,
			vanillaWidth,
			footerRowHeight,
			Text.literal("Vanilla Options..."),
			GlassButtonWidget.Variant.SUBTLE_PILL,
			false,
			null,
			() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
		));

		this.setFocused(null);
		this.applyFadeToWidgets();
	}

	private GlassButtonWidget createOptionCard(int x, int y, int width, int height, String title, String subtitle, Runnable action) {
		GlassButtonWidget button = new GlassButtonWidget(
			x,
			y,
			width,
			height,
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
		this.setFocused(null);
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
		MenuChrome.renderTopBar(context, this.textRenderer, this.width, alpha, offsetY);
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
		MenuChrome.renderFooter(context, this.textRenderer, this.width, this.height, alpha, offsetY);
	}
}
