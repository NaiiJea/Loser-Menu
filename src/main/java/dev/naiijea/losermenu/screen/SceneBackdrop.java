package dev.naiijea.losermenu.screen;

import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.CubeMapRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.RotatingCubeMapRenderer;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Manages the title screen backdrop pipeline:
 * <ol>
 *   <li>Optional registered live/preview world {@link SceneRenderer}.</li>
 *   <li>Active Minecraft world when {@code client.world != null}.</li>
 *   <li>Optional custom resource-pack cubemap under {@code assets/loser-menu/textures/gui/title/background/panorama_*.png}.</li>
 *   <li>Vanilla rotating panorama fallback (caller handles bright gradient fallback when this returns {@code false}).</li>
 * </ol>
 */
public final class SceneBackdrop {
	@FunctionalInterface
	public interface SceneRenderer {
		/**
		 * Renders a custom live/preview world scene behind the menu.
		 * Return {@code true} if the scene was rendered and panorama fallback should be skipped.
		 */
		boolean render(DrawContext context, MinecraftClient client, int width, int height, float delta);
	}

	private static final Identifier CUSTOM_PANORAMA_BASE =
		Identifier.of(LoserMenuClient.MOD_ID, "textures/gui/title/background/panorama");
	private static final Identifier[] CUSTOM_PANORAMA_FACES = createPanoramaFaceIds();

	private static Identifier[] createPanoramaFaceIds() {
		Identifier[] faces = new Identifier[6];
		for (int i = 0; i < 6; i++) {
			faces[i] = Identifier.of(LoserMenuClient.MOD_ID, "textures/gui/title/background/panorama_" + i + ".png");
		}
		return faces;
	}

	private static volatile @Nullable SceneRenderer customSceneRenderer;
	private static boolean customSceneFailureLogged;

	private static boolean customPanoramaChecked;
	private static @Nullable RotatingCubeMapRenderer customPanoramaRenderer;

	private SceneBackdrop() {
	}

	public static void registerCustomScene(@Nullable SceneRenderer renderer) {
		customSceneRenderer = renderer;
		customSceneFailureLogged = false;
	}

	public static void clearCustomScene() {
		customSceneRenderer = null;
	}

	static @Nullable SceneRenderer getCustomScene() {
		return customSceneRenderer;
	}

	public static boolean hasLiveWorld(@Nullable MinecraftClient client) {
		return client != null && client.world != null;
	}

	public static boolean renderScene(
		DrawContext context,
		@Nullable MinecraftClient client,
		int width,
		int height,
		float delta,
		Runnable vanillaPanoramaFallback
	) {
		SceneRenderer renderer = customSceneRenderer;
		if (renderer != null && client != null) {
			try {
				if (renderer.render(context, client, width, height, delta)) {
					return true;
				}
			} catch (RuntimeException e) {
				if (!customSceneFailureLogged) {
					customSceneFailureLogged = true;
					LoserMenuClient.LOGGER.warn("Custom menu scene renderer failed; falling back to panorama.", e);
				}
			}
		}

		if (hasLiveWorld(client)) {
			return true;
		}

		RotatingCubeMapRenderer customPanorama = resolveCustomPanorama(client);
		if (customPanorama != null) {
			try {
				customPanorama.render(context, width, height, true);
				return true;
			} catch (RuntimeException e) {
				LoserMenuClient.LOGGER.debug("Custom panorama failed to render; falling back to vanilla panorama.", e);
				customPanoramaRenderer = null;
			}
		}

		if (vanillaPanoramaFallback != null) {
			try {
				vanillaPanoramaFallback.run();
				return true;
			} catch (RuntimeException e) {
				LoserMenuClient.LOGGER.debug("Panorama background unavailable; using bright gradient fallback.", e);
			}
		}

		return false;
	}

	private static @Nullable RotatingCubeMapRenderer resolveCustomPanorama(@Nullable MinecraftClient client) {
		if (customPanoramaChecked) {
			return customPanoramaRenderer;
		}
		if (client == null || client.getResourceManager() == null || client.getTextureManager() == null) {
			return null;
		}
		customPanoramaChecked = true;
		try {
			int presentCount = 0;
			for (Identifier face : CUSTOM_PANORAMA_FACES) {
				if (client.getResourceManager().getResource(face).isPresent()) {
					presentCount++;
				}
			}
			if (presentCount == CUSTOM_PANORAMA_FACES.length) {
				RotatingCubeMapRenderer renderer = new RotatingCubeMapRenderer(new CubeMapRenderer(CUSTOM_PANORAMA_BASE));
				renderer.registerTextures(client.getTextureManager());
				customPanoramaRenderer = renderer;
			}
		} catch (RuntimeException e) {
			LoserMenuClient.LOGGER.debug("Failed to probe custom loser-menu panorama.", e);
			customPanoramaRenderer = null;
		}
		return customPanoramaRenderer;
	}
}
