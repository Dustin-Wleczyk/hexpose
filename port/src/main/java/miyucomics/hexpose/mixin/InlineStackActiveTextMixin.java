package miyucomics.hexpose.mixin;

import miyucomics.hexpose.client.inline.InlineStackRenderer;
import miyucomics.hexpose.text.InlineStackText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor$RenderingTextCollector")
abstract class InlineStackActiveTextMixin {
    @Shadow @Final private GuiGraphicsExtractor this$0;

    @Inject(method = "accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V", at = @At("TAIL"))
    private void submitInlineItems(TextAlignment alignment, int x, int y, ActiveTextCollector.Parameters parameters,
                                   FormattedCharSequence text, CallbackInfo callback) {
        int color = ARGB.white(parameters.opacity());
        if (ARGB.alpha(color) == 0 || text.accept((index, style, codepoint) -> InlineStackText.item(codepoint, style) == null)) return;

        var font = Minecraft.getInstance().font;
        var pose = this$0.pose();
        var clip = parameters.scissor();
        pose.pushMatrix();
        try {
            if (clip != null) {
                pose.identity();
                this$0.enableScissor(clip.left(), clip.top(), clip.right(), clip.bottom());
            }
            try {
                pose.set(parameters.pose());
                InlineStackRenderer.submit(this$0, font, text, alignment.calculateLeft(x, font, text), y, color);
            } finally {
                if (clip != null) this$0.disableScissor();
            }
        } finally {
            pose.popMatrix();
        }
    }
}
