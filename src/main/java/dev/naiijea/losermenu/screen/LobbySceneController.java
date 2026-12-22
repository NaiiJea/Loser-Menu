package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.CubeMapRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.RotatingCubeMapRenderer;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Coordinates the title screen lobby backdrop lifecycle with explicit separation between:
 * <ul>
 *   <li>Scene/camera state ({@link SceneCameraState}).</li>
 *   <li>Player preview pose, gaze, drag, and walk-in state ({@link PlayerPreviewState}).</li>
 *   <li>Fallback panorama and gradient rendering ({@link FallbackBackdropRenderer}).</li>
 * </ul>
 * <p>
 * Missing, unregistered, or unloaded preview worlds always degrade safely to a live world
 * (if present), custom/vanilla panorama, or the bright gradient backdrop instead of failing
 * silently or blocking startup.
 */
public final class LobbySceneController {
	public enum LifecycleState {
		UNINITIALIZED,
		READY,
		ATTACHED,
		FALLBACK,
		DETACHED
	}

	public enum SceneMode {
		PREVIEW_WORLD,
		LIVE_WORLD,
		CUSTOM_PANORAMA,
		VANILLA_PANORAMA,
		GRADIENT_FALLBACK
	}

	/**
	 * Optional hook allowing a dedicated preview/lobby world to drive the menu background.
	 */
	public interface PreviewWorldHook {
		/**
		 * Returns {@code true} only when the preview world is fully loaded and safe to render.
		 */
		default boolean isWorldLoaded(MinecraftClient client) {
			return false;
		}

		/**
		 * Called when the title screen attaches to the scene controller.
		 */
		default void onAttach(MinecraftClient client) {
		}

		/**
		 * Called when the title screen detaches from the scene controller.
		 */
		default void onDetach(MinecraftClient client) {
		}

		/**
		 * Renders the preview world behind the menu UI using the current camera state.
		 * Return {@code true} if the frame was rendered and fallback should be skipped.
		 */
		boolean render(
			DrawContext context,
			MinecraftClient client,
			SceneCameraState camera,
			int width,
			int height,
			float delta
		);
	}

	/**
	 * Holds scene/camera orbit, idle sway, and pointer parallax state independent of rendering widgets.
	 */
	public static final class SceneCameraState {
		private static final float SWAY_SPEED_RAD_PER_SEC = 0.35f;
		private static final float SWAY_YAW_AMP = 1.6f;
		private static final float SWAY_PITCH_AMP = 0.7f;
		private static final float POINTER_YAW_RANGE = 4.5f;
		private static final float POINTER_PITCH_RANGE = 2.4f;
		private static final float POINTER_SMOOTHING = 5.0f;

		private float baseYaw;
		private float basePitch;
		private float yaw;
		private float pitch;
		private float swayPhase;
		private float pointerOffsetX;
		private float pointerOffsetY;
		private boolean worldReady;
		private long lastUpdateNanos;

		public SceneCameraState() {
			this.reset();
		}

		public void reset() {
			this.baseYaw = 0.0f;
			this.basePitch = 0.0f;
			this.yaw = 0.0f;
			this.pitch = 0.0f;
			this.swayPhase = 0.0f;
			this.pointerOffsetX = 0.0f;
			this.pointerOffsetY = 0.0f;
			this.worldReady = false;
			this.lastUpdateNanos = System.nanoTime();
		}

		public void update(int mouseX, int mouseY, int width, int height, boolean worldReady) {
			long nowNanos = System.nanoTime();
			float dt = Math.max(0.001f, Math.min(0.05f, (nowNanos - this.lastUpdateNanos) / 1_000_000_000.0f));
			this.lastUpdateNanos = nowNanos;
			this.worldReady = worldReady;

			this.swayPhase = (this.swayPhase + SWAY_SPEED_RAD_PER_SEC * dt) % ((float) (Math.PI * 2.0));

			float targetX = 0.0f;
			float targetY = 0.0f;
			if (width > 0 && height > 0) {
				targetX = MathHelper.clamp((mouseX - width * 0.5f) / Math.max(1.0f, width * 0.5f), -1.0f, 1.0f);
				targetY = MathHelper.clamp((mouseY - height * 0.5f) / Math.max(1.0f, height * 0.5f), -1.0f, 1.0f);
			}

			float blend = 1.0f - (float) Math.exp(-POINTER_SMOOTHING * dt);
			this.pointerOffsetX += (targetX - this.pointerOffsetX) * blend;
			this.pointerOffsetY += (targetY - this.pointerOffsetY) * blend;

			float swayYaw = MathHelper.sin(this.swayPhase) * SWAY_YAW_AMP;
			float swayPitch = MathHelper.cos(this.swayPhase * 0.7f) * SWAY_PITCH_AMP;

			this.yaw = this.baseYaw + swayYaw + this.pointerOffsetX * POINTER_YAW_RANGE;
			this.pitch = MathHelper.clamp(
				this.basePitch + swayPitch + this.pointerOffsetY * POINTER_PITCH_RANGE,
				-35.0f,
				35.0f
			);
		}

		public float getYaw() {
			return this.yaw;
		}

		public float getPitch() {
			return this.pitch;
		}

		public float getPointerOffsetX() {
			return this.pointerOffsetX;
		}

		public float getPointerOffsetY() {
			return this.pointerOffsetY;
		}

		public boolean isWorldReady() {
			return this.worldReady;
		}
	}

	/**
	 * Manages the 3D player preview pose, mouse-follow gaze/tilt, drag rotation,
	 * and walk-in entrance animation state.
	 */
	public static final class PlayerPreviewState {
		private static final float DEFAULT_X_ROTATION = -6.0f;
		private static final float DEFAULT_Y_ROTATION = -20.0f;
		private static final float IDLE_ROTATION_DEG_PER_SEC = 10.0f;
		private static final float RESUME_DELAY_MS = 1500.0f;
		private static final float MAX_BODY_TILT_X = 4.0f;
		private static final float MAX_BODY_TILT_Y = 7.0f;
		private static final float MAX_HEAD_YAW_RAD = 0.24f;
		private static final float MAX_HEAD_PITCH_RAD = 0.16f;
		private static final float TILT_SMOOTHING = 6.5f;

		private static final float WALK_IN_DURATION_SEC = 0.65f;
		private static final float WALK_IN_START_SCALE = 0.93f;
		private static final float WALK_IN_START_YAW_OFFSET = 18.0f;
		private static final float WALK_IN_OFFSET_RATIO = 0.08f;
		private static final float WALK_IN_MAX_LIMB_SWING = 0.42f;
		private static final float WALK_IN_STRIDE_RAD = (float) (Math.PI * 2.5);

		private float xRotation = DEFAULT_X_ROTATION;
		private float yRotation = DEFAULT_Y_ROTATION;
		private float tiltX;
		private float tiltY;
		private float headYaw;
		private float headPitch;
		private float hintAlpha;
		private float walkInDelay;
		private float walkInElapsed;
		private boolean walkInFinished;
		private boolean dragging;
		private long lastInteractTimeMs;
		private long lastFrameNanos;

		public PlayerPreviewState() {
			this.resetForEntry();
		}

		public void resetForEntry() {
			this.xRotation = DEFAULT_X_ROTATION;
			this.yRotation = DEFAULT_Y_ROTATION;
			this.tiltX = 0.0f;
			this.tiltY = 0.0f;
			this.headYaw = 0.0f;
			this.headPitch = 0.0f;
			this.hintAlpha = 0.0f;
			this.walkInDelay = 0.0f;
			this.walkInElapsed = 0.0f;
			this.walkInFinished = false;
			this.dragging = false;
			this.lastInteractTimeMs = 0L;
			this.lastFrameNanos = System.nanoTime();
		}

		public boolean isWalkInFinished() {
			return this.walkInFinished;
		}

		public void finishWalkIn() {
			if (this.walkInFinished) {
				return;
			}
			this.walkInDelay = 0.0f;
			this.walkInElapsed = WALK_IN_DURATION_SEC;
			this.walkInFinished = true;
			this.lastInteractTimeMs = System.currentTimeMillis();
		}

		public void setWalkInDelay(float delaySeconds) {
			if (this.walkInFinished) {
				this.walkInDelay = 0.0f;
				return;
			}
			this.walkInDelay = Math.max(0.0f, delaySeconds);
		}

		public boolean isWalkInStarted() {
			return this.walkInFinished || this.walkInDelay <= 0.0f;
		}

		public void update(
			boolean hovered,
			int mouseX,
			int mouseY,
			int stageX,
			int stageY,
			int stageWidth,
			int stageHeight,
			int screenWidth,
			int screenHeight
		) {
			long nowNanos = System.nanoTime();
			float dt = Math.max(0.001f, Math.min(0.05f, (nowNanos - this.lastFrameNanos) / 1_000_000_000.0f));
			this.lastFrameNanos = nowNanos;

			if (!this.walkInFinished) {
				if (this.walkInDelay > 0.0f) {
					this.walkInDelay = Math.max(0.0f, this.walkInDelay - dt);
				} else {
					this.walkInElapsed = Math.min(WALK_IN_DURATION_SEC, this.walkInElapsed + dt);
					if (this.walkInElapsed >= WALK_IN_DURATION_SEC) {
						this.finishWalkIn();
					}
				}
			}

			long nowMs = System.currentTimeMillis();
			if (this.walkInFinished && !this.dragging && (nowMs - this.lastInteractTimeMs) > RESUME_DELAY_MS) {
				this.yRotation = (this.yRotation + IDLE_ROTATION_DEG_PER_SEC * dt) % 360.0f;
			}

			float targetTiltX = 0.0f;
			float targetTiltY = 0.0f;
			float targetHeadYaw = 0.0f;
			float targetHeadPitch = 0.0f;

			if (!this.dragging && screenWidth > 0 && screenHeight > 0) {
				float centerX = stageX + stageWidth * 0.5f;
				float centerY = stageY + stageHeight * 0.36f;
				float normW = Math.max(120.0f, screenWidth * 0.45f);
				float normH = Math.max(120.0f, screenHeight * 0.45f);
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

			float hintTarget = (hovered || this.dragging) ? 1.0f : 0.0f;
			float hintBlend = 1.0f - (float) Math.exp(-10.0f * dt);
			this.hintAlpha += (hintTarget - this.hintAlpha) * hintBlend;
		}

		public void beginDrag() {
			this.dragging = true;
			this.finishWalkIn();
			this.lastInteractTimeMs = System.currentTimeMillis();
		}

		public void drag(double deltaX, double deltaY) {
			this.dragging = true;
			this.finishWalkIn();
			this.lastInteractTimeMs = System.currentTimeMillis();
			this.yRotation += (float) deltaX * 2.2f;
			this.xRotation = MathHelper.clamp(this.xRotation - (float) deltaY * 2.0f, -35.0f, 35.0f);
		}

		public void endDrag() {
			this.dragging = false;
			this.lastInteractTimeMs = System.currentTimeMillis();
		}

		public float getWalkInProgress() {
			if (this.walkInFinished) {
				return 1.0f;
			}
			if (this.walkInDelay > 0.0f) {
				return 0.0f;
			}
			float linear = MathHelper.clamp(this.walkInElapsed / WALK_IN_DURATION_SEC, 0.0f, 1.0f);
			float inv = 1.0f - linear;
			return 1.0f - inv * inv * inv;
		}

		public int getWalkInOffsetY(int modelHeight) {
			if (this.walkInFinished) {
				return 0;
			}
			float remaining = 1.0f - this.getWalkInProgress();
			if (remaining <= 0.001f) {
				return 0;
			}
			return Math.round(remaining * Math.max(8, modelHeight) * WALK_IN_OFFSET_RATIO);
		}

		public float getWalkInScale() {
			if (this.walkInFinished) {
				return 1.0f;
			}
			return MathHelper.lerp(this.getWalkInProgress(), WALK_IN_START_SCALE, 1.0f);
		}

		public float getWalkInYawOffset() {
			if (this.walkInFinished) {
				return 0.0f;
			}
			return (1.0f - this.getWalkInProgress()) * WALK_IN_START_YAW_OFFSET;
		}

		public float getWalkInLimbSwing() {
			if (this.walkInFinished) {
				return 0.0f;
			}
			float progress = this.getWalkInProgress();
			if (progress >= 0.999f) {
				return 0.0f;
			}
			float damp = 1.0f - progress;
			return MathHelper.sin(progress * WALK_IN_STRIDE_RAD) * WALK_IN_MAX_LIMB_SWING * damp;
		}

		public float getRenderXRotation() {
			return MathHelper.clamp(this.xRotation + this.tiltX, -40.0f, 40.0f);
		}

		public float getRenderYRotation() {
			return this.yRotation + this.tiltY + this.getWalkInYawOffset();
		}

		public float getHeadYaw() {
			return this.headYaw;
		}

		public float getHeadPitch() {
			return this.headPitch;
		}

		public float getHintAlpha() {
			return this.hintAlpha;
		}

		public boolean isDragging() {
			return this.dragging;
		}
	}

	/**
	 * Renders fallback backdrop layers when no live or preview world is active:
	 * custom resource-pack panorama -&gt; vanilla panorama -&gt; gradient fallback.
	 */
	public static final class FallbackBackdropRenderer {
		private static final Identifier CUSTOM_PANORAMA_BASE =
			Identifier.of(LoserMenuClient.MOD_ID, "textures/gui/title/background/panorama");
		private static final Identifier[] CUSTOM_PANORAMA_FACES = createPanoramaFaceIds();

		private boolean customPanoramaChecked;
		private @Nullable ResourceManager checkedResourceManager;
		private @Nullable RotatingCubeMapRenderer customPanoramaRenderer;
		private boolean customPanoramaFailureLogged;
		private boolean vanillaPanoramaFailureLogged;

		private static Identifier[] createPanoramaFaceIds() {
			Identifier[] faces = new Identifier[6];
			for (int i = 0; i < 6; i++) {
				faces[i] = Identifier.of(LoserMenuClient.MOD_ID, "textures/gui/title/background/panorama_" + i + ".png");
			}
			return faces;
		}

		public void invalidateCustomPanorama() {
			this.customPanoramaChecked = false;
			this.checkedResourceManager = null;
			this.customPanoramaRenderer = null;
			this.customPanoramaFailureLogged = false;
		}

		public SceneMode render(
			DrawContext context,
			@Nullable MinecraftClient client,
			int width,
			int height,
			@Nullable Runnable vanillaPanoramaFallback
		) {
			RotatingCubeMapRenderer customPanorama = this.resolveCustomPanorama(client);
			if (customPanorama != null) {
				try {
					customPanorama.render(context, width, height, true);
					return SceneMode.CUSTOM_PANORAMA;
				} catch (RuntimeException e) {
					if (!this.customPanoramaFailureLogged) {
						this.customPanoramaFailureLogged = true;
						LoserMenuClient.LOGGER.warn("Custom lobby panorama failed to render; falling back to vanilla panorama.", e);
					}
					this.customPanoramaRenderer = null;
				}
			}

			if (vanillaPanoramaFallback != null) {
				try {
					vanillaPanoramaFallback.run();
					return SceneMode.VANILLA_PANORAMA;
				} catch (RuntimeException e) {
					if (!this.vanillaPanoramaFailureLogged) {
						this.vanillaPanoramaFailureLogged = true;
						LoserMenuClient.LOGGER.warn("Vanilla panorama unavailable; falling back to gradient backdrop.", e);
					}
				}
			}

			return SceneMode.GRADIENT_FALLBACK;
		}

		private @Nullable RotatingCubeMapRenderer resolveCustomPanorama(@Nullable MinecraftClient client) {
			if (client == null || client.getResourceManager() == null || client.getTextureManager() == null) {
				return null;
			}
			ResourceManager resourceManager = client.getResourceManager();
			if (this.customPanoramaChecked && this.checkedResourceManager == resourceManager) {
				return this.customPanoramaRenderer;
			}
			this.checkedResourceManager = resourceManager;
			this.customPanoramaChecked = true;
			this.customPanoramaRenderer = null;
			try {
				int presentCount = 0;
				Identifier missingFace = null;
				for (Identifier face : CUSTOM_PANORAMA_FACES) {
					if (resourceManager.getResource(face).isPresent()) {
						presentCount++;
					} else if (missingFace == null) {
						missingFace = face;
					}
				}
				if (presentCount == CUSTOM_PANORAMA_FACES.length) {
					RotatingCubeMapRenderer renderer = new RotatingCubeMapRenderer(new CubeMapRenderer(CUSTOM_PANORAMA_BASE));
					renderer.registerTextures(client.getTextureManager());
					this.customPanoramaRenderer = renderer;
					LoserMenuClient.LOGGER.info("Loaded custom lobby panorama ({} faces) from {}.", presentCount, CUSTOM_PANORAMA_BASE);
				} else if (presentCount > 0) {
					LoserMenuClient.LOGGER.warn(
						"Custom lobby panorama is incomplete ({}/{} faces, missing {}); falling back to vanilla panorama.",
						presentCount,
						CUSTOM_PANORAMA_FACES.length,
						missingFace
					);
				}
			} catch (RuntimeException e) {
				LoserMenuClient.LOGGER.debug("Failed to probe custom lobby panorama; using default fallback.", e);
				this.customPanoramaRenderer = null;
			}
			return this.customPanoramaRenderer;
		}
	}

	private static boolean clientInitialized;
	private static volatile @Nullable PreviewWorldHook previewWorldHook;

	private final SceneCameraState cameraState = new SceneCameraState();
	private final PlayerPreviewState playerPreviewState = new PlayerPreviewState();
	private final FallbackBackdropRenderer fallbackBackdrop = new FallbackBackdropRenderer();

	private LifecycleState lifecycleState = LifecycleState.UNINITIALIZED;
	private @Nullable SceneMode activeMode;
	private boolean previewFailureLogged;
	private boolean previewUnloadedLogged;
	private boolean legacySceneFailureLogged;

	/**
	 * Lightweight, non-blocking client startup hook. Never triggers synchronous world loads.
	 */
	public static void onClientInit() {
		if (clientInitialized) {
			return;
		}
		clientInitialized = true;
		LoserMenuClient.LOGGER.info("Lobby scene controller initialized (safe fallback ready).");
	}

	public static void registerPreviewWorldHook(@Nullable PreviewWorldHook hook) {
		previewWorldHook = hook;
	}

	public static void clearPreviewWorldHook() {
		previewWorldHook = null;
	}

	public SceneCameraState getCameraState() {
		return this.cameraState;
	}

	public PlayerPreviewState getPlayerPreviewState() {
		return this.playerPreviewState;
	}

	public LifecycleState getLifecycleState() {
		return this.lifecycleState;
	}

	public @Nullable SceneMode getActiveMode() {
		return this.activeMode;
	}

	public void onScreenAttach(@Nullable MinecraftClient client, int width, int height) {
		if (client == null || width <= 0 || height <= 0) {
			this.lifecycleState = LifecycleState.FALLBACK;
			LoserMenuClient.LOGGER.warn("Lobby scene attach received invalid client or viewport ({}x{}); staying in fallback mode.", width, height);
			return;
		}

		boolean isFreshAttach =
			this.lifecycleState == LifecycleState.UNINITIALIZED
				|| this.lifecycleState == LifecycleState.READY
				|| this.lifecycleState == LifecycleState.DETACHED;

		if (!isFreshAttach) {
			return;
		}

		this.cameraState.reset();
		this.playerPreviewState.resetForEntry();
		this.fallbackBackdrop.invalidateCustomPanorama();
		this.previewFailureLogged = false;
		this.previewUnloadedLogged = false;
		this.legacySceneFailureLogged = false;

		PreviewWorldHook hook = previewWorldHook;
		boolean previewLoaded = false;
		if (hook != null) {
			try {
				hook.onAttach(client);
				previewLoaded = hook.isWorldLoaded(client);
			} catch (RuntimeException e) {
				this.previewFailureLogged = true;
				LoserMenuClient.LOGGER.warn("Lobby preview world hook failed during attach; falling back safely.", e);
			}
		}

		boolean liveWorldLoaded = SceneBackdrop.hasLiveWorld(client);
		if (previewLoaded || liveWorldLoaded) {
			this.lifecycleState = LifecycleState.ATTACHED;
			LoserMenuClient.LOGGER.debug("Lobby scene attached (previewLoaded={}, liveWorldLoaded={}).", previewLoaded, liveWorldLoaded);
		} else {
			this.lifecycleState = LifecycleState.FALLBACK;
			if (hook != null && !this.previewUnloadedLogged) {
				this.previewUnloadedLogged = true;
				LoserMenuClient.LOGGER.info("Lobby preview world is not loaded; activating safe backdrop fallback.");
			} else {
				LoserMenuClient.LOGGER.debug("No lobby preview world loaded; activating safe backdrop fallback.");
			}
		}
	}

	public void onScreenDetach(@Nullable MinecraftClient client) {
		if (this.lifecycleState == LifecycleState.DETACHED) {
			return;
		}

		PreviewWorldHook hook = previewWorldHook;
		if (hook != null && client != null) {
			try {
				hook.onDetach(client);
			} catch (RuntimeException e) {
				LoserMenuClient.LOGGER.warn("Lobby preview world hook failed during detach.", e);
			}
		}

		this.lifecycleState = LifecycleState.DETACHED;
		this.activeMode = null;
	}

	public void renderBackground(
		@Nullable DrawContext context,
		@Nullable MinecraftClient client,
		int width,
		int height,
		int mouseX,
		int mouseY,
		float delta,
		@Nullable Runnable vanillaPanoramaFallback
	) {
		if (context == null || width <= 0 || height <= 0) {
			return;
		}

		PreviewWorldHook hook = previewWorldHook;
		boolean previewLoaded = false;
		if (hook != null && client != null && !this.previewFailureLogged) {
			try {
				previewLoaded = hook.isWorldLoaded(client);
			} catch (RuntimeException e) {
				this.previewFailureLogged = true;
				LoserMenuClient.LOGGER.warn("Lobby preview world readiness check failed; falling back safely.", e);
			}
		}

		boolean liveWorldLoaded = SceneBackdrop.hasLiveWorld(client);
		this.cameraState.update(mouseX, mouseY, width, height, previewLoaded || liveWorldLoaded);

		SceneMode resolvedMode = this.renderSceneLayer(
			context,
			client,
			hook,
			previewLoaded,
			liveWorldLoaded,
			width,
			height,
			delta,
			vanillaPanoramaFallback
		);

		this.recordActiveMode(resolvedMode);

		boolean backdropRendered = resolvedMode != SceneMode.GRADIENT_FALLBACK;
		GlassBackdrop.renderBackdrop(context, width, height, client, backdropRendered, false);
	}

	private SceneMode renderSceneLayer(
		DrawContext context,
		@Nullable MinecraftClient client,
		@Nullable PreviewWorldHook hook,
		boolean previewLoaded,
		boolean liveWorldLoaded,
		int width,
		int height,
		float delta,
		@Nullable Runnable vanillaPanoramaFallback
	) {
		if (hook != null && client != null && !this.previewFailureLogged) {
			if (previewLoaded) {
				try {
					if (hook.render(context, client, this.cameraState, width, height, delta)) {
						return SceneMode.PREVIEW_WORLD;
					}
				} catch (RuntimeException e) {
					this.previewFailureLogged = true;
					LoserMenuClient.LOGGER.warn("Lobby preview world render failed; falling back safely.", e);
				}
			} else if (!this.previewUnloadedLogged) {
				this.previewUnloadedLogged = true;
				LoserMenuClient.LOGGER.info("Lobby preview world is unloaded; using safe backdrop fallback.");
			}
		}

		SceneBackdrop.SceneRenderer legacyRenderer = SceneBackdrop.getCustomScene();
		if (legacyRenderer != null && client != null && !this.legacySceneFailureLogged) {
			try {
				if (legacyRenderer.render(context, client, width, height, delta)) {
					return SceneMode.PREVIEW_WORLD;
				}
			} catch (RuntimeException e) {
				this.legacySceneFailureLogged = true;
				LoserMenuClient.LOGGER.warn("Custom menu scene renderer failed; falling back to panorama.", e);
			}
		}

		if (liveWorldLoaded) {
			return SceneMode.LIVE_WORLD;
		}

		return this.fallbackBackdrop.render(context, client, width, height, vanillaPanoramaFallback);
	}

	private void recordActiveMode(SceneMode mode) {
		if (this.activeMode == mode) {
			return;
		}
		SceneMode previous = this.activeMode;
		this.activeMode = mode;
		this.lifecycleState = (mode == SceneMode.PREVIEW_WORLD || mode == SceneMode.LIVE_WORLD)
			? LifecycleState.ATTACHED
			: LifecycleState.FALLBACK;

		if (previous != null) {
			LoserMenuClient.LOGGER.info("Lobby scene mode changed from {} to {}.", previous, mode);
		} else {
			LoserMenuClient.LOGGER.debug("Lobby scene rendering with mode {}.", mode);
		}
	}
}
