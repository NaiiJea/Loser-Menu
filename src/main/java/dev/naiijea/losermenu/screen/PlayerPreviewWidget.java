package dev.naiijea.losermenu.screen;

import com.mojang.authlib.GameProfile;
import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.navigation.GuiNavigation;
import net.minecraft.client.gui.navigation.GuiNavigationPath;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.LoadedEntityModels;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.session.Session;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Interactive, gently rotating 3D player model stage rendered directly via
 * Minecraft's GUI player skin pipeline, with subtle mouse-follow head/body tilt
 * and safe fallbacks when offline or when entity models/skins are unavailable.
 */
public class PlayerPreviewWidget extends ClickableWidget {
	private static final float DEFAULT_X_ROTATION = -6.0f;
	private static final float DEFAULT_Y_ROTATION = -20.0f;
	private static final float IDLE_ROTATION_DEG_PER_SEC = 10.0f;
	private static final float RESUME_DELAY_MS = 1500.0f;
	private static final float MODEL_PIVOT_OFFSET = -1.0625f;
	private static final float MAX_BODY_TILT_X = 4.0f;
	private static final float MAX_BODY_TILT_Y = 7.0f;
	private static final float MAX_HEAD_YAW_RAD = 0.24f;
	private static final float MAX_HEAD_PITCH_RAD = 0.16f;
	private static final float TILT_SMOOTHING = 6.5f;
	private static final int NAMEPLATE_HEIGHT = 18;
	private static final int NAMEPLATE_GAP = 6;
	private static final int NAMEPLATE_SPACE = NAMEPLATE_HEIGHT + NAMEPLATE_GAP;

	private final @Nullable PlayerEntityModel wideModel;
	private final @Nullable PlayerEntityModel slimModel;
	private final Supplier<SkinTextures> skinSupplier;
	private final boolean modelsReady;
	private final String displayName;

	private float xRotation = DEFAULT_X_ROTATION;
	private float yRotation = DEFAULT_Y_ROTATION;
	private float tiltX;
	private float tiltY;
	private float headYaw;
	private float headPitch;
	private float hintAlpha;
	private boolean dragging;
	private long lastInteractTimeMs;
	private long lastFrameNanos;
	private boolean renderFailed;

	public PlayerPreviewWidget(int x, int y, int width, int height, MinecraftClient client) {
		super(x, y, width, height, ScreenTexts.EMPTY);

		PlayerEntityModel wide = null;
		PlayerEntityModel slim = null;
		boolean ready = false;
		try {
			LoadedEntityModels models = client.getLoadedEntityModels();
			if (models != null) {
				wide = new PlayerEntityModel(models.getModelPart(EntityModelLayers.PLAYER), false);
				EntityModelLayer slimLayer = resolveSlimPlayerLayer();
				slim = new PlayerEntityModel(models.getModelPart(slimLayer), true);
				ready = true;
			}
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.warn("Failed to initialize player preview models; falling back to placeholder.", e);
		}

		this.wideModel = wide;
		this.slimModel = slim;
		this.modelsReady = ready;
		this.skinSupplier = createSafeSkinSupplier(client);
		this.displayName = resolveUsername(client);
		this.lastFrameNanos = System.nanoTime();
	}

	private static String resolveUsername(MinecraftClient client) {
		try {
			Session session = client != null ? client.getSession() : null;
			if (session != null && session.getUsername() != null && !session.getUsername().isBlank()) {
				return session.getUsername();
			}
		} catch (RuntimeException ignored) {
			// Fall back to default label
		}
		return "Player";
	}

	private static EntityModelLayer resolveSlimPlayerLayer() {
		// Yarn 1.21.11+build.6 has two fields named PLAYER_SLIM in EntityModelLayers
		// (EntityModelLayer and EquipmentModelData<EntityModelLayer>), so pick the layer by type.
		for (Field field : EntityModelLayers.class.getFields()) {
			if ("PLAYER_SLIM".equals(field.getName()) && field.getType() == EntityModelLayer.class) {
				try {
					Object value = field.get(null);
					if (value instanceof EntityModelLayer layer) {
						return layer;
					}
				} catch (IllegalAccessException ignored) {
					// Fall back to standard player layer below
				}
			}
		}
		return EntityModelLayers.PLAYER;
	}

	private static Supplier<SkinTextures> createSafeSkinSupplier(MinecraftClient client) {
		try {
			GameProfile profile = client.getGameProfile();
			if (profile != null && client.getSkinProvider() != null) {
				Supplier<SkinTextures> providerSupplier = client.getSkinProvider().supplySkinTextures(profile, false);
				return () -> {
					try {
						SkinTextures textures = providerSupplier.get();
						if (textures != null) {
							return textures;
						}
					} catch (RuntimeException ignored) {
						// Fall through to deterministic default skin
					}
					return safeDefaultSkin(profile);
				};
			}
			return () -> safeDefaultSkin(profile);
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.warn("Failed to acquire session skin supplier; using default skin.", e);
			return DefaultSkinHelper::getSteve;
		}
	}

	private static SkinTextures safeDefaultSkin(@Nullable GameProfile profile) {
		try {
			if (profile != null) {
				return DefaultSkinHelper.getSkinTextures(profile);
			}
			UUID fallbackUuid = new UUID(0L, 0L);
			return DefaultSkinHelper.getSkinTextures(fallbackUuid);
		} catch (RuntimeException ignored) {
			return DefaultSkinHelper.getSteve();
		}
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();
		if (width <= 8 || height <= 8) {
			return;
		}

		long nowNanos = System.nanoTime();
		float dt = Math.max(0.001f, Math.min(0.05f, (nowNanos - this.lastFrameNanos) / 1_000_000_000.0f));
		this.lastFrameNanos = nowNanos;

		long nowMs = System.currentTimeMillis();
		if (!this.dragging && (nowMs - this.lastInteractTimeMs) > RESUME_DELAY_MS) {
			this.yRotation = (this.yRotation + IDLE_ROTATION_DEG_PER_SEC * dt) % 360.0f;
		}

		// Subtle mouse-follow head/body tilt weighted so the neck never twists backward
		MinecraftClient client = MinecraftClient.getInstance();
		float targetTiltX = 0.0f;
		float targetTiltY = 0.0f;
		float targetHeadYaw = 0.0f;
		float targetHeadPitch = 0.0f;

		if (!this.dragging && client != null && client.currentScreen != null) {
			float centerX = x + width * 0.5f;
			float centerY = y + height * 0.36f;
			float normW = Math.max(120.0f, client.currentScreen.width * 0.45f);
			float normH = Math.max(120.0f, client.currentScreen.height * 0.45f);
			float nx = MathHelper.clamp((mouseX - centerX) / normW, -1.0f, 1.0f);
			float ny = MathHelper.clamp((mouseY - centerY) / normH, -1.0f, 1.0f);
			float facingWeight = Math.max(0.0f, MathHelper.cos((float) Math.toRadians(this.yRotation)));

			targetTiltX = -ny * MAX_BODY_TILT_X;
			targetTiltY = nx * MAX_BODY_TILT_Y * (0.35f + 0.65f * facingWeight);
			targetHeadYaw = nx * MAX_HEAD_YAW_RAD * facingWeight;
			targetHeadPitch = ny * MAX_HEAD_PITCH_RAD * facingWeight;
		}

		float tiltBlend = 1.0f - (float) Math.exp(-TILT_SMOOTHING * dt);
		this.tiltX += (targetTiltX - this.tiltX) * tiltBlend;
		this.tiltY += (targetTiltY - this.tiltY) * tiltBlend;
		this.headYaw += (targetHeadYaw - this.headYaw) * tiltBlend;
		this.headPitch += (targetHeadPitch - this.headPitch) * tiltBlend;

		float hintTarget = (this.isHovered() || this.dragging) ? 1.0f : 0.0f;
		float hintBlend = 1.0f - (float) Math.exp(-10.0f * dt);
		this.hintAlpha += (hintTarget - this.hintAlpha) * hintBlend;

		// Subtle frosted nameplate above the model stage
		int modelTop = y + (height >= 96 ? NAMEPLATE_SPACE : 0);
		if (height >= 96 && client != null) {
			this.renderNameplate(context, client.textRenderer, x, y, width);
		}

		// Subtle pedestal shadow grounded beneath the player's feet
		int availableModelHeight = Math.max(24, (y + height) - modelTop);
		int shadowWidth = Math.min(width - 12, Math.max(42, (int) (availableModelHeight * 0.40f)));
		int shadowHeight = Math.max(5, Math.min(8, availableModelHeight / 22));
		int shadowX = x + (width - shadowWidth) / 2;
		int shadowY = y + height - shadowHeight - 8;
		GlassBackdrop.fillRoundedRect(context, shadowX - 5, shadowY - 1, shadowWidth + 10, shadowHeight + 2, shadowHeight / 2 + 1, BentoTheme.STAGE_SHADOW_OUTER);
		GlassBackdrop.fillRoundedRect(context, shadowX, shadowY, shadowWidth, shadowHeight, shadowHeight / 2, BentoTheme.STAGE_SHADOW_INNER);

		boolean rendered = false;
		if (this.modelsReady && !this.renderFailed) {
			try {
				SkinTextures textures = this.skinSupplier.get();
				if (textures != null && textures.body() != null) {
					Identifier texturePath = textures.body().texturePath();
					PlayerEntityModel model = textures.model() == PlayerSkinType.SLIM ? this.slimModel : this.wideModel;
					if (model != null && texturePath != null) {
						model.head.yaw = this.headYaw;
						model.head.pitch = this.headPitch;

						int modelBottom = y + height - 8;
						int modelHeight = Math.max(16, modelBottom - modelTop);
						float scale = 0.88f * modelHeight / 2.125f;
						float renderX = MathHelper.clamp(this.xRotation + this.tiltX, -40.0f, 40.0f);
						float renderY = this.yRotation + this.tiltY;
						context.addPlayerSkin(
							model,
							texturePath,
							scale,
							renderX,
							renderY,
							MODEL_PIVOT_OFFSET,
							x,
							modelTop,
							x + width,
							modelBottom
						);
						rendered = true;
					}
				}
			} catch (RuntimeException e) {
				this.renderFailed = true;
				LoserMenuClient.LOGGER.warn("Failed to render 3D player preview; disabling preview model.", e);
			}
		}

		if (!rendered) {
			this.renderFallbackSilhouette(context, x, modelTop, width, availableModelHeight);
		}

		if (this.hintAlpha > 0.03f && client != null) {
			TextRenderer textRenderer = client.textRenderer;
			String hint = "Drag to rotate";
			int hintWidth = MenuFonts.width(textRenderer, hint);
			int hintX = x + (width - hintWidth) / 2;
			int hintY = y + height - textRenderer.fontHeight + 2;
			MenuFonts.draw(context, textRenderer, hint, hintX, hintY, BentoTheme.withAlpha(BentoTheme.TEXT_MUTED, this.hintAlpha));
		}
	}

	private void renderNameplate(DrawContext context, TextRenderer textRenderer, int x, int y, int width) {
		String tag = "  You";
		int tagWidth = MenuFonts.width(textRenderer, tag);
		int padX = 8;
		int maxNameWidth = Math.max(24, width - padX * 2 - tagWidth - 8);
		String name = MenuFonts.trimToWidth(textRenderer, this.displayName, maxNameWidth);
		int nameWidth = MenuFonts.boldWidth(textRenderer, name);

		int pillWidth = Math.min(width - 4, padX * 2 + nameWidth + tagWidth);
		int pillX = x + (width - pillWidth) / 2;
		int pillY = y + 1;

		GlassBackdrop.fillRoundedRect(context, pillX, pillY, pillWidth, NAMEPLATE_HEIGHT, 6, BentoTheme.NAMEPLATE_BG);
		GlassBackdrop.drawRoundedBorder(context, pillX, pillY, pillWidth, NAMEPLATE_HEIGHT, 6, BentoTheme.BORDER_PILL);

		int textY = pillY + (NAMEPLATE_HEIGHT - textRenderer.fontHeight) / 2 + 1;
		int textX = pillX + padX;
		MenuFonts.drawBold(context, textRenderer, name, textX, textY, BentoTheme.TEXT_PRIMARY);
		if (textX + nameWidth + tagWidth <= pillX + pillWidth - 4) {
			MenuFonts.draw(context, textRenderer, tag, textX + nameWidth, textY, BentoTheme.TEXT_MUTED);
		}
	}

	private void renderFallbackSilhouette(DrawContext context, int x, int y, int width, int height) {
		int cardWidth = Math.min(width - 20, 64);
		int cardHeight = Math.min(height - 28, 96);
		if (cardWidth <= 12 || cardHeight <= 12) {
			return;
		}
		int cardX = x + (width - cardWidth) / 2;
		int cardY = y + (height - cardHeight) / 2;
		BentoTheme.fillRoundedRect(context, cardX, cardY, cardWidth, cardHeight, 8, BentoTheme.GLASS_PANEL_BG);
		BentoTheme.drawRoundedBorder(context, cardX, cardY, cardWidth, cardHeight, 8, BentoTheme.BORDER_SUBTLE);

		int headSize = Math.max(12, cardWidth / 3);
		int headX = x + (width - headSize) / 2;
		int headY = cardY + cardHeight / 4;
		BentoTheme.fillRoundedRect(context, headX, headY, headSize, headSize, 3, BentoTheme.GLASS_CONTROL_HOVER);

		int bodyW = Math.max(16, cardWidth / 2);
		int bodyH = Math.max(18, cardHeight / 3);
		int bodyX = x + (width - bodyW) / 2;
		int bodyY = headY + headSize + 4;
		BentoTheme.fillRoundedRect(context, bodyX, bodyY, bodyW, bodyH, 3, BentoTheme.GLASS_CONTROL_HOVER);
	}

	@Override
	public void onClick(Click click, boolean doubled) {
		this.dragging = true;
		this.lastInteractTimeMs = System.currentTimeMillis();
	}

	@Override
	public void onRelease(Click click) {
		this.dragging = false;
		this.lastInteractTimeMs = System.currentTimeMillis();
	}

	@Override
	protected void onDrag(Click click, double deltaX, double deltaY) {
		this.dragging = true;
		this.lastInteractTimeMs = System.currentTimeMillis();
		this.yRotation += (float) deltaX * 2.2f;
		this.xRotation = MathHelper.clamp(this.xRotation - (float) deltaY * 2.0f, -35.0f, 35.0f);
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
		// Silent drag stage
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		// Decorative / pointer-interactive preview
	}

	@Override
	public @Nullable GuiNavigationPath getNavigationPath(GuiNavigation navigation) {
		// Skip preview viewport during keyboard tab/arrow navigation
		return null;
	}
}
