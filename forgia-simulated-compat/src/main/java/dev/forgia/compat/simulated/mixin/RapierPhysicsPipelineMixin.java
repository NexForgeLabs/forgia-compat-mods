package dev.forgia.compat.simulated.mixin;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.server.threading.RegionThreadingHooks;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1. Ensures every body registered in {@link RapierPhysicsPipeline} always receives a non-null center
 *    of mass when {@code subLevel.getMassTracker().getCenterOfMass()} is temporarily {@code null}.
 * 2. Defers all Rapier JNI write operations invoked from Forgia's native region worker threads into a
 *    lock-free command queue drained on the server thread before {@code prePhysicsTicks()} /
 *    {@code physicsTick()}, eliminating native Rapier lock deadlocks when airship block entities tick
 *    asynchronously on region workers concurrently with {@code Rapier3D.step()}.
 */
@Mixin(value = RapierPhysicsPipeline.class, remap = false)
public abstract class RapierPhysicsPipelineMixin {
    @Unique
    private final Queue<Runnable> forgia$deferredRapierOps = new ConcurrentLinkedQueue<>();

    @Shadow
    public abstract void handleBlockChange(SectionPos sectionPos, LevelChunkSection section, int x, int y, int z, BlockState oldState, BlockState newState);

    @Shadow
    public abstract void handleChunkSectionAddition(LevelChunkSection section, int x, int y, int z, boolean isSubLevel);

    @Shadow
    public abstract void handleChunkSectionRemoval(int x, int y, int z);

    @Shadow
    public abstract void onStatsChanged(ServerSubLevel subLevel);

    @Shadow
    public abstract void wakeUp(PhysicsPipelineBody body);

    @Shadow
    public abstract void applyImpulse(PhysicsPipelineBody body, Vector3dc force, Vector3dc relativePos);

    @Shadow
    public abstract void applyLinearAndAngularImpulse(PhysicsPipelineBody body, Vector3dc linear, Vector3dc angular, boolean wakeUp);

    @Shadow
    public abstract void addLinearAndAngularVelocity(PhysicsPipelineBody body, Vector3dc linear, Vector3dc angular);

    @Shadow
    public abstract void teleport(PhysicsPipelineBody body, Vector3dc position, Quaterniondc orientation);

    @Unique
    private void forgia$drainDeferredOps() {
        Runnable op;
        while ((op = this.forgia$deferredRapierOps.poll()) != null) {
            try {
                op.run();
            } catch (Throwable ignored) {
                // Target body or chunk section may have been removed or unloaded between
                // worker-thread enqueue and server-thread drain (e.g. contraption disassembly).
            }
        }
    }

    @Inject(method = "prePhysicsTicks()V", at = @At("HEAD"))
    private void forgia$drainBeforePrePhysicsTicks(CallbackInfo ci) {
        this.forgia$drainDeferredOps();
    }

    @Inject(method = "physicsTick(D)V", at = @At("HEAD"))
    private void forgia$drainBeforePhysicsTick(double dt, CallbackInfo ci) {
        this.forgia$drainDeferredOps();
    }

    @Inject(method = "dispose()V", at = @At("HEAD"))
    private void forgia$clearDeferredOnDispose(CallbackInfo ci) {
        this.forgia$deferredRapierOps.clear();
    }

    @Inject(
        method = "handleBlockChange(Lnet/minecraft/core/SectionPos;Lnet/minecraft/world/level/chunk/LevelChunkSection;IIILnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferHandleBlockChange(
            SectionPos sectionPos,
            LevelChunkSection section,
            int x,
            int y,
            int z,
            BlockState oldState,
            BlockState newState,
            CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            final SectionPos posCopy = sectionPos;
            this.forgia$deferredRapierOps.add(() -> this.handleBlockChange(posCopy, section, x, y, z, oldState, newState));
            ci.cancel();
        }
    }

    @Inject(
        method = "handleChunkSectionAddition(Lnet/minecraft/world/level/chunk/LevelChunkSection;IIIZ)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferChunkSectionAddition(
            LevelChunkSection section,
            int x,
            int y,
            int z,
            boolean isSubLevel,
            CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            this.forgia$deferredRapierOps.add(() -> this.handleChunkSectionAddition(section, x, y, z, isSubLevel));
            ci.cancel();
        }
    }

    @Inject(
        method = "handleChunkSectionRemoval(III)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferChunkSectionRemoval(int x, int y, int z, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            this.forgia$deferredRapierOps.add(() -> this.handleChunkSectionRemoval(x, y, z));
            ci.cancel();
        }
    }

    @Inject(
        method = "onStatsChanged(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferOnStatsChanged(ServerSubLevel subLevel, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            this.forgia$deferredRapierOps.add(() -> {
                if (!subLevel.isRemoved()) {
                    this.onStatsChanged(subLevel);
                }
            });
            ci.cancel();
        }
    }

    @Inject(
        method = "wakeUp(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferWakeUp(PhysicsPipelineBody body, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            this.forgia$deferredRapierOps.add(() -> {
                if (!body.isRemoved()) {
                    this.wakeUp(body);
                }
            });
            ci.cancel();
        }
    }

    @Inject(
        method = "applyImpulse(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferApplyImpulse(PhysicsPipelineBody body, Vector3dc force, Vector3dc relativePos, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            final Vector3d fCopy = new Vector3d(force);
            final Vector3d pCopy = new Vector3d(relativePos);
            this.forgia$deferredRapierOps.add(() -> {
                if (!body.isRemoved()) {
                    this.applyImpulse(body, fCopy, pCopy);
                }
            });
            ci.cancel();
        }
    }

    @Inject(
        method = "applyLinearAndAngularImpulse(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;Z)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferApplyLinearAndAngularImpulse(PhysicsPipelineBody body, Vector3dc linear, Vector3dc angular, boolean wakeUp, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            final Vector3d lCopy = new Vector3d(linear);
            final Vector3d aCopy = new Vector3d(angular);
            this.forgia$deferredRapierOps.add(() -> {
                if (!body.isRemoved()) {
                    this.applyLinearAndAngularImpulse(body, lCopy, aCopy, wakeUp);
                }
            });
            ci.cancel();
        }
    }

    @Inject(
        method = "addLinearAndAngularVelocity(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferAddVelocity(PhysicsPipelineBody body, Vector3dc linear, Vector3dc angular, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            final Vector3d lCopy = new Vector3d(linear);
            final Vector3d aCopy = new Vector3d(angular);
            this.forgia$deferredRapierOps.add(() -> {
                if (!body.isRemoved()) {
                    this.addLinearAndAngularVelocity(body, lCopy, aCopy);
                }
            });
            ci.cancel();
        }
    }

    @Inject(
        method = "teleport(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Lorg/joml/Vector3dc;Lorg/joml/Quaterniondc;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void forgia$deferTeleport(PhysicsPipelineBody body, Vector3dc position, Quaterniondc orientation, CallbackInfo ci) {
        if (RegionThreadingHooks.isNativeRegionWorkerThread()) {
            final Vector3d posCopy = new Vector3d(position);
            final Quaterniond oriCopy = new Quaterniond(orientation);
            this.forgia$deferredRapierOps.add(() -> {
                if (!body.isRemoved()) {
                    this.teleport(body, posCopy, oriCopy);
                }
            });
            ci.cancel();
        }
    }

    @Redirect(
        method = "add(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/companion/math/Pose3dc;)V",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/physics/mass/MassData;getCenterOfMass()Lorg/joml/Vector3dc;"
        )
    )
    private Vector3dc forgia$nonNullAddCenterOfMass(MassData massData, ServerSubLevel subLevel, Pose3dc pose) {
        Vector3dc com = massData.getCenterOfMass();
        return com != null ? com : subLevel.logicalPose().rotationPoint();
    }

    @Redirect(
        method = "onStatsChanged(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;)V",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/physics/mass/MassData;getCenterOfMass()Lorg/joml/Vector3dc;"
        )
    )
    private Vector3dc forgia$nonNullStatsCenterOfMass(MassData massData, ServerSubLevel subLevel) {
        Vector3dc com = massData.getCenterOfMass();
        return com != null ? com : subLevel.logicalPose().rotationPoint();
    }
}
