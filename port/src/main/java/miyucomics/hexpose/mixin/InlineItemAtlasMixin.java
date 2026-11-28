package miyucomics.hexpose.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import miyucomics.hexpose.client.inline.InlineItemOpacity;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiRenderer.class)
abstract class InlineItemAtlasMixin {
    @ModifyExpressionValue(method = "submitBlitFromItemAtlas", at = @At(value = "CONSTANT", args = "intValue=-1"))
    private int hexpose$fadeAtlasItem(int tint, @Local(argsOnly = true) GuiItemRenderState item) {
        var opacity = (InlineItemOpacity) (Object) item;
        return opacity.hexpose$getInlineOpacity() == 255 ? tint : opacity.hexpose$premultipliedTint();
    }
}
