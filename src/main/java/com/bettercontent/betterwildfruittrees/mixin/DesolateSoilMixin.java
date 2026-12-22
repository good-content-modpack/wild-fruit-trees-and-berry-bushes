package com.bettercontent.betterwildfruittrees.mixin;

import com.bettercontent.betterwildfruittrees.ForagePlant;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Both soil procedures can spawn new grimberry sites. Preserve the other soil rolls and
 * leave the native desolate_lichen_feature and existing lichen's own regrowth alone. */
@Pseudo
@Mixin(targets = {
    "net.sombrius.thedeepvoid.procedures.DesolateSoilBoneMealedProcedure",
    "net.sombrius.thedeepvoid.procedures.DesolateSoilActiveOnTickUpdateProcedure"
})
public abstract class DesolateSoilMixin {
    @Redirect(method = "execute", remap = false, at = @At(value = "INVOKE", remap = true,
        target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private static boolean wildFruit$skipLichen(LevelAccessor level, BlockPos pos, BlockState state, int flags) {
        var plant = ForagePlant.of(state);
        return plant != ForagePlant.LICHEN && plant != ForagePlant.GRIMBERRY && level.setBlock(pos, state, flags);
    }
}
