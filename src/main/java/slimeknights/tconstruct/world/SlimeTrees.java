package slimeknights.tconstruct.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.Feature;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.block.FoliageType;

/** Trees grown by the slime saplings, the trees themselves are defined by the datapack */
public class SlimeTrees {
  private SlimeTrees() {}

  public static final ResourceKey<Feature> earthSlimeTree = key("earth_slime_tree");
  public static final ResourceKey<Feature> skySlimeTree = key("sky_slime_tree");
  public static final ResourceKey<Feature> enderSlimeTree = key("ender_slime_tree");
  public static final ResourceKey<Feature> enderSlimeTreeTall = key("ender_slime_tree_tall");
  public static final ResourceKey<Feature> bloodSlimeFungus = key("blood_slime_fungus");
  public static final ResourceKey<Feature> ichorSlimeFungus = key("ichor_slime_fungus");

  private static final TreeGrower EARTH = grower("earth_slime", WeightedList.of(earthSlimeTree), earthSlimeTree);
  private static final TreeGrower SKY = grower("sky_slime", WeightedList.of(skySlimeTree), skySlimeTree);
  private static final TreeGrower ENDER = grower("ender_slime", WeightedList.of(new Weighted<>(enderSlimeTreeTall, 85), new Weighted<>(enderSlimeTree, 15)), enderSlimeTree);

  private static ResourceKey<Feature> key(String name) {
    return ResourceKey.create(Registries.FEATURE, TConstruct.getResource(name));
  }

  private static TreeGrower grower(String name, WeightedList<ResourceKey<Feature>> trees, ResourceKey<Feature> shortest) {
    return new TreeGrower("tconstruct:" + name, trees, WeightedList.of(), WeightedList.of(), shortest);
  }

  /** Gets the tree for a foliage type */
  public static TreeGrower get(FoliageType type) {
    return switch (type) {
      case EARTH -> EARTH;
      case SKY -> SKY;
      case ENDER -> ENDER;
      default -> throw new IllegalArgumentException("Foliage " + type + " has no tree");
    };
  }
}
