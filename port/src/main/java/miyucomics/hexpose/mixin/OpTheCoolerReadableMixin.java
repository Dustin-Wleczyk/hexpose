package miyucomics.hexpose.mixin;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.BooleanIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.common.casting.actions.rw.OpTheCoolerReadable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;

import java.util.List;

@Mixin(OpTheCoolerReadable.class)
abstract class OpTheCoolerReadableMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private void hexpose$readableStack(List<? extends Iota> args, CastingEnvironment env,
                                      CallbackInfoReturnable<List<Iota>> callback) {
        if (args.getFirst() instanceof ItemStackIota stack) {
            boolean readable = HexAPI.instance().findIotaHolder(stack.getItemStack()) != null;
            callback.setReturnValue(List.of(new BooleanIota(readable)));
        }
    }
}
