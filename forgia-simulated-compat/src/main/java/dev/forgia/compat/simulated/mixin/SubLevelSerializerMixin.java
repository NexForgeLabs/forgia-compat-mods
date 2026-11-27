package dev.forgia.compat.simulated.mixin;

import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import java.util.List;
import java.util.UUID;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevents {@link SubLevelSerializer#serialize} from throwing {@link NullPointerException} when a
 * sub-level's {@link MassTracker#getCenterOfMass()} is {@code null} during world save/shutdown.
 */
@Mixin(value = SubLevelSerializer.class, remap = false)
public abstract class SubLevelSerializerMixin {
    @Redirect(
        method = "serialize(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ljava/util/List;)Lnet/minecraft/nbt/CompoundTag;",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/physics/mass/MassTracker;getCenterOfMass()Lorg/joml/Vector3dc;"
        )
    )
    private static Vector3dc forgia$nonNullCenterOfMass(MassTracker tracker, ServerSubLevel subLevel, List<UUID> passengers) {
        Vector3dc com = tracker.getCenterOfMass();
        return com != null ? com : subLevel.logicalPose().rotationPoint();
    }
}
