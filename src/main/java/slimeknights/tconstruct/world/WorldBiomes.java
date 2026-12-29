package slimeknights.tconstruct.world;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;

import java.util.function.Predicate;

/** Adds ores, geodes, and slimes to the biomes. Islands instead select their biome using a tag */
public class WorldBiomes {
  private WorldBiomes() {}

  public static void init() {
    Predicate<BiomeSelectionContext> overworld = BiomeSelectors.tag(BiomeTags.IS_OVERWORLD);
    Predicate<BiomeSelectionContext> nether = BiomeSelectors.tag(BiomeTags.IS_NETHER);
    Predicate<BiomeSelectionContext> end = BiomeSelectors.tag(BiomeTags.IS_END);
    Predicate<BiomeSelectionContext> water = BiomeSelectors.tag(BiomeTags.IS_OCEAN)
      .or(BiomeSelectors.tag(BiomeTags.IS_DEEP_OCEAN)).or(BiomeSelectors.tag(BiomeTags.IS_BEACH)).or(BiomeSelectors.tag(BiomeTags.IS_RIVER));

    // ores
    BiomeModifications.addFeature(nether, Decoration.UNDERGROUND_DECORATION, TinkerWorld.placedSmallCobaltOre);
    BiomeModifications.addFeature(nether, Decoration.UNDERGROUND_DECORATION, TinkerWorld.placedLargeCobaltOre);
    // geodes
    BiomeModifications.addFeature(overworld, Decoration.LOCAL_MODIFICATIONS, TinkerWorld.placedEarthGeode);
    BiomeModifications.addFeature(overworld.and(water.negate()), Decoration.LOCAL_MODIFICATIONS, TinkerWorld.placedSkyGeode);
    BiomeModifications.addFeature(nether, Decoration.LOCAL_MODIFICATIONS, TinkerWorld.placedIchorGeode);
    BiomeModifications.addFeature(end.and(BiomeSelectors.excludeByKey(Biomes.THE_END)), Decoration.LOCAL_MODIFICATIONS, TinkerWorld.placedEnderGeode);
    // slimes
    BiomeModifications.addSpawn(overworld, MobCategory.MONSTER, TinkerWorld.skySlimeEntity.get(), 100, 2, 4);
    BiomeModifications.addSpawn(end, MobCategory.MONSTER, TinkerWorld.enderSlimeEntity.get(), 10, 2, 4);
    BiomeModifications.addSpawn(overworld.and(BiomeSelectors.excludeByKey(Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK)), MobCategory.MONSTER, TinkerWorld.terracubeEntity.get(), 10, 2, 4);
  }
}
