package miyucomics.hexpose.mixin;

import miyucomics.hexpose.text.InlineStackText;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;

@Mixin(ItemStackIota.class)
abstract class ItemStackIotaMixin {
    @Shadow public abstract ItemStack getItemStack();

    @Inject(method = "display", at = @At("HEAD"), cancellable = true)
    private void displayNativeItem(CallbackInfoReturnable<Component> result) {
        result.setReturnValue(InlineStackText.display(getItemStack()));
    }
}
