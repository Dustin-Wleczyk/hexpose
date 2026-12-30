package miyucomics.hexpose.mixin;

import miyucomics.hexpose.client.inline.InlineItemOpacity;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
abstract class InlineItemRenderStateMixin implements InlineItemOpacity {
    @Unique private int hexpose$inlineOpacity = 255;

    @Override public int hexpose$getInlineOpacity() { return hexpose$inlineOpacity; }
    @Override public void hexpose$setInlineOpacity(int opacity) { hexpose$inlineOpacity = opacity; }
}
