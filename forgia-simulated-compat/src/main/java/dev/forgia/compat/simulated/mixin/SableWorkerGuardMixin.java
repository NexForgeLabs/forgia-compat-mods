package dev.forgia.compat.simulated.mixin;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.server.threading.RegionThreadingHooks;
import net.neoforged.neoforge.server.threading.region.RegionWorkerChunkUnavailableException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forces Sable sub-level creation, assembly, and removal to hand off cleanly to the server thread
 * at method entry instead of aborting mid-assembly on a region worker when creating plot chunks.
 */
@Mixin(value = {ServerSubLevelContainer.class, SubLevelAssemblyHelper.class}, remap = false)
public abstract class SableWorkerGuardMixin {
    @Inject(
        method = "createSubLevel(IILdev/ryanhcode/sable/companion/math/Pose3d;Ljava/util/UUID;)Ldev/ryanhcode/sable/sublevel/SubLevel;",
        at = @At("HEAD"),
        require = 0
    )
    private void forgia$guardCreateSubLevelOnWorker(
        int plotX, int plotZ, Pose3d pose, UUID id, CallbackInfoReturnable<SubLevel> cir
    ) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            throw RegionWorkerChunkUnavailableException.forChunkFuture(plotX, plotZ, ChunkStatus.FULL);
        }
    }

    @Inject(
        method = "removeSubLevel(IILdev/ryanhcode/sable/sublevel/storage/SubLevelRemovalReason;)V",
        at = @At("HEAD"),
        require = 0
    )
    private void forgia$guardRemoveSubLevelOnWorker(
        int plotX, int plotZ, SubLevelRemovalReason reason, CallbackInfo ci
    ) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            throw RegionWorkerChunkUnavailableException.forChunkFuture(plotX, plotZ, ChunkStatus.FULL);
        }
    }

    @Inject(
        method = "assembleBlocks(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/lang/Iterable;Ldev/ryanhcode/sable/companion/math/BoundingBox3ic;)Ldev/ryanhcode/sable/sublevel/ServerSubLevel;",
        at = @At("HEAD"),
        require = 0
    )
    private static void forgia$guardAssembleBlocksOnWorker(
        ServerLevel level,
        BlockPos origin,
        Iterable<BlockPos> blocks,
        BoundingBox3ic bounds,
        CallbackInfoReturnable<ServerSubLevel> cir
    ) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            throw RegionWorkerChunkUnavailableException.forChunkFuture(origin.getX() >> 4, origin.getZ() >> 4, ChunkStatus.FULL);
        }
    }
}
