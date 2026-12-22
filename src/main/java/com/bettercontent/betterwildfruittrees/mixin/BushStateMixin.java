package com.bettercontent.betterwildfruittrees.mixin;

import com.bettercontent.betterwildfruittrees.WildBushes;
import com.bettercontent.betterwildfruittrees.ForagePlant;
import com.bettercontent.betterwildfruittrees.MelonPatch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BushStateMixin {
    @Inject(method = "canSurvive", at = @At("RETURN"), cancellable = true)
    private void wildFruit$wildSoil(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        var state = (BlockState)(Object)this;
        var plant = ForagePlant.of(state);
        if (plant != null && plant.stem() && MelonPatch.soil(state, level.getBlockState(pos.below()))) cir.setReturnValue(true);
    }
    @Inject(method = "isRandomlyTicking", at = @At("RETURN"), cancellable = true)
    private void wildFruit$canRegrow(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        var state = (BlockState)(Object)this;
        var plant = ForagePlant.of(state);
        if (plant != null && plant.regrowing(state)) cir.setReturnValue(true);
    }
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void wildFruit$regrow(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        var state = (BlockState)(Object)this;
        var plant = ForagePlant.of(state);
        if (plant != null && plant.tick(level, pos, state, random)) ci.cancel();
    }
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void wildFruit$pick(Level level, Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        var state = (BlockState)(Object)this;
        var plant = ForagePlant.of(state);
        if (plant == null || player.isSpectator()) return;
        var result = plant.pick(level, hit.getBlockPos(), state);
        if (result != InteractionResult.PASS) cir.setReturnValue(result);
    }
    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("HEAD"), cancellable = true)
    private void wildFruit$fixedShape(BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        BlockState state = (BlockState)(Object)this;
        if (WildBushes.isBush(state))
            cir.setReturnValue(state.getBlock().getShape(WildBushes.mature(state), level, pos, context));
    }
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void wildFruit$bushHardness(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (WildBushes.protectedResource((BlockState)(Object)this, level, pos)) cir.setReturnValue(Math.max(80.0F, cir.getReturnValue()));
    }
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void wildFruit$toolGate(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (WildBushes.restrictPlayer(player) && WildBushes.protectedResource((BlockState)(Object)this, level, pos) && !WildBushes.appropriateAxe(player.getMainHandItem()))
            cir.setReturnValue(0.0F);
    }
}
