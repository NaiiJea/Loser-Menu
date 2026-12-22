package dev.naiijea.losermenu.screen;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

/**
 * Hardware-accelerated SDF rounded rectangle renderer supporting anti-aliased fills,
 * vertical gradients, crisp sub-pixel hairline borders, and smooth soft shadows/glows.
 */
public final class SdfRenderer {
	public static final VertexFormat SDF_VERTEX_FORMAT = VertexFormat.builder()
		.add("Position", VertexFormatElement.POSITION)
		.add("Color", VertexFormatElement.COLOR)
		.add("UV0", VertexFormatElement.UV0)
		.add("UV1", VertexFormatElement.UV1)
		.add("UV2", VertexFormatElement.UV2)
		.build();

	public static final RenderPipeline SDF_PIPELINE = RenderPipelines.register(
		RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
			.withLocation(Identifier.of(LoserMenuClient.MOD_ID, "pipeline/sdf_rounded_rect"))
			.withVertexShader(Identifier.of(LoserMenuClient.MOD_ID, "core/sdf_rounded_rect"))
			.withFragmentShader(Identifier.of(LoserMenuClient.MOD_ID, "core/sdf_rounded_rect"))
			.withBlend(BlendFunction.TRANSLUCENT)
			.withVertexFormat(SDF_VERTEX_FORMAT, VertexFormat.DrawMode.QUADS)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withDepthWrite(false)
			.withCull(false)
			.build()
	);

	private SdfRenderer() {
	}

	/**
	 * Ensures the SDF render pipeline is registered before shader loading begins.
	 */
	public static void init() {
		// Class initialization registers SDF_PIPELINE.
	}

	public static float getGuiScale() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.getWindow() == null) {
			return 1.0f;
		}
		return Math.max(1.0f, (float) client.getWindow().getScaleFactor());
	}

	public static float hairlineThickness() {
		return Math.max(0.35f, 1.25f / getGuiScale());
	}

	public static float focusBorderThickness() {
		return Math.max(0.75f, 2.0f / getGuiScale());
	}

	public static void fillRoundedRect(
		DrawContext context,
		float x,
		float y,
		float width,
		float height,
		float radius,
		int color
	) {
		submit(context, x, y, width, height, radius, 0.0f, color, color);
	}

	public static void fillRoundedRectGradient(
		DrawContext context,
		float x,
		float y,
		float width,
		float height,
		float radius,
		int topColor,
		int bottomColor
	) {
		submit(context, x, y, width, height, radius, 0.0f, topColor, bottomColor);
	}

	public static void drawRoundedBorder(
		DrawContext context,
		float x,
		float y,
		float width,
		float height,
		float radius,
		float thickness,
		int color
	) {
		if (thickness <= 0.0f) {
			return;
		}
		submit(context, x, y, width, height, radius, thickness, color, color);
	}

	public static void drawSoftShadow(
		DrawContext context,
		float x,
		float y,
		float width,
		float height,
		float radius,
		float feather,
		int color
	) {
		if (feather <= 0.0f) {
			return;
		}
		submit(context, x, y, width, height, radius, -feather, color, color);
	}

	private static void submit(
		DrawContext context,
		float x,
		float y,
		float width,
		float height,
		float radius,
		float modeParam,
		int topColor,
		int bottomColor
	) {
		if (width <= 0.0f || height <= 0.0f) {
			return;
		}
		if ((topColor >>> 24) == 0 && (bottomColor >>> 24) == 0) {
			return;
		}

		float halfW = width * 0.5f;
		float halfH = height * 0.5f;
		float clampedRadius = Math.max(0.0f, Math.min(radius, Math.min(halfW, halfH)));
		float pad = modeParam < 0.0f ? (-modeParam + 1.0f) : 1.0f;

		float qx0 = x - pad;
		float qy0 = y - pad;
		float qx1 = x + width + pad;
		float qy1 = y + height + pad;

		Matrix3x2f pose = new Matrix3x2f(context.getMatrices());
		ScreenRect scissorArea = context.scissorStack.peekLast();

		int bx0 = (int) Math.floor(qx0);
		int by0 = (int) Math.floor(qy0);
		int bx1 = (int) Math.ceil(qx1);
		int by1 = (int) Math.ceil(qy1);
		ScreenRect bounds = new ScreenRect(bx0, by0, bx1 - bx0, by1 - by0).transformEachVertex(pose);
		if (scissorArea != null) {
			bounds = bounds.intersection(scissorArea);
		}

		context.state.addSimpleElement(new SdfRoundedRectGuiElementRenderState(
			pose,
			qx0,
			qy0,
			qx1,
			qy1,
			halfW,
			halfH,
			pad,
			clampedRadius,
			modeParam,
			topColor,
			bottomColor,
			scissorArea,
			bounds
		));
	}

	private static int clampShort(int value) {
		return Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
	}

	private record SdfRoundedRectGuiElementRenderState(
		Matrix3x2f pose,
		float qx0,
		float qy0,
		float qx1,
		float qy1,
		float halfW,
		float halfH,
		float pad,
		float radius,
		float modeParam,
		int topColor,
		int bottomColor,
		@Nullable ScreenRect scissorArea,
		@Nullable ScreenRect bounds
	) implements SimpleGuiElementRenderState {

		@Override
		public void setupVertices(VertexConsumer vertices) {
			float lx0 = -(this.halfW + this.pad);
			float ly0 = -(this.halfH + this.pad);
			float lx1 = this.halfW + this.pad;
			float ly1 = this.halfH + this.pad;

			int halfWFixed = clampShort(Math.round(this.halfW * 16.0f));
			int halfHFixed = clampShort(Math.round(this.halfH * 16.0f));
			int radiusFixed = clampShort(Math.round(this.radius * 16.0f));
			int modeFixed = clampShort(Math.round(this.modeParam * 64.0f));

			// Standard GUI quad winding order: top-left -> bottom-left -> bottom-right -> top-right
			vertices.vertex(this.pose, this.qx0, this.qy0)
				.color(this.topColor)
				.texture(lx0, ly0)
				.overlay(halfWFixed, halfHFixed)
				.light(radiusFixed, modeFixed);
			vertices.vertex(this.pose, this.qx0, this.qy1)
				.color(this.bottomColor)
				.texture(lx0, ly1)
				.overlay(halfWFixed, halfHFixed)
				.light(radiusFixed, modeFixed);
			vertices.vertex(this.pose, this.qx1, this.qy1)
				.color(this.bottomColor)
				.texture(lx1, ly1)
				.overlay(halfWFixed, halfHFixed)
				.light(radiusFixed, modeFixed);
			vertices.vertex(this.pose, this.qx1, this.qy0)
				.color(this.topColor)
				.texture(lx1, ly0)
				.overlay(halfWFixed, halfHFixed)
				.light(radiusFixed, modeFixed);
		}

		@Override
		public RenderPipeline pipeline() {
			return SDF_PIPELINE;
		}

		@Override
		public TextureSetup textureSetup() {
			return TextureSetup.empty();
		}

		@Override
		public @Nullable ScreenRect scissorArea() {
			return this.scissorArea;
		}

		@Override
		public @Nullable ScreenRect bounds() {
			return this.bounds;
		}
	}
}
