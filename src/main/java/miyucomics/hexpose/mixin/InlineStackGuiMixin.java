package miyucomics.hexpose.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import miyucomics.hexpose.client.inline.InlineItemOpacity;
import miyucomics.hexpose.client.inline.InlineStackRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class InlineStackGuiMixin implements InlineItemOpacity {
    @Unique private int hexpose$inlineOpacity = 255;

    @Override public int hexpose$getInlineOpacity() { return hexpose$inlineOpacity; }
    @Override public void hexpose$setInlineOpacity(int opacity) { hexpose$inlineOpacity = opacity; }

    @WrapOperation(method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addItem(Lnet/minecraft/client/renderer/state/gui/GuiItemRenderState;)V"))
    private void hexpose$copyInlineOpacity(GuiRenderState state, GuiItemRenderState item, Operation<Void> original) {
        if (hexpose$inlineOpacity != 255) {
            ((InlineItemOpacity) (Object) item).hexpose$setInlineOpacity(hexpose$inlineOpacity);
        }
        original.call(state, item);
    }

    @Inject(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("TAIL"))
    private void submitInlineItem(Font font, FormattedCharSequence text, int x, int y, int color,
        boolean shadow, CallbackInfo context) {
        InlineStackRenderer.submit((GuiGraphicsExtractor)(Object)this, font, text, x, y, color);
    }
}
