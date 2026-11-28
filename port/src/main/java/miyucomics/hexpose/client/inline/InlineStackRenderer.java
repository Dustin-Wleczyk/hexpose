package miyucomics.hexpose.client.inline;

import miyucomics.hexpose.text.InlineStackText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;

public final class InlineStackRenderer {
    private InlineStackRenderer() {}

    public static void submit(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text,
        int x, int y, int color) {
        int opacity = color >>> 24;
        if (opacity == 0 || text.accept((index, style, codepoint) ->
            InlineStackText.item(codepoint, style) == null)) return;
        var itemOpacity = (InlineItemOpacity) (Object) graphics;
        float[] advance = {0};
        text.accept((index, style, codepoint) -> {
            var item = InlineStackText.item(codepoint, style);
            if (item != null) {
                var pose = graphics.pose();
                pose.pushMatrix();
                int previousOpacity = itemOpacity.hexpose$getInlineOpacity();
                try {
                    pose.translate(x + Math.round(advance[0]), y);
                    pose.scale(0.5f);
                    itemOpacity.hexpose$setInlineOpacity(opacity);
                    graphics.item(item.create(), 0, 0);
                } finally {
                    itemOpacity.hexpose$setInlineOpacity(previousOpacity);
                    pose.popMatrix();
                }
            }
            advance[0] += font.getSplitter().stringWidth(sink -> sink.accept(index, style, codepoint));
            return true;
        });
    }
}
