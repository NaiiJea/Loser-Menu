package dev.naiijea.losermenu.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.state.TexturedQuadGuiElementRenderState;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * High-resolution (48x48) analytically anti-aliased SDF vector icons rendered
 * with {@link FilterMode#LINEAR} filtering so edges stay smooth and crisp at every GUI scale.
 */
public final class MenuIcons {
	public enum IconType {
		WORLD,
		GLOBE,
		VIDEO,
		SOUND,
		FULLSCREEN,
		CLOSE,
		PLAY_TRIANGLE
	}

	private static final Identifier BRAND_LOGO_TEXTURE =
		Identifier.of(LoserMenuClient.MOD_ID, "textures/gui/loser_logo.png");

	private static final int ICON_TEX_SIZE = 48;
	private static final float CENTER = ICON_TEX_SIZE * 0.5f;
	private static final float AA_WIDTH = 1.25f;

	private static final Map<IconType, NativeImageBackedTexture> TEXTURES = new EnumMap<>(IconType.class);

	private MenuIcons() {
	}

	public static void drawBrandLogo(DrawContext context, int cx, int cy, int size, int color) {
		if (size <= 0 || (color >>> 24) == 0) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.getTextureManager() == null) {
			return;
		}
		AbstractTexture texture = client.getTextureManager().getTexture(BRAND_LOGO_TEXTURE);
		if (texture == null || texture.getGlTextureView() == null) {
			return;
		}

		int x1 = cx - size / 2;
		int y1 = cy - size / 2;
		int x2 = x1 + size;
		int y2 = y1 + size;

		TextureSetup textureSetup = TextureSetup.of(
			texture.getGlTextureView(),
			RenderSystem.getSamplerCache().get(FilterMode.LINEAR)
		);

		context.state.addSimpleElement(new TexturedQuadGuiElementRenderState(
			RenderPipelines.GUI_TEXTURED,
			textureSetup,
			new Matrix3x2f(context.getMatrices()),
			x1,
			y1,
			x2,
			y2,
			0.0f,
			1.0f,
			0.0f,
			1.0f,
			color,
			context.scissorStack.peekLast()
		));
	}

	public static void draw(DrawContext context, IconType type, int cx, int cy, int size, int color) {
		if (size <= 0 || (color >>> 24) == 0) {
			return;
		}
		NativeImageBackedTexture texture = getOrCreateTexture(type);
		if (texture == null || texture.getGlTextureView() == null) {
			return;
		}

		int x1 = cx - size / 2;
		int y1 = cy - size / 2;
		int x2 = x1 + size;
		int y2 = y1 + size;

		TextureSetup textureSetup = TextureSetup.of(
			texture.getGlTextureView(),
			RenderSystem.getSamplerCache().get(FilterMode.LINEAR)
		);

		context.state.addSimpleElement(new TexturedQuadGuiElementRenderState(
			RenderPipelines.GUI_TEXTURED,
			textureSetup,
			new Matrix3x2f(context.getMatrices()),
			x1,
			y1,
			x2,
			y2,
			0.0f,
			1.0f,
			0.0f,
			1.0f,
			color,
			context.scissorStack.peekLast()
		));
	}

	private static NativeImageBackedTexture getOrCreateTexture(IconType type) {
		NativeImageBackedTexture existing = TEXTURES.get(type);
		if (existing != null) {
			return existing;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.getTextureManager() == null) {
			return null;
		}

		NativeImage image = rasterizeIcon(type);
		String key = type.name().toLowerCase(Locale.ROOT);
		NativeImageBackedTexture texture = new NativeImageBackedTexture(
			() -> "loser-menu/icon/" + key,
			image
		);
		Identifier id = Identifier.of(LoserMenuClient.MOD_ID, "dynamic/icon_" + key);
		client.getTextureManager().registerTexture(id, texture);
		TEXTURES.put(type, texture);
		return texture;
	}

	private static NativeImage rasterizeIcon(IconType type) {
		NativeImage image = new NativeImage(NativeImage.Format.RGBA, ICON_TEX_SIZE, ICON_TEX_SIZE, true);
		for (int py = 0; py < ICON_TEX_SIZE; py++) {
			float y = py + 0.5f - CENTER;
			for (int px = 0; px < ICON_TEX_SIZE; px++) {
				float x = px + 0.5f - CENTER;
				float d = evaluateIcon(type, x, y);
				float coverage = 1.0f - smoothstep(-AA_WIDTH * 0.5f, AA_WIDTH * 0.5f, d);
				if (coverage > 0.0f) {
					int alpha = Math.max(0, Math.min(255, Math.round(coverage * 255.0f)));
					image.setColorArgb(px, py, (alpha << 24) | 0x00FFFFFF);
				}
			}
		}
		return image;
	}

	private static float evaluateIcon(IconType type, float x, float y) {
		return switch (type) {
			case WORLD -> sdfWorldCube(x, y);
			case GLOBE -> sdfGlobe(x, y);
			case VIDEO -> sdfVideoMonitor(x, y);
			case SOUND -> sdfSoundSpeaker(x, y);
			case FULLSCREEN -> sdfFullscreen(x, y);
			case CLOSE -> sdfClose(x, y);
			case PLAY_TRIANGLE -> sdfPlayTriangle(x, y);
		};
	}

	/**
	 * Isometric wireframe 3D cube (outer regular hexagon + 3 inner Y-axis edges).
	 */
	private static float sdfWorldCube(float x, float y) {
		float r = 17.5f;
		float stroke = 1.45f;
		float dx = r * 0.8660254f; // cos(30 deg)
		float dy = r * 0.5f;       // sin(30 deg)

		// 6 hexagon vertices (clockwise starting from top)
		float v0x = 0.0f, v0y = -r;
		float v1x = dx,   v1y = -dy;
		float v2x = dx,   v2y = dy;
		float v3x = 0.0f, v3y = r;
		float v4x = -dx,  v4y = dy;
		float v5x = -dx,  v5y = -dy;

		float d = Float.MAX_VALUE;
		d = Math.min(d, sdSegment(x, y, v0x, v0y, v1x, v1y));
		d = Math.min(d, sdSegment(x, y, v1x, v1y, v2x, v2y));
		d = Math.min(d, sdSegment(x, y, v2x, v2y, v3x, v3y));
		d = Math.min(d, sdSegment(x, y, v3x, v3y, v4x, v4y));
		d = Math.min(d, sdSegment(x, y, v4x, v4y, v5x, v5y));
		d = Math.min(d, sdSegment(x, y, v5x, v5y, v0x, v0y));

		// Inner Y edges meeting at center (0, 0)
		d = Math.min(d, sdSegment(x, y, 0.0f, 0.0f, v1x, v1y));
		d = Math.min(d, sdSegment(x, y, 0.0f, 0.0f, v5x, v5y));
		d = Math.min(d, sdSegment(x, y, 0.0f, 0.0f, v3x, v3y));

		return d - stroke;
	}

	/**
	 * Minimalist globe: outer circle, equator, meridian, curved longitude arcs, and latitude lines.
	 */
	private static float sdfGlobe(float x, float y) {
		float r = 17.5f;
		float stroke = 1.4f;

		// Outer circle stroke
		float d = Math.abs(length(x, y) - r);

		// Horizontal equator
		d = Math.min(d, sdSegment(x, y, -r, 0.0f, r, 0.0f));

		// Central meridian
		d = Math.min(d, sdSegment(x, y, 0.0f, -r, 0.0f, r));

		// Left and right curved elliptical longitude arcs (clipped inside sphere)
		float ellipseRx = r * 0.48f;
		float dEllipse = sdEllipseStroke(x, y, ellipseRx, r);
		d = Math.min(d, dEllipse);

		// Subtle top and bottom latitude chords inside the circle
		float latY = r * 0.5f;
		float latHalfW = (float) Math.sqrt(Math.max(0.0, r * r - latY * latY));
		d = Math.min(d, sdSegment(x, y, -latHalfW, -latY, latHalfW, -latY));
		d = Math.min(d, sdSegment(x, y, -latHalfW, latY, latHalfW, latY));

		return d - stroke;
	}

	/**
	 * Rounded-corner monitor bezel with centered stem and flat rounded base.
	 */
	private static float sdfVideoMonitor(float x, float y) {
		float stroke = 1.65f;
		// Screen frame centered slightly upward
		float frameCy = -2.5f;
		float frameHalfW = 16.5f;
		float frameHalfH = 11.0f;
		float dFrame = Math.abs(sdRoundedBox(x, y - frameCy, frameHalfW, frameHalfH, 3.0f));

		// Stand stem
		float dStem = sdSegment(x, y, 0.0f, frameCy + frameHalfH, 0.0f, 15.0f);

		// Stand base
		float dBase = sdSegment(x, y, -8.5f, 15.0f, 8.5f, 15.0f);

		return Math.min(dFrame, Math.min(dStem, dBase)) - stroke;
	}

	/**
	 * Speaker body + flared cone + two concentric smooth sound-wave arcs.
	 */
	private static float sdfSoundSpeaker(float x, float y) {
		// Solid rounded speaker body on the left
		float dBody = sdRoundedBox(x + 12.0f, y, 4.5f, 5.5f, 1.5f);

		// Flared speaker cone (trapezoid approximated by smooth filled polygon)
		float dCone = sdSpeakerCone(x, y);

		// Concentric sound wave arcs spanning -42° to +42°
		float arcOriginX = -2.5f;
		float maxAngleRad = (float) Math.toRadians(42.0);
		float waveStroke = 1.7f;
		float dWave1 = sdArc(x - arcOriginX, y, 8.0f, maxAngleRad) - waveStroke;
		float dWave2 = sdArc(x - arcOriginX, y, 14.5f, maxAngleRad) - waveStroke;

		return Math.min(Math.min(dBody, dCone), Math.min(dWave1, dWave2));
	}

	private static float sdSpeakerCone(float x, float y) {
		// Trapezoid vertices: (-9.5, -5.5), (-2.0, -12.0), (-2.0, 12.0), (-9.5, 5.5)
		float[] vx = {-9.5f, -2.0f, -2.0f, -9.5f};
		float[] vy = {-5.5f, -12.0f, 12.0f, 5.5f};

		float d = Float.MAX_VALUE;
		for (int i = 0; i < 4; i++) {
			int j = (i + 1) & 3;
			d = Math.min(d, sdSegment(x, y, vx[i], vy[i], vx[j], vy[j]));
		}

		// Sign test: inside trapezoid if inside x-span and |y| <= linearly interpolated half-height
		boolean inside = false;
		if (x >= -9.5f && x <= -2.0f) {
			float t = (x + 9.5f) / 7.5f;
			float halfH = 5.5f + t * (12.0f - 5.5f);
			inside = Math.abs(y) <= halfH;
		}
		return (inside ? -d : d) - 0.8f;
	}

	/**
	 * Four crisp corner brackets with rounded joins and caps.
	 */
	private static float sdfFullscreen(float x, float y) {
		float edge = 15.0f;
		float arm = 8.5f;
		float stroke = 1.9f;

		float ax = Math.abs(x);
		float ay = Math.abs(y);

		// Fold into first quadrant for exact 4-way symmetry
		float dH = sdSegment(ax, ay, edge - arm, edge, edge, edge);
		float dV = sdSegment(ax, ay, edge, edge - arm, edge, edge);
		return Math.min(dH, dV) - stroke;
	}

	/**
	 * Clean diagonal X with rounded stroke caps.
	 */
	private static float sdfClose(float x, float y) {
		float extent = 12.5f;
		float stroke = 2.0f;
		float d1 = sdSegment(x, y, -extent, -extent, extent, extent);
		float d2 = sdSegment(x, y, -extent, extent, extent, -extent);
		return Math.min(d1, d2) - stroke;
	}

	/**
	 * Visually centered filled right-pointing play triangle with softly rounded corners.
	 */
	private static float sdfPlayTriangle(float x, float y) {
		// Slightly shifted right so the triangle feels optically balanced
		float ax = -10.5f, ay = -14.0f;
		float bx = -10.5f, by = 14.0f;
		float cx = 13.5f, cy = 0.0f;
		return sdTriangle(x, y, ax, ay, bx, by, cx, cy) - 2.0f;
	}

	private static float sdTriangle(float px, float py, float ax, float ay, float bx, float by, float cx, float cy) {
		float dAB = sdSegment(px, py, ax, ay, bx, by);
		float dBC = sdSegment(px, py, bx, by, cx, cy);
		float dCA = sdSegment(px, py, cx, cy, ax, ay);
		float dist = Math.min(dAB, Math.min(dBC, dCA));

		float s1 = (bx - ax) * (py - ay) - (by - ay) * (px - ax);
		float s2 = (cx - bx) * (py - by) - (cy - by) * (px - bx);
		float s3 = (ax - cx) * (py - cy) - (ay - cy) * (px - cx);
		boolean inside = (s1 >= 0.0f && s2 >= 0.0f && s3 >= 0.0f) || (s1 <= 0.0f && s2 <= 0.0f && s3 <= 0.0f);
		return inside ? -dist : dist;
	}

	private static float sdSegment(float px, float py, float ax, float ay, float bx, float by) {
		float pax = px - ax;
		float pay = py - ay;
		float bax = bx - ax;
		float bay = by - ay;
		float denom = bax * bax + bay * bay;
		float h = denom > 0.0f ? Math.max(0.0f, Math.min(1.0f, (pax * bax + pay * bay) / denom)) : 0.0f;
		return length(pax - bax * h, pay - bay * h);
	}

	private static float sdRoundedBox(float px, float py, float bx, float by, float r) {
		float qx = Math.abs(px) - bx + r;
		float qy = Math.abs(py) - by + r;
		float mx = Math.max(qx, 0.0f);
		float my = Math.max(qy, 0.0f);
		return Math.min(Math.max(qx, qy), 0.0f) + length(mx, my) - r;
	}

	private static float sdArc(float px, float py, float radius, float halfAngleRad) {
		float angle = (float) Math.atan2(py, px);
		if (Math.abs(angle) <= halfAngleRad) {
			return Math.abs(length(px, py) - radius);
		}
		float ex = radius * (float) Math.cos(halfAngleRad);
		float ey = radius * (float) Math.sin(halfAngleRad);
		float dTop = length(px - ex, py + ey);
		float dBottom = length(px - ex, py - ey);
		return Math.min(dTop, dBottom);
	}

	private static float sdEllipseStroke(float px, float py, float rx, float ry) {
		int segments = 32;
		float minD = Float.MAX_VALUE;
		float prevX = rx;
		float prevY = 0.0f;
		for (int i = 1; i <= segments; i++) {
			float theta = (float) (2.0 * Math.PI * i / segments);
			float curX = rx * (float) Math.cos(theta);
			float curY = ry * (float) Math.sin(theta);
			float d = sdSegment(px, py, prevX, prevY, curX, curY);
			if (d < minD) {
				minD = d;
			}
			prevX = curX;
			prevY = curY;
		}
		return minD;
	}

	private static float length(float x, float y) {
		return (float) Math.sqrt(x * x + y * y);
	}

	private static float smoothstep(float edge0, float edge1, float x) {
		float t = Math.max(0.0f, Math.min(1.0f, (x - edge0) / (edge1 - edge0)));
		return t * t * (3.0f - 2.0f * t);
	}
}
