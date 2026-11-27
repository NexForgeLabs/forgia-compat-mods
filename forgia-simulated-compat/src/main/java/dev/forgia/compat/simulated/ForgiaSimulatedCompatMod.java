package dev.forgia.compat.simulated;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.server.threading.api.RegionAdapterApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ForgiaSimulatedCompatMod.MOD_ID)
public final class ForgiaSimulatedCompatMod {
    public static final String MOD_ID = "forgia_simulated_compat";
    private static final Logger LOGGER = LoggerFactory.getLogger("ForgiaSimulatedCompat");

    public ForgiaSimulatedCompatMod() {
        RegionAdapterApi.registerServerThreadChunkPredicate(ForgiaSimulatedCompatMod::isSablePlotChunk);
        LOGGER.info("[ForgiaSimulatedCompat] Registered Sable sub-level chunk fence predicate + Rapier worker safety guard");
    }

    /**
     * Pins Sable sub-level plot chunks to the server thread so each airship's Create kinetic network,
     * redstone links, LevelTicks scheduling, and Rapier physics state remain strictly consistent and
     * race-free while overworld terrain/factories continue running in parallel across region workers.
     */
    private static boolean isSablePlotChunk(ServerLevel level, int chunkX, int chunkZ) {
        if (level instanceof SubLevelContainerHolder holder) {
            final SubLevelContainer container = holder.sable$getPlotContainer();
            return container != null && container.inBounds(chunkX, chunkZ);
        }
        return false;
    }
}
