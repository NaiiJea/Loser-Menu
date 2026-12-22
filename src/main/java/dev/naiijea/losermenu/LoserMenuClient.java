package dev.naiijea.losermenu;

import dev.naiijea.losermenu.screen.LobbySceneController;
import dev.naiijea.losermenu.screen.SdfRenderer;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoserMenuClient implements ClientModInitializer {
	public static final String MOD_ID = "loser-menu";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		SdfRenderer.init();
		LobbySceneController.onClientInit();
		LOGGER.info("Loser Menu initialized.");
	}
}
