package com.bettercontent.betterwildfruittrees.gametest;

import com.bettercontent.betterwildfruittrees.*;
import com.ferreusveritas.dynamictrees.systems.fruit.Fruit;
import com.ferreusveritas.dynamictrees.tree.species.Species;
import net.minecraftforge.fml.ModList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.Optional;

/** Additional checks in the paired-removal and bounded-field fixtures. */
final class ForageGameChecks {
    private static final LegacyRandomSource GROW = new LegacyRandomSource(1) {
        @Override public double nextDouble() { return 0; }
    };
    private static Block block(String id) {
        var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (block == null || block == Blocks.AIR) throw new AssertionError("Missing fixture block " + id);
        return block;
    }
    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }
    static void picking(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        var level = h.getLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var lemon = level.getBlockState(pos);
        lemon.use(level, player, InteractionHand.MAIN_HAND, hit(pos));
        grow(h, pos, 2);
        h.assertTrue(level.getBlockState(pos) == lemon && level.getBlockState(pos.above()).is(lemon.getBlock()), "Lemon failed to refill");
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos.below(), Blocks.SAND.defaultBlockState(), 2);
        var pineapple = WildBushes.mature(block("fruitsdelight:pineapple").defaultBlockState());
        level.setBlock(pos, pineapple, 2);
        pickTwice(h, player, pos, pineapple, 2);
        automatedPineapple(h, pos, pineapple);
        level.setBlock(pos.below(), Blocks.END_STONE.defaultBlockState(), 2);
        var chorus = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5);
        level.setBlock(pos, chorus, 2);
        pickTwice(h, player, pos, chorus, 1);
        level.setBlock(pos.above(), Blocks.STONE.defaultBlockState(), 2);
        for (var vine : new Block[]{Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT}) {
            if (vine == Blocks.CAVE_VINES_PLANT) level.setBlock(pos.below(), Blocks.CAVE_VINES.defaultBlockState(), 2);
            var glow = vine.defaultBlockState().setValue(BlockStateProperties.BERRIES, true);
            level.setBlock(pos, glow, 2);
            pickTwice(h, player, pos, glow, 1);
            clearVine(h, player, pos, glow);
        }
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
        optionalProviders(h, player, pos);
        for (String fruit : new String[]{"minecraft:melon", "fruitsdelight:hamimelon"}) {
            var melon = (StemGrownBlock)block(fruit);
            var ground = melon == Blocks.MELON ? Blocks.GRASS_BLOCK : Blocks.SAND;
            for (var square : BlockPos.betweenClosed(pos.offset(-1,0,-1), pos.offset(1,0,1))) {
                level.setBlock(square.below(), ground.defaultBlockState(), 2);
                level.setBlock(square, Blocks.AIR.defaultBlockState(), 2);
            }
            var stem = melon.getStem().defaultBlockState().setValue(StemBlock.AGE, 7);
            level.setBlock(pos, stem, 2);
            for (int i = 0; i < 2; i++) {
                grow(h, pos, 1);
                var attached = level.getBlockState(pos);
                h.assertTrue(attached.is(melon.getAttachedStem()) && attached.canSurvive(level,pos), "Missing attached stem " + fruit);
                var product = pos.relative(attached.getValue(AttachedStemBlock.FACING));
                h.assertTrue(level.getBlockState(product).is(melon) && !WildBushes.protectedResource(level.getBlockState(product), level, product), "Fruit gated " + fruit);
                h.assertTrue(!player.gameMode.destroyBlock(pos) && player.gameMode.destroyBlock(product), "Stem/fruit mining boundary " + fruit);
                h.assertTrue(level.getBlockState(pos) == stem, "Detached stem did not survive " + fruit);
            }
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState(), 2);
        var machine = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        for (String id : new String[]{"minecraft:melon_seeds", "minecraft:glow_berries", "minecraft:chorus_flower",
                "fruitsdelight:hamimelon_seeds", "fruitsdelight:pineapple_sapling", "fruitsdelight:lemon_seeds"}) {
            var item = (BlockItem)ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            machine.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            var context = new UseOnContext(machine, InteractionHand.MAIN_HAND, hit(pos.below()));
            h.assertTrue(item.place(new BlockPlaceContext(context)) == net.minecraft.world.InteractionResult.FAIL
                && level.isEmptyBlock(pos), "Machine planted " + id);
        }
        h.assertTrue(!WildBushes.fixedPlant(Blocks.PUMPKIN_STEM.defaultBlockState()), "Pumpkin included");
    }
    /** Fruits Delight and its embedded L2 API are runtime dependencies only. */
    private static void automatedPineapple(GameTestHelper h, BlockPos pos, BlockState ripe) {
        var level = h.getLevel();
        try {
            var harvest = ripe.getBlock().getClass().getMethod("getHarvestResult", net.minecraft.world.level.Level.class,
                BlockState.class, BlockPos.class).invoke(ripe.getBlock(), level, ripe, pos);
            var drops = (java.util.List<?>)harvest.getClass().getMethod("drops").invoke(harvest);
            h.assertTrue(drops.size() == 1 && drops.get(0) instanceof ItemStack stack && stack.getCount() == 1
                && stack.is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("fruitsdelight:pineapple"))), "Wrong L2 harvest");
            harvest.getClass().getMethod("updateState", net.minecraft.world.level.Level.class, BlockPos.class)
                .invoke(harvest, level, pos);
        } catch (ReflectiveOperationException error) { throw new AssertionError("Pineapple harvest API drift", error); }
        h.assertTrue(level.getBlockState(pos) == ForagePlant.pineappleReset(ripe), "L2 removed the rosette");
        grow(h, pos, 2);
        h.assertTrue(level.getBlockState(pos) == ripe, "L2 harvest prevented regrowth");
    }
    private static void optionalProviders(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        var level = h.getLevel();
        var mods = ModList.get();
        if (mods.isLoaded("dtaether")) {
            for (boolean golden : new boolean[]{false, true}) {
                String id = golden ? WildFruitPolicy.GOLDEN_OAK : WildFruitPolicy.CRYSTAL;
                var tree = Species.REGISTRY.get(new ResourceLocation(id));
                h.assertTrue(tree.isValid() && !tree.shouldDropSeeds() && !tree.isTransformable(), "Portable tree " + id);
                var fruit = Fruit.REGISTRY.get(new ResourceLocation(golden ? "dtaether:golden_apple" : "dtaether:white_apple"));
                var ripe = fruit.getBlock().defaultBlockState().setValue(fruit.getAgeProperty(), fruit.getMaxAge());
                level.setBlock(pos, ripe, 2);
                var drops = Block.getDrops(ripe, level, pos, null);
                h.assertTrue(tree.getSignalEnergy() == 20F, "Unexpected Aether tree energy " + id);
                h.assertTrue(drops.size() == 1 && drops.get(0).is(fruit.getItemStack().getItem())
                    && drops.get(0).getCount() == (golden ? 1 : 8), "Incorrect Aether harvest " + id);
                System.out.println("Forage native tree harvest passed: " + id);
            }
        }
        record Site(String id, String floor, Block ceiling, int stages) {}
        for (var site : new Site[]{
                new Site("goety:firethorn", "minecraft:grass_block", Blocks.AIR, 2),
                new Site("hexerei:belladonna_plant", "minecraft:grass_block", Blocks.AIR, 3),
                new Site("farmersrespite:coffee_stem", "minecraft:basalt", Blocks.AIR, 2),
                new Site("aether:berry_bush", "aether:aether_grass_block", Blocks.AIR, 1),
                new Site("the_deep_void:blossoming_desolate_lichen", "the_deep_void:desolate_soil", Blocks.AIR, 1),
                new Site("twilightforest:torchberry_plant", "minecraft:air", Blocks.DIRT, 1),
                new Site("upgrade_aquatic:mulberry_vine", "minecraft:air", Blocks.OAK_LOG, 3)}) {
            if (!mods.isLoaded(new ResourceLocation(site.id()).getNamespace())) continue;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(pos.below(), site.floor().equals("minecraft:air") ? Blocks.AIR.defaultBlockState() : block(site.floor()).defaultBlockState(), 2);
            level.setBlock(pos.above(), site.ceiling().defaultBlockState(), 2);
            var ripe = WildBushes.mature(block(site.id()).defaultBlockState());
            if (ForagePlant.of(ripe) == ForagePlant.TORCH)
                ripe = ripe.setValue((net.minecraft.world.level.block.state.properties.BooleanProperty)ripe.getBlock()
                    .getStateDefinition().getProperty("has_torchberries"), true);
            level.setBlock(pos, ripe, 2);
            boolean hanging = site.ceiling() != Blocks.AIR;
            h.assertTrue(ripe.canSurvive(level, pos), "Invalid site " + ripe);
            if (!hanging) h.assertTrue(!player.gameMode.destroyBlock(pos), "Unprotected site " + ripe);
            pickTwice(h, player, pos, ripe, site.stages());
            if (hanging) clearVine(h, player, pos, ripe);
            System.out.println("Forage native repeat harvest passed: " + site.id());
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
    }
    private static void clearVine(GameTestHelper h, ServerPlayer player, BlockPos pos, BlockState ripe) {
        var level = h.getLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(ripe.getDestroySpeed(level, pos) == ripe.getBlock().defaultDestroyTime()
            && ripe.getDestroyProgress(player, level, pos) > 0, "Non-native vine mining " + ripe);
        h.assertTrue(player.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "Cannot clear vine by hand " + ripe);
        if (ripe.getBlock().asItem() instanceof BlockItem item) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            var ceiling = new BlockHitResult(Vec3.atCenterOf(pos.above()), Direction.DOWN, pos.above(), false);
            var context = new UseOnContext(player, InteractionHand.MAIN_HAND, ceiling);
            h.assertTrue(item.place(new BlockPlaceContext(context)) == net.minecraft.world.InteractionResult.FAIL
                && level.isEmptyBlock(pos), "Replanted cleared vine " + ripe);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }
    private static void pickTwice(GameTestHelper h, ServerPlayer player, BlockPos pos, BlockState ripe, int stages) {
        var level = h.getLevel();
        for (int i = 0; i < 2; i++) {
            h.assertTrue(ripe.use(level, player, InteractionHand.MAIN_HAND, hit(pos)).consumesAction(), "Unpickable " + ripe);
            var picked = level.getBlockState(pos);
            h.assertTrue(!picked.isAir() && picked != ripe && WildBushes.fixedPlant(picked), "Lost anchor " + ripe);
            h.assertTrue(!picked.use(level, player, InteractionHand.MAIN_HAND, hit(pos)).consumesAction(), "Double pick " + picked);
            grow(h, pos, stages);
            h.assertTrue(level.getBlockState(pos) == ripe, "Regrowth failed " + ripe);
        }
    }
    private static void grow(GameTestHelper h, BlockPos pos, int stages) {
        ServerLevel level = h.getLevel();
        for (int i = 0; i < stages; i++) {
            var state = level.getBlockState(pos);
            h.assertTrue(state.isRandomlyTicking(), "No native tick dispatch " + state);
            state.randomTick(level, pos, GROW);
        }
    }
    static void fields(GameTestHelper h, WorldGenRegion region, BlockPos origin) {
        for (String id : new String[]{"fruitsdelight:lemon_tree", "fruitsdelight:pineapple", "minecraft:melon_stem", "fruitsdelight:hamimelon_stem"}) {
            var ground = id.contains("pineapple") || id.contains("hamimelon") ? Blocks.SAND : Blocks.GRASS_BLOCK;
            for (var p : BlockPos.betweenClosed(origin.offset(-24,0,-24), origin.offset(23,0,23))) {
                region.setBlock(p.below(), ground.defaultBlockState(), 2);
                region.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                region.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
            }
            h.assertTrue(new WildBushField().place(new FeaturePlaceContext<>(Optional.empty(), region,
                h.getLevel().getChunkSource().getGenerator(), new RarityGameTests.Rolls(217, false, 8, 0), origin,
                new WildBushField.Config(id))), "Failed native field: " + id);
            int count = 0;
            for (var p : BlockPos.betweenClosed(origin.offset(-23,0,-23), origin.offset(23,0,23))) {
                var state = region.getBlockState(p);
                if (!WildBushes.fixedPlant(state)) continue;
                count++;
                if (id.endsWith("stem")) h.assertTrue(state.getBlock() instanceof AttachedStemBlock, "Fruitless generated stem");
                else h.assertTrue(state.is(block(id)) && state == WildBushes.mature(state), "Unripe generated field " + id);
                if (id.endsWith("lemon_tree")) h.assertTrue(region.getBlockState(p.above()).is(state.getBlock()), "Missing lemon top");
            }
            h.assertTrue(count >= 30 && count <= 42, "Wrong field count: " + id + " " + count);
        }
    }
}
