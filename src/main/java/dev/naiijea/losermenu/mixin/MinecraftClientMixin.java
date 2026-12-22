package dev.naiijea.losermenu.mixin;

import dev.naiijea.losermenu.screen.LoserTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen loserMenu$replaceTitleScreen(Screen screen) {
		if (screen instanceof TitleScreen) {
			return new LoserTitleScreen();
		}
		return screen;
	}
}
