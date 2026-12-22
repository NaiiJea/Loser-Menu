package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared top-bar, footer, and utility helpers so LoserTitleScreen, LoserPlayScreen,
 * and LoserSettingsScreen share identical launcher-matched monochrome chrome and dimensions.
 */
public final class MenuChrome {
	public static final String BRAND_TITLE = "LOSER";

	public enum TopNavTab {
		PLAY,
		MODS,
		OPTIONS
	}

	private MenuChrome() {
	}

	public static int margin(int screenWidth) {
		return Math.max(16, Math.min(28, screenWidth / 28));
	}

	public static int footerY(int screenHeight) {
		return screenHeight - 15;
	}

	public static List<GlassButtonWidget> createTopBarButtons(
		Screen screen,
		@Nullable MinecraftClient client,
		TextRenderer textRenderer,
		int screenWidth,
		TopNavTab activeTab,
		Runnable onPlay,
		Runnable onOptions
	) {
		List<GlassButtonWidget> buttons = new ArrayList<>();
		boolean hasModMenu = FabricLoader.getInstance().isModLoaded("modmenu");
		int margin = margin(screenWidth);

		int brandWidth = BentoTheme.BRAND_MARK_SIZE + BentoTheme.BRAND_MARK_GAP + MenuFonts.boldWidth(textRenderer, BRAND_TITLE);
		int brandRight = margin + brandWidth;

		int quitX = screenWidth - margin - BentoTheme.UTILITY_BUTTON_SIZE;
		int utilY = (BentoTheme.TOP_BAR_HEIGHT - BentoTheme.UTILITY_BUTTON_SIZE) / 2;
		int fullscreenX = quitX - 6 - BentoTheme.UTILITY_BUTTON_SIZE;

		int navY = (BentoTheme.TOP_BAR_HEIGHT - BentoTheme.NAV_TAB_HEIGHT) / 2;
		int tabCount = hasModMenu ? 3 : 2;
		int totalNavWidth = tabCount * BentoTheme.NAV_TAB_WIDTH + (tabCount - 1) * BentoTheme.NAV_GAP;
		int minNavX = brandRight + 12;
		int maxNavX = Math.max(minNavX, fullscreenX - 12 - totalNavWidth);
		int navX = Math.max(minNavX, Math.min(maxNavX, (screenWidth - totalNavWidth) / 2));

		buttons.add(new GlassButtonWidget(
			navX,
			navY,
			BentoTheme.NAV_TAB_WIDTH,
			BentoTheme.NAV_TAB_HEIGHT,
			Text.literal("Play"),
			GlassButtonWidget.Variant.NAV_TAB,
			activeTab == TopNavTab.PLAY,
			null,
			onPlay
		));
		navX += BentoTheme.NAV_TAB_WIDTH + BentoTheme.NAV_GAP;

		if (hasModMenu) {
			buttons.add(new GlassButtonWidget(
				navX,
				navY,
				BentoTheme.NAV_TAB_WIDTH,
				BentoTheme.NAV_TAB_HEIGHT,
				Text.literal("Mods"),
				GlassButtonWidget.Variant.NAV_TAB,
				activeTab == TopNavTab.MODS,
				null,
				() -> openModMenuScreen(client, screen)
			));
			navX += BentoTheme.NAV_TAB_WIDTH + BentoTheme.NAV_GAP;
		}

		buttons.add(new GlassButtonWidget(
			navX,
			navY,
			BentoTheme.NAV_TAB_WIDTH,
			BentoTheme.NAV_TAB_HEIGHT,
			Text.translatable("menu.options"),
			GlassButtonWidget.Variant.NAV_TAB,
			activeTab == TopNavTab.OPTIONS,
			null,
			onOptions
		));

		GlassButtonWidget fullscreenButton = new GlassButtonWidget(
			fullscreenX,
			utilY,
			BentoTheme.UTILITY_BUTTON_SIZE,
			BentoTheme.UTILITY_BUTTON_SIZE,
			Text.empty(),
			GlassButtonWidget.Variant.ICON_UTILITY,
			GlassButtonWidget.Icon.FULLSCREEN,
			false,
			null,
			() -> toggleFullscreen(client)
		);
		fullscreenButton.setTooltip(Tooltip.of(Text.literal("Toggle Fullscreen")));
		buttons.add(fullscreenButton);

		GlassButtonWidget quitButton = new GlassButtonWidget(
			quitX,
			utilY,
			BentoTheme.UTILITY_BUTTON_SIZE,
			BentoTheme.UTILITY_BUTTON_SIZE,
			Text.translatable("menu.quit"),
			GlassButtonWidget.Variant.DANGER_COMPACT,
			GlassButtonWidget.Icon.CLOSE,
			false,
			null,
			() -> {
				if (client != null) {
					client.scheduleStop();
				}
			}
		);
		quitButton.setTooltip(Tooltip.of(Text.translatable("menu.quit")));
		buttons.add(quitButton);

		return buttons;
	}

	public static void renderTopBar(DrawContext context, TextRenderer textRenderer, int screenWidth, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		GlassBackdrop.drawTopStrip(context, screenWidth, BentoTheme.TOP_BAR_HEIGHT, alpha);
		int m = margin(screenWidth);
		int iconColor = BentoTheme.withAlpha(BentoTheme.TEXT_PRIMARY, alpha);
		int markCenterX = m + BentoTheme.BRAND_MARK_SIZE / 2;
		int markCenterY = BentoTheme.TOP_BAR_HEIGHT / 2 + offsetY;
		MenuIcons.draw(context, MenuIcons.IconType.BRAND_MARK, markCenterX, markCenterY, BentoTheme.BRAND_MARK_SIZE, iconColor);

		int textX = m + BentoTheme.BRAND_MARK_SIZE + BentoTheme.BRAND_MARK_GAP;
		int textY = (BentoTheme.TOP_BAR_HEIGHT - textRenderer.fontHeight) / 2 + 1 + offsetY;
		MenuFonts.drawBold(context, textRenderer, BRAND_TITLE, textX, textY, iconColor);
	}

	public static void renderFooter(DrawContext context, TextRenderer textRenderer, int screenWidth, int screenHeight, float alpha, int offsetY) {
		if (alpha <= 0.01f) {
			return;
		}
		GlassBackdrop.drawFooterEdgeGradient(context, screenWidth, screenHeight, alpha);

		String versionText = "  ·  Fabric " + SharedConstants.getGameVersion().name();
		String rightText = "Not affiliated with Mojang AB";

		int m = margin(screenWidth);
		int brandWidth = MenuFonts.boldWidth(textRenderer, BRAND_TITLE);
		int versionWidth = MenuFonts.width(textRenderer, versionText);
		int rightWidth = MenuFonts.width(textRenderer, rightText);
		int y = footerY(screenHeight) + offsetY;

		MenuFonts.drawBold(context, textRenderer, BRAND_TITLE, m, y, BentoTheme.withAlpha(BentoTheme.TEXT_SECONDARY, alpha));
		MenuFonts.draw(context, textRenderer, versionText, m + brandWidth, y, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));

		if (m + brandWidth + versionWidth + 16 < screenWidth - m - rightWidth) {
			MenuFonts.draw(context, textRenderer, rightText, screenWidth - m - rightWidth, y, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, alpha));
		}
	}

	public static void toggleFullscreen(@Nullable MinecraftClient client) {
		if (client == null || client.getWindow() == null) {
			return;
		}
		client.getWindow().toggleFullscreen();
		if (client.options != null) {
			client.options.getFullscreen().setValue(client.getWindow().isFullscreen());
		}
	}

	public static void openModMenuScreen(@Nullable MinecraftClient client, Screen parent) {
		if (client == null) {
			return;
		}
		try {
			Class<?> modsScreenClass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
			Constructor<?> constructor = modsScreenClass.getConstructor(Screen.class);
			Screen modsScreen = (Screen) constructor.newInstance(parent);
			client.setScreen(modsScreen);
		} catch (ReflectiveOperationException e) {
			LoserMenuClient.LOGGER.warn("Failed to open ModMenu screen.", e);
		}
	}
}
