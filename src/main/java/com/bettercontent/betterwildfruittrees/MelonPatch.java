package com.bettercontent.betterwildfruittrees;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A native attached stem reverts to age seven when its fruit is removed. Loose or
 * player-placed melons never create roots. Pumpkin stems aren't in the inventory. */
public final class MelonPatch {
    private MelonPatch() {}

    public static boolean soil(BlockState stem, BlockState below) {
        return stem.is(Blocks.MELON_STEM) || stem.is(Blocks.ATTACHED_MELON_STEM)
            ? below.is(BlockTags.DIRT) : below.is(BlockTags.SAND);
    }

    public static boolean replenish(LevelAccessor level, BlockPos pos, BlockState state, RandomSource random) {
        var fruit = ((StemBlock)state.getBlock()).getFruit();
        int start = random.nextInt(4);
        for (int turn = 0; turn < 4; turn++) {
            var direction = Direction.from2DDataValue((start + turn) % 4);
            var target = pos.relative(direction);
            // The edge stem may be in the final writable column. Generation reads reach
            // farther than writes, so hasChunkAt alone is not a decoration boundary.
            if (level instanceof WorldGenRegion region && (Math.abs((target.getX() >> 4) - region.getCenter().x) > 1
                    || Math.abs((target.getZ() >> 4) - region.getCenter().z) > 1)) continue;
            if (!level.hasChunkAt(target) || !level.isEmptyBlock(target) || !soil(state, level.getBlockState(target.below()))) continue;
            var attached = fruit.getAttachedStem().defaultBlockState().setValue(AttachedStemBlock.FACING, direction);
            if (!level.setBlock(target, fruit.defaultBlockState(), Block.UPDATE_CLIENTS)) return false;
            if (level.getBlockState(pos) == state && level.setBlock(pos, attached, Block.UPDATE_CLIENTS)) return true;
            if (level.getBlockState(target).is(fruit)) level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return false;
        }
        return false;
    }
}
