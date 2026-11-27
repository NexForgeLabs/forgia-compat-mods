package dev.forgia.compat.simulated.mixin;

import dev.simulated_team.simulated.content.blocks.nameplate.NameplateBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards {@link NameplateBlockEntity} against null neighbor block entities and premature Sable
 * plot-holder block-update notifications during structure placement.
 */
@Mixin(value = NameplateBlockEntity.class, remap = false)
public abstract class NameplateBlockEntityMixin {
    @Inject(
        method = "transferData(Ldev/simulated_team/simulated/content/blocks/nameplate/NameplateBlockEntity;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$guardNullTransferTarget(NameplateBlockEntity namePlate, CallbackInfo ci) {
        if (namePlate == null) {
            ci.cancel();
        }
    }

    @Redirect(
        method = "updateNameplates",
        at = @At(
            value = "INVOKE",
            target = "Ldev/simulated_team/simulated/content/blocks/nameplate/NameplateBlockEntity;notifyUpdate()V"
        ),
        require = 0
    )
    private void forgia$safeNotifyUpdate(NameplateBlockEntity instance) {
        try {
            instance.notifyUpdate();
        } catch (UnsupportedOperationException e) {
            if (!forgia$isNonexistentPlotError(e)) {
                throw e;
            }
        }
    }

    @Redirect(
        method = "transferData",
        at = @At(
            value = "INVOKE",
            target = "Ldev/simulated_team/simulated/content/blocks/nameplate/NameplateBlockEntity;sendData()V"
        ),
        require = 0
    )
    private void forgia$safeSendData(NameplateBlockEntity instance) {
        try {
            instance.sendData();
        } catch (UnsupportedOperationException e) {
            if (!forgia$isNonexistentPlotError(e)) {
                throw e;
            }
        }
    }

    @Unique
    private static boolean forgia$isNonexistentPlotError(UnsupportedOperationException e) {
        String message = e.getMessage();
        return message != null && message.contains("nonexistent plot holder");
    }
}
