package miyucomics.hexpose.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import miyucomics.hexpose.client.inline.InlineItemOpacity;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.OversizedItemRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PictureInPictureRenderer.class)
abstract class InlineOversizedItemMixin {
    @ModifyExpressionValue(method = "blitTexture", at = @At(value = "CONSTANT", args = "intValue=-1"))
    private int hexpose$fadeOversizedItem(int tint, @Local(argsOnly = true) PictureInPictureRenderState picture) {
        if (!(picture instanceof OversizedItemRenderState item)) return tint;
        var opacity = (InlineItemOpacity) (Object) item.guiItemRenderState();
        return opacity.hexpose$getInlineOpacity() == 255 ? tint : opacity.hexpose$premultipliedTint();
    }
}
