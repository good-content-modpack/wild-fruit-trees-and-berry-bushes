package com.bettercontent.betterwildfruittrees;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ForageTest {
    @Test void aetherRetainsNativeSelectionButOnlyWhiteApplesGetBounty() {
        for (String id : Set.of("dtaether:golden_oak", "dtaether:crystal")) {
            assertTrue(WildFruitPolicy.fixedTree(id));
            assertEquals(1, WildFruitPolicy.treeRarity(id));
            assertTrue(WildFruitPolicy.blockedPlantItem(id + "_seed"));
            assertTrue(WildFruitPolicy.blockedPlantBlock(id + "_sapling"));
            assertEquals(.6F, TreeGrowthRates.rate(id, .6F));
        }
        assertTrue(WildFruitPolicy.protectsSpecies("dtaether:crystal"));
        assertEquals(20F, WildFruitPolicy.energy("dtaether:crystal", 8F));
        assertEquals(.6F / 2.5F, WildFruitPolicy.growthTapering("dtaether:crystal", .6F));
        assertTrue(WildFruitPolicy.protectsFruit("dtaether:white_apple"));
        assertFalse(WildFruitPolicy.protectsSpecies("dtaether:golden_oak"));
        assertEquals(.6F, WildFruitPolicy.growthTapering("dtaether:golden_oak", .6F));
        assertFalse(WildFruitPolicy.protectsFruit("dtaether:golden_apple"));
        assertFalse(WildFruitPolicy.fixedTree("dtaether:skyroot"));
        assertFalse(WildFruitPolicy.fixedTree("dynamictrees:oak"));
        assertFalse(WildFruitPolicy.blockedPlantItem("aether:white_apple"));
        assertFalse(WildFruitPolicy.blockedPlantItem("minecraft:golden_apple"));
    }

    @Test void protectAnchorsNotHarvestOrOrdinaryCrops() {
        for (String id : Set.of("minecraft:melon_stem", "minecraft:attached_melon_stem", "minecraft:chorus_flower",
                "minecraft:chorus_plant", "minecraft:cave_vines", "minecraft:cave_vines_plant", "goety:firethorn",
                "farmersrespite:coffee_stem_double", "farmersrespite:coffee_bush_top", "hexerei:belladonna_plant",
                "aether:berry_bush", "aether:berry_bush_stem", "the_deep_void:blossoming_desolate_lichen",
                "the_deep_void:desolate_lichen", "twilightforest:torchberry_plant", "upgrade_aquatic:mulberry_vine",
                "fruitsdelight:lemon_tree", "fruitsdelight:pineapple", "fruitsdelight:hamimelon_stem", "fruitsdelight:attached_hamimelon_stem"))
            assertTrue(ForagePlant.isAnchor(id), id);
        for (String id : Set.of("minecraft:melon", "fruitsdelight:hamimelon", "minecraft:pumpkin_stem",
                "minecraft:attached_pumpkin_stem", "minecraft:cocoa", "minecraft:oak_sapling", "farmersrespite:tea_bush"))
            assertFalse(ForagePlant.isAnchor(id), id);
        for (String stock : Set.of("fruitsdelight:lemon_seeds", "fruitsdelight:pineapple_sapling", "fruitsdelight:hamimelon_seeds"))
            assertTrue(WildFruitPolicy.blockedPlantItem(stock), stock);
        for (String ingredient : Set.of("minecraft:chorus_flower", "minecraft:melon_seeds", "fruitsdelight:lemon",
                "fruitsdelight:pineapple", "fruitsdelight:hamimelon_slice", "hexerei:belladonna_plant", "farmersrespite:coffee_beans"))
            assertFalse(WildFruitPolicy.blockedPlantItem(ingredient), ingredient);
    }

    @Test void regrowthTargetsFortyAtReferenceFieldSize() {
        for (double yield : new double[]{1, 1.5, 2, 2.5, 3.5}) for (int stages = 1; stages <= 3; stages++) {
            double rate = ProductionRates.fieldChance(stages, yield);
            assertTrue(rate > 0 && rate < 1);
            assertEquals(40, rate * 36 * 50000 * 3 / 4096 * yield / stages, 1e-10);
        }
    }
}
