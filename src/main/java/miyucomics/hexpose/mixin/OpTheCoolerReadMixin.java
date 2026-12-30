package miyucomics.hexpose.mixin;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.common.casting.actions.rw.OpTheCoolerRead;
import at.petrak.hexcasting.common.items.storage.ItemFocus;
import miyucomics.hexpose.iotas.LegacyHexposeIotas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;

import java.util.List;

@Mixin(OpTheCoolerRead.class)
abstract class OpTheCoolerReadMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private void hexpose$readStack(List<? extends Iota> args, CastingEnvironment env, CallbackInfoReturnable<List<Iota>> cir) {
        if (args.getFirst() instanceof ItemStackIota stack) {
            var holder = HexAPI.instance().findIotaHolder(stack.getItemStack());
            if (holder != null) {
                var iota = holder.readIota();
                if (iota == null && stack.getItemStack().getItem() instanceof ItemFocus) {
                    iota = LegacyHexposeIotas.readFocus(stack.getItemStack());
                }
                cir.setReturnValue(List.of(iota != null ? iota : new NullIota()));
            }
        }
    }
}
