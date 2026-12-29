package slimeknights.tconstruct.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.IEventBus;
import slimeknights.mantle.platform.registries.DeferredHolder;
import slimeknights.mantle.platform.registries.DeferredRegister;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerModule;
import slimeknights.tconstruct.world.worldgen.islands.IslandPiece;
import slimeknights.tconstruct.world.worldgen.islands.IslandStructure;
import slimeknights.tconstruct.world.worldgen.trees.ExtraRootVariantPlacer;
import slimeknights.tconstruct.world.worldgen.trees.LeaveVineDecorator;
import slimeknights.tconstruct.world.worldgen.trees.SlimeFungusFeature;
import slimeknights.tconstruct.world.worldgen.trees.SlimeTreeFeature;

/**
 * Contains any logic relevant to structure generation, including trees and islands.
 * The islands and trees themselves are defined by the datapack, saplings find theirs in {@link SlimeTrees}
 */
@SuppressWarnings("unused")
public final class TinkerStructures extends TinkerModule {
  private static final DeferredRegister<MapCodec<? extends Feature>> FEATURES = DeferredRegister.create(Registries.FEATURE_TYPE, TConstruct.MOD_ID);
  private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPE = DeferredRegister.create(Registries.STRUCTURE_TYPE, TConstruct.MOD_ID);
  private static final DeferredRegister<StructurePieceType> STRUCTURE_PIECE = DeferredRegister.create(Registries.STRUCTURE_PIECE, TConstruct.MOD_ID);
  private static final DeferredRegister<TreeDecoratorType<?>> TREE_DECORATORS = DeferredRegister.create(Registries.TREE_DECORATOR_TYPE, TConstruct.MOD_ID);
  private static final DeferredRegister<RootPlacerType<?>> ROOT_PLACERS = DeferredRegister.create(Registries.ROOT_PLACER_TYPE, TConstruct.MOD_ID);

  public TinkerStructures() {
    IEventBus bus = Platform.MOD_BUS;
    FEATURES.register(bus);
    STRUCTURE_TYPE.register(bus);
    STRUCTURE_PIECE.register(bus);
    TREE_DECORATORS.register(bus);
    ROOT_PLACERS.register(bus);
  }

  /*
   * Misc
   */
  public static final DeferredHolder<TreeDecoratorType<?>,TreeDecoratorType<LeaveVineDecorator>> leaveVineDecorator = TREE_DECORATORS.register("leave_vines", () -> new TreeDecoratorType<>(LeaveVineDecorator.CODEC));
  public static final DeferredHolder<RootPlacerType<?>,RootPlacerType<ExtraRootVariantPlacer>> extraRootVariantPlacer = ROOT_PLACERS.register("extra_root_variants", () -> new RootPlacerType<>(ExtraRootVariantPlacer.CODEC));

  /*
   * Features
   */
  /** Overworld variant of slimy trees */
  public static final DeferredHolder<MapCodec<? extends Feature>,MapCodec<SlimeTreeFeature>> slimeTree = FEATURES.register("slime_tree", () -> SlimeTreeFeature.CODEC);
  /** Nether variant of slimy trees */
  public static final DeferredHolder<MapCodec<? extends Feature>,MapCodec<SlimeFungusFeature>> slimeFungus = FEATURES.register("slime_fungus", () -> SlimeFungusFeature.CODEC);

  /*
   * Structures
   */
  public static final DeferredHolder<StructurePieceType,StructurePieceType> islandPiece = STRUCTURE_PIECE.register("island", () -> IslandPiece::new);
  public static final DeferredHolder<StructureType<?>,StructureType<IslandStructure>> island = STRUCTURE_TYPE.register("island", () -> () -> IslandStructure.CODEC);
}
