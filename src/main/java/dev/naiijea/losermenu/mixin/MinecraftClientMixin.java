package dev.naiijea.losermenu.mixin;

import dev.naiijea.losermenu.screen.LoserTitleScreen;
//? if >=26.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
*///?} else {
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.world.ClientWorld;
//?}
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

//? if >=26.1 {
/*@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
	@Shadow
	@Nullable
	public ClientLevel level;

	@Shadow
	private boolean disconnecting;

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen loserMenu$replaceTitleScreen(@Nullable Screen screen) {
		if (screen instanceof TitleScreen && !(screen instanceof LoserTitleScreen)) {
			return new LoserTitleScreen();
		}
		if (screen == null && this.level == null && !this.disconnecting) {
			return new LoserTitleScreen();
		}
		return screen;
	}
}
*///?} else {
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
			return new LoserTitleScreen();
		}
		if (screen == null && this.world == null && !this.disconnecting) {
			return new LoserTitleScreen();
		}
		return screen;
	}
}
//?}
