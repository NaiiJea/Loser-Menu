package dev.naiijea.losermenu.mixin;

import dev.naiijea.losermenu.LoserMenuClient;
import dev.naiijea.losermenu.screen.LoserTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.world.ClientWorld;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@Shadow
	@Nullable
	public ClientWorld world;

	@Shadow
	private boolean disconnecting;

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen loserMenu$replaceTitleScreen(@Nullable Screen screen) {
		if (screen instanceof TitleScreen && !(screen instanceof LoserTitleScreen)) {
			LoserMenuClient.LOGGER.info(
				"[LoserMenu] Intercepted TitleScreen ({}) in MinecraftClient#setScreen -> redirecting to LoserTitleScreen",
				screen.getClass().getName()
			);
			return new LoserTitleScreen();
		}
		if (screen == null && this.world == null && !this.disconnecting) {
			LoserMenuClient.LOGGER.info(
				"[LoserMenu] Intercepted null screen (world == null) in MinecraftClient#setScreen -> redirecting to LoserTitleScreen"
			);
			return new LoserTitleScreen();
		}
		return screen;
	}
}
