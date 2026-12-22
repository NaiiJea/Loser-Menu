package dev.naiijea.losermenu.mixin;

import dev.naiijea.losermenu.screen.LoserTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
public abstract class MinecraftClientMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Nullable
	private Screen screen;

	@Unique
	private boolean loserMenu$redirecting;

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen loserMenu$replaceTitleScreen(@Nullable Screen nextScreen) {
		if (this.loserMenu$redirecting || nextScreen instanceof LoserTitleScreen) {
			return nextScreen;
		}
		boolean shouldReplaceTitle = nextScreen instanceof TitleScreen;
		boolean shouldReplaceNull = nextScreen == null && this.minecraft.level == null;
		if (!shouldReplaceTitle && !shouldReplaceNull) {
			return nextScreen;
		}

		this.loserMenu$redirecting = true;
		try {
			if (this.screen instanceof LoserTitleScreen) {
				return this.screen;
			}
			return new LoserTitleScreen();
		} finally {
			this.loserMenu$redirecting = false;
		}
	}
}
