package dev.forgia.compat.simulated.mixin;

import dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.server.threading.RegionThreadingHooks;
import net.neoforged.neoforge.server.threading.region.RegionWorkerChunkUnavailableException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures {@link SwivelBearingBlockEntity#assemble()} and {@link SwivelBearingBlockEntity#disassemble()}
 * hand off to the server thread before mutating any state when triggered from a region worker.
 */
@Mixin(value = SwivelBearingBlockEntity.class, remap = false)
public abstract class SwivelBearingBlockEntityMixin {
    @Inject(method = {"assemble()V", "disassemble()V"}, at = @At("HEAD"))
    private void forgia$handOffAssemblyToServerThread(CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            SwivelBearingBlockEntity self = (SwivelBearingBlockEntity) (Object) this;
            throw RegionWorkerChunkUnavailableException.forChunkFuture(
                self.getBlockPos().getX() >> 4,
                self.getBlockPos().getZ() >> 4,
                ChunkStatus.FULL
            );
        }
    }
}
