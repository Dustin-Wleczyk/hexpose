package miyucomics.hexpose.client.inline;

/** Carries per-submission text opacity without modifying the shared rendered item texture. */
public interface InlineItemOpacity {
    int hexpose$getInlineOpacity();
    void hexpose$setInlineOpacity(int opacity);

    default int hexpose$premultipliedTint() {
        // The native atlas blit uses a premultiplied alpha blend, so RGB fades with alpha.
        return hexpose$getInlineOpacity() * 0x01010101;
    }
}
