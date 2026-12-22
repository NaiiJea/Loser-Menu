package dev.naiijea.losermenu.screen;

//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?} else {
import net.minecraft.client.gui.DrawContext;
//?}

/**
 * Thin version-specific adapter isolating basic GUI drawing calls between
 * Yarn 1.21.11 ({@code DrawContext}) and unobfuscated Mojang 26.4.1 ({@code GuiGraphics}).
 */
public final class MenuRenderAdapter {
	private MenuRenderAdapter() {
	}

	//? if >=26.1 {
	/*public static void fill(GuiGraphics context, int x1, int y1, int x2, int y2, int color) {
		context.fill(x1, y1, x2, y2, color);
	}

	public static void fillGradient(GuiGraphics context, int x1, int y1, int x2, int y2, int startColor, int endColor) {
		context.fillGradient(x1, y1, x2, y2, startColor, endColor);
	}
	*///?} else {
	public static void fill(DrawContext context, int x1, int y1, int x2, int y2, int color) {
		context.fill(x1, y1, x2, y2, color);
	}

	public static void fillGradient(DrawContext context, int x1, int y1, int x2, int y2, int startColor, int endColor) {
		context.fillGradient(x1, y1, x2, y2, startColor, endColor);
	}
	//?}
}
