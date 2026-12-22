package dev.naiijea.losermenu.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.naiijea.losermenu.LoserMenuClient;
import net.minecraft.client.font.GlyphAtlasTexture;
import net.minecraft.client.font.TextRenderLayerSet;
import net.minecraft.client.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Switches glyph atlas sampling to bilinear filtering ({@link FilterMode#LINEAR})
 * exclusively for {@code loser-menu:} fonts so oversampled TTF glyphs downscale smoothly.
 */
@Mixin(GlyphAtlasTexture.class)
public abstract class GlyphAtlasTextureMixin extends AbstractTexture {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void loserMenu$enableLinearSampling(
		Supplier<String> name,
		TextRenderLayerSet textRenderLayers,
		boolean hasColor,
		CallbackInfo ci
	) {
		String atlasName = name != null ? name.get() : null;
		if (atlasName != null && atlasName.startsWith(LoserMenuClient.MOD_ID + ":")) {
			this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
		}
	}
}
