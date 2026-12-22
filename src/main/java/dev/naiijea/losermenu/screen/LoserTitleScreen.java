package dev.naiijea.losermenu.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class LoserTitleScreen extends Screen {
	private static final int BUTTON_WIDTH = 200;
	private static final int BUTTON_HEIGHT = 20;
	private static final int BUTTON_SPACING = 24;

	public LoserTitleScreen() {
		super(Text.literal("Loser Menu"));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2 - BUTTON_WIDTH / 2;
		int startY = this.height / 2 - BUTTON_SPACING;

		this.addDrawableChild(ButtonWidget.builder(Text.translatable("menu.singleplayer"), button ->
			this.client.setScreen(new SelectWorldScreen(this)))
			.dimensions(centerX, startY, BUTTON_WIDTH, BUTTON_HEIGHT)
			.build());

		this.addDrawableChild(ButtonWidget.builder(Text.translatable("menu.multiplayer"), button ->
			this.client.setScreen(new MultiplayerScreen(this)))
			.dimensions(centerX, startY + BUTTON_SPACING, BUTTON_WIDTH, BUTTON_HEIGHT)
			.build());

		this.addDrawableChild(ButtonWidget.builder(Text.translatable("menu.options"), button ->
			this.client.setScreen(new OptionsScreen(this, this.client.options)))
			.dimensions(centerX, startY + BUTTON_SPACING * 2, BUTTON_WIDTH, BUTTON_HEIGHT)
			.build());

		this.addDrawableChild(ButtonWidget.builder(Text.translatable("menu.quit"), button ->
			this.client.scheduleStop())
			.dimensions(centerX, startY + BUTTON_SPACING * 3, BUTTON_WIDTH, BUTTON_HEIGHT)
			.build());
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 60, 0xFFFFFFFF);
	}
}
