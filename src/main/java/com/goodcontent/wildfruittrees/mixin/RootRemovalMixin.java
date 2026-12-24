package com.goodcontent.wildfruittrees.mixin;

import com.goodcontent.wildfruittrees.compat.RootLedger;
import com.ferreusveritas.dynamictrees.block.rooty.RootyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** RootyBlock inherits BlockBehaviour.onRemove in pinned MC/DT; intercept its declaring method. */
@Mixin(BlockBehaviour.class)
public abstract class RootRemovalMixin {
    @Inject(method = "onRemove", at = @At("HEAD"))
    private void wildFruit$forget(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving, CallbackInfo ci) {
        if (state.getBlock() instanceof RootyBlock && !state.is(replacement.getBlock()) && level instanceof ServerLevel server)
            RootLedger.get(server).remove(server, pos);
    }
}
