package dev.naiijea.losermenu.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.jetbrains.annotations.Nullable;

/**
 * Holds the optional custom live/preview world {@link SceneRenderer} hook and
 * live-world presence helper used by {@link LobbySceneController}.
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

	private static volatile @Nullable SceneRenderer customSceneRenderer;

	private SceneBackdrop() {
	}

	public static void registerCustomScene(@Nullable SceneRenderer renderer) {
		customSceneRenderer = renderer;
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
}
