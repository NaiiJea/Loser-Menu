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
 * Monochrome frosted-glass Bento main menu replacing the vanilla TitleScreen.
 */
public class LoserTitleScreen extends Screen {
	private static final int MAX_GRID_WIDTH = 440;
	private static final int MIN_GRID_WIDTH = 280;
	private static final int GRID_GAP = 8;

	private static final int INFO_CARD_HEIGHT = 52;
	private static final int PRIMARY_CARD_HEIGHT = 68;
	private static final int UTILITY_CARD_HEIGHT = 46;
	private static final int CARD_RADIUS = 7;

	private int gridLeft;
	private int gridWidth;
	private int infoCardY;
	private boolean hasModMenu;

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

		this.gridWidth = Math.min(MAX_GRID_WIDTH, Math.max(MIN_GRID_WIDTH, this.width - 48));
		this.gridLeft = (this.width - this.gridWidth) / 2;

		int totalHeight = INFO_CARD_HEIGHT + GRID_GAP + PRIMARY_CARD_HEIGHT + GRID_GAP + UTILITY_CARD_HEIGHT;
		int maxTop = Math.max(16, this.height - totalHeight - 36);
		this.infoCardY = Math.max(16, Math.min(maxTop, (this.height - totalHeight) / 2 - 6));

		// Row 2: Primary actions (Singleplayer & Multiplayer)
		int primaryY = this.infoCardY + INFO_CARD_HEIGHT + GRID_GAP;
		int twoColWidth = (this.gridWidth - GRID_GAP) / 2;
		int rightColWidth = this.gridWidth - GRID_GAP - twoColWidth;

		this.addDrawableChild(new BentoCardWidget(
			this.gridLeft,
			primaryY,
			twoColWidth,
			PRIMARY_CARD_HEIGHT,
			Text.translatable("menu.singleplayer"),
			Text.literal("Local worlds"),
			"→",
			true,
			() -> this.client.setScreen(new SelectWorldScreen(this))
		));

		this.addDrawableChild(new BentoCardWidget(
			this.gridLeft + twoColWidth + GRID_GAP,
			primaryY,
			rightColWidth,
			PRIMARY_CARD_HEIGHT,
			Text.translatable("menu.multiplayer"),
			Text.literal("Servers & LAN"),
			"→",
			false,
			() -> this.client.setScreen(new MultiplayerScreen(this))
		));

		// Row 3: Utility actions (Options, optional Mods, Quit)
		int utilityY = primaryY + PRIMARY_CARD_HEIGHT + GRID_GAP;
		if (this.hasModMenu) {
			int colWidth = (this.gridWidth - GRID_GAP * 2) / 3;
			int lastWidth = this.gridWidth - GRID_GAP * 2 - colWidth * 2;

			this.addDrawableChild(new BentoCardWidget(
				this.gridLeft,
				utilityY,
				colWidth,
				UTILITY_CARD_HEIGHT,
				Text.translatable("menu.options"),
				null,
				null,
				false,
				() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
			));

			this.addDrawableChild(new BentoCardWidget(
				this.gridLeft + colWidth + GRID_GAP,
				utilityY,
				colWidth,
				UTILITY_CARD_HEIGHT,
				Text.literal("Mods"),
				null,
				null,
				false,
				this::openModMenuScreen
			));

			this.addDrawableChild(new BentoCardWidget(
				this.gridLeft + (colWidth + GRID_GAP) * 2,
				utilityY,
				lastWidth,
				UTILITY_CARD_HEIGHT,
				Text.translatable("menu.quit"),
				null,
				"×",
				false,
				() -> this.client.scheduleStop()
			));
		} else {
			this.addDrawableChild(new BentoCardWidget(
				this.gridLeft,
				utilityY,
				twoColWidth,
				UTILITY_CARD_HEIGHT,
				Text.translatable("menu.options"),
				null,
				null,
				false,
				() -> this.client.setScreen(new OptionsScreen(this, this.client.options))
			));

			this.addDrawableChild(new BentoCardWidget(
				this.gridLeft + twoColWidth + GRID_GAP,
				utilityY,
				rightColWidth,
				UTILITY_CARD_HEIGHT,
				Text.translatable("menu.quit"),
				null,
				"×",
				false,
				() -> this.client.scheduleStop()
			));
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		BentoTheme.drawMonolithBackdrop(context, this.width, this.height);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		this.renderInfoCard(context);
		this.renderFooter(context);
	}

	private void renderInfoCard(DrawContext context) {
		BentoTheme.drawBentoSurface(
			context,
			this.gridLeft,
			this.infoCardY,
			this.gridWidth,
			INFO_CARD_HEIGHT,
			CARD_RADIUS,
			BentoTheme.GLASS_BG,
			BentoTheme.BORDER_IDLE,
			BentoTheme.SPECULAR_IDLE,
			false
		);

		int padX = 14;
		int leftX = this.gridLeft + padX;
		int blockHeight = this.textRenderer.fontHeight + 3 + this.textRenderer.fontHeight;
		int textY = this.infoCardY + (INFO_CARD_HEIGHT - blockHeight) / 2;

		context.drawText(this.textRenderer, "Loser Menu", leftX, textY, BentoTheme.TEXT_PRIMARY, false);
		context.drawText(this.textRenderer, "Client", leftX, textY + this.textRenderer.fontHeight + 3, BentoTheme.TEXT_MUTED, false);

		Session session = this.client.getSession();
		String username = session != null ? session.getUsername() : "Player";
		String modeLabel = isOnlineSession(session) ? "Online" : "Offline";

		int pillPadX = 6;
		int pillHeight = this.textRenderer.fontHeight + 4;
		int pillWidth = this.textRenderer.getWidth(modeLabel) + pillPadX * 2;
		int pillX = this.gridLeft + this.gridWidth - padX - pillWidth;
		int pillY = this.infoCardY + (INFO_CARD_HEIGHT - pillHeight) / 2;

		BentoTheme.fillRoundedRect(context, pillX, pillY, pillWidth, pillHeight, 4, BentoTheme.PILL_BG);
		BentoTheme.drawRoundedBorder(context, pillX, pillY, pillWidth, pillHeight, 4, BentoTheme.PILL_BORDER);
		context.drawText(
			this.textRenderer,
			modeLabel,
			pillX + pillPadX,
			pillY + 2,
			BentoTheme.TEXT_SECONDARY,
			false
		);

		int usernameWidth = this.textRenderer.getWidth(username);
		int usernameX = pillX - 8 - usernameWidth;
		int usernameY = this.infoCardY + (INFO_CARD_HEIGHT - this.textRenderer.fontHeight) / 2 + 1;
		context.drawText(this.textRenderer, username, usernameX, usernameY, BentoTheme.TEXT_PRIMARY, false);
	}

	private void renderFooter(DrawContext context) {
		int footerY = this.height - 18;
		String versionText = "Minecraft " + SharedConstants.getGameVersion().name();
		int rightWidth = this.textRenderer.getWidth(versionText);

		context.drawText(this.textRenderer, "Loser Menu", this.gridLeft, footerY, BentoTheme.TEXT_MUTED, false);
		context.drawText(this.textRenderer, versionText, this.gridLeft + this.gridWidth - rightWidth, footerY, BentoTheme.TEXT_MUTED, false);
	}

	private static boolean isOnlineSession(Session session) {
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
