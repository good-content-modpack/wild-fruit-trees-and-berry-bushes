package com.bettercontent.betterwildfruittrees.compat;

import com.bettercontent.betterwildfruittrees.WildFruitPolicy;
import com.ferreusveritas.dynamictrees.api.worldgen.BiomePropertySelectors.SpeciesSelection;
import com.ferreusveritas.dynamictrees.tree.species.Species;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

public final class RareResources {
    private RareResources() {}
    public static SpeciesSelection filter(SpeciesSelection selected, RandomSource random) {
        if (!selected.isHandled()) return selected;
        String id = selected.getSpecies().getRegistryName().toString();
        int rarity = WildFruitPolicy.treeRarity(id);
        if (rarity == 1 || random.nextInt(rarity) == 0) return selected;
        if (id.equals(WildFruitPolicy.SAGUARO)) {
            String ordinary = random.nextInt(7) < 6 ? "pillar_cactus" : "pipe_cactus";
            return new SpeciesSelection(Species.REGISTRY.get(new ResourceLocation("dynamictreesplus", ordinary)));
        }
        return new SpeciesSelection();
    }
}
