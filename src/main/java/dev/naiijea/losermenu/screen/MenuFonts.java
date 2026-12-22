package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Styling, measurement, and drawing helpers for the bundled Poppins sans-serif TTF fonts.
 */
public final class MenuFonts {
	public static final StyleSpriteSource.Font SANS_FONT =
		new StyleSpriteSource.Font(Identifier.of(LoserMenuClient.MOD_ID, "sans"));
	public static final StyleSpriteSource.Font SANS_BOLD_FONT =
		new StyleSpriteSource.Font(Identifier.of(LoserMenuClient.MOD_ID, "sans_bold"));

	private static final Style SANS_STYLE = Style.EMPTY.withFont(SANS_FONT);
	private static final Style SANS_BOLD_STYLE = Style.EMPTY.withFont(SANS_BOLD_FONT);

	private MenuFonts() {
	}

	public static MutableText sans(String text) {
		return Text.literal(text).setStyle(SANS_STYLE);
	}

	public static MutableText sans(Text text) {
		return text.copy().setStyle(SANS_STYLE);
	}

	public static MutableText sansBold(String text) {
		return Text.literal(text).setStyle(SANS_BOLD_STYLE);
	}

	public static MutableText sansBold(Text text) {
		return text.copy().setStyle(SANS_BOLD_STYLE);
	}

	public static int width(TextRenderer textRenderer, String text) {
		return textRenderer.getWidth(sans(text));
	}

	public static int width(TextRenderer textRenderer, Text text) {
		return textRenderer.getWidth(sans(text));
	}

	public static int boldWidth(TextRenderer textRenderer, String text) {
		return textRenderer.getWidth(sansBold(text));
	}

	public static int boldWidth(TextRenderer textRenderer, Text text) {
		return textRenderer.getWidth(sansBold(text));
	}

	public static String trimToWidth(TextRenderer textRenderer, String text, int maxWidth) {
		if (maxWidth <= 0 || text.isEmpty()) {
			return "";
		}
		if (width(textRenderer, text) <= maxWidth) {
			return text;
		}
		int len = text.length();
		while (len > 0 && width(textRenderer, text.substring(0, len)) > maxWidth) {
			len--;
		}
		return text.substring(0, len);
	}

	public static void draw(DrawContext context, TextRenderer textRenderer, String text, int x, int y, int color) {
		if (((color >>> 24) & 0xFF) < 4) {
			return;
		}
		context.drawText(textRenderer, sans(text), x, y, color, false);
	}

	public static void draw(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
		if (((color >>> 24) & 0xFF) < 4) {
			return;
		}
		context.drawText(textRenderer, sans(text), x, y, color, false);
	}

	public static void drawBold(DrawContext context, TextRenderer textRenderer, String text, int x, int y, int color) {
		if (((color >>> 24) & 0xFF) < 4) {
			return;
		}
		context.drawText(textRenderer, sansBold(text), x, y, color, false);
	}

	public static void drawBold(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
		if (((color >>> 24) & 0xFF) < 4) {
			return;
		}
		context.drawText(textRenderer, sansBold(text), x, y, color, false);
	}

	public static void drawCentered(DrawContext context, TextRenderer textRenderer, Text text, int centerX, int y, int color) {
		if (((color >>> 24) & 0xFF) < 4) {
			return;
		}
		Text styled = sans(text);
		int textWidth = textRenderer.getWidth(styled);
		context.drawText(textRenderer, styled, centerX - textWidth / 2, y, color, false);
	}
}
