package dev.forgia.compat.simulated.mixin;

import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.physics.impl.rapier.Rapier3D;
import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevents {@link NullPointerException} inside {@code Rapier3D.setMassPropertiesFrom} when loading
 * or ticking a sub-level whose {@link MassData} has a {@code null} center of mass or inertia tensor.
 */
@Mixin(value = Rapier3D.class, remap = false)
public abstract class Rapier3DMixin {
    @Unique
    private static final Vector3dc FORGIA$ZERO_COM = new Vector3d(0.0, 0.0, 0.0);

    @Unique
    private static final Matrix3dc FORGIA$IDENTITY_INERTIA = new Matrix3d();

    @Redirect(
        method = "setMassPropertiesFrom(JILdev/ryanhcode/sable/api/physics/mass/MassData;)V",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/physics/mass/MassData;getCenterOfMass()Lorg/joml/Vector3dc;"
        )
    )
    private static Vector3dc forgia$nonNullCenterOfMass(MassData massData) {
        Vector3dc com = massData.getCenterOfMass();
        return com != null ? com : FORGIA$ZERO_COM;
    }

    @Redirect(
        method = "setMassPropertiesFrom(JILdev/ryanhcode/sable/api/physics/mass/MassData;)V",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/physics/mass/MassData;getInertiaTensor()Lorg/joml/Matrix3dc;"
        )
    )
    private static Matrix3dc forgia$nonNullInertiaTensor(MassData massData) {
        Matrix3dc inertia = massData.getInertiaTensor();
        return inertia != null ? inertia : FORGIA$IDENTITY_INERTIA;
    }
}
