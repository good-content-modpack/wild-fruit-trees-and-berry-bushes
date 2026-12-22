package com.bettercontent.betterwildfruittrees.mixin;

import com.bettercontent.betterwildfruittrees.ForagePlant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** River saplings use the same tree feature as wild rivers. Keep the timber, not new fruit sites. */
@Mixin(TreeDecorator.Context.class)
public abstract class RiverTreeDecoratorMixin {
    @Shadow public abstract LevelSimulatedReader level();

    @Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
    private void wildFruit$wildVinesOnly(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (ForagePlant.of(state) == ForagePlant.MULBERRY && !(level() instanceof WorldGenRegion)) ci.cancel();
    }
}
