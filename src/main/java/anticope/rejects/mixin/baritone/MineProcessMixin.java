package anticope.rejects.mixin.baritone;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;
import anticope.rejects.modules.OreSim;
import baritone.api.utils.BlockOptionalMetaLookup;
import baritone.pathing.movement.CalculationContext;
import baritone.process.MineProcess;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(MineProcess.class)
public class MineProcessMixin {
    
    @Shadow(remap = false)
    private List<BlockPos> knownOreLocations;

    @Inject(method = "rescan", at = @At("HEAD"), cancellable = true, remap = false)
    private void onRescan(List<BlockPos> already, CalculationContext context, CallbackInfo ci) {
        OreSim oreSim = Modules.get().get(OreSim.class);
        if (oreSim == null || !oreSim.baritone())
            return;
        knownOreLocations = oreSim.oreGoals;
        ci.cancel();
    }

    @ModifyVariable(method = "prune", at = @At("HEAD"), argsOnly = true, remap = false)
    private static BlockOptionalMetaLookup onPrune(BlockOptionalMetaLookup filter) {
        OreSim oreSim = Modules.get().get(OreSim.class);
        if (oreSim == null || !oreSim.baritone())
            return filter;
        return new OreSimLookup();
    }

    private static class OreSimLookup extends BlockOptionalMetaLookup {
        private OreSimLookup() {
            super(new Block[0]);
        }

        @Override
        public boolean has(BlockState state) {
            return !state.isAir();
        }
    }
}
