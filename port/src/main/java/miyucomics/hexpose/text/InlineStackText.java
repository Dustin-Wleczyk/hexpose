package miyucomics.hexpose.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/** Vanilla-serializable text with a fixed-width client item position and the original item hover. */
public final class InlineStackText {
    private static final char MARKER = '\u2002';
    private static final FontDescription FONT =
        new FontDescription.Resource(Identifier.fromNamespaceAndPath("hexpose", "inline_stack"));

    private InlineStackText() {}

    public static Component display(ItemStack stack) {
        if (stack.isEmpty()) return Component.translatable("hexpose.item_stack.null").withStyle(ChatFormatting.GRAY);
        var item = ItemStackTemplate.fromNonEmptyStack(stack);
        return stack.getHoverName().copy().append(" (")
            .append(Component.literal(Integer.toString(stack.getCount())).withStyle(stack.getRarity().color()))
            .append("): ").append(Component.literal(String.valueOf(MARKER)).withStyle(
                style -> style.withFont(FONT).withHoverEvent(new HoverEvent.ShowItem(item))));
    }

    public static ItemStackTemplate item(int codepoint, Style style) {
        return codepoint == MARKER && FONT.equals(style.getFont()) && style.getHoverEvent() instanceof HoverEvent.ShowItem event
            ? event.item() : null;
    }
}
