package slimeknights.tconstruct.world.client;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.object.skull.PiglinHeadModel;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.SkullBlock;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.TinkerHeadType;

import java.util.EnumMap;
import java.util.Map;

/** Helps with creation and registration of skull block models */
public class SkullModelHelper {
  /** Map of head type to model layer location for each head type */
  public static final Map<TinkerHeadType,ModelLayerLocation> HEAD_LAYERS = new EnumMap<>(TinkerHeadType.class);
  static {
    for (TinkerHeadType type : TinkerHeadType.values()) {
      HEAD_LAYERS.put(type, new ModelLayerLocation(TConstruct.getResource(type.getSerializedName() + "_head"), "main"));
    }
  }
  /** Model layer for the fluid cannon */
  public static final ModelLayerLocation FLUID_CANNON = new ModelLayerLocation(TConstruct.getResource("fluid_cannon_skull"), "main");

  private SkullModelHelper() {}

  /** Registers models and textures */
  public static void init() {
    for (TinkerHeadType type : TinkerHeadType.values()) {
      ModelLayerRegistry.registerModelLayer(HEAD_LAYERS.get(type), () -> createLayer(type));
      SkullBlock.Type.TYPES.put(TConstruct.MOD_ID + ':' + type.getSerializedName(), type);
      SkullBlockRenderer.SKIN_BY_TYPE.put(type, getTexture(type));
    }
    ModelLayerRegistry.registerModelLayer(FLUID_CANNON, () -> createHeadHatLayer(0, 16, 32, 32));
  }

  private static LayerDefinition createLayer(TinkerHeadType type) {
    return switch (type) {
      case BLAZE -> SkullModel.createMobHeadLayer();
      case ENDERMAN -> createHeadLayer(0, 0, 32, 16);
      case STRAY, DROWNED -> createHeadHatLayer(0, 16, 32, 32);
      case HUSK -> createHeadLayer(0, 0, 64, 64);
      case SPIDER, CAVE_SPIDER -> createHeadLayer(32, 4, 64, 32);
      case PIGLIN_BRUTE, ZOMBIFIED_PIGLIN -> LayerDefinition.create(PiglinHeadModel.createHeadModel(), 64, 64);
    };
  }

  private static Identifier getTexture(TinkerHeadType type) {
    return switch (type) {
      case BLAZE -> Identifier.withDefaultNamespace("textures/entity/blaze/blaze.png");
      case HUSK -> Identifier.withDefaultNamespace("textures/entity/zombie/husk.png");
      case SPIDER, CAVE_SPIDER -> Identifier.withDefaultNamespace("textures/entity/spider/" + type.getSerializedName() + ".png");
      case PIGLIN_BRUTE, ZOMBIFIED_PIGLIN -> Identifier.withDefaultNamespace("textures/entity/piglin/" + type.getSerializedName() + ".png");
      case ENDERMAN, STRAY, DROWNED -> TConstruct.getResource("textures/entity/skull/" + type.getSerializedName() + ".png");
    };
  }

  /** Creates the model for one of our heads */
  public static SkullModelBase createModel(EntityModelSet models, TinkerHeadType type) {
    var root = models.bakeLayer(HEAD_LAYERS.get(type));
    return type.isPiglin() ? new PiglinHeadModel(root) : new SkullModel(root);
  }

  /** Creates a head with the given start and texture size */
  public static LayerDefinition createHeadLayer(int headX, int headY, int width, int height) {
    MeshDefinition mesh = new MeshDefinition();
    mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(headX, headY).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
    return LayerDefinition.create(mesh, width, height);
  }

  /** Creates a head with a hat, starting the head at 0,0, hat at the values, and using the given size */
  public static LayerDefinition createHeadHatLayer(int hatX, int hatY, int width, int height) {
    MeshDefinition mesh = SkullModel.createHeadModel();
    mesh.getRoot().getChild("head").addOrReplaceChild("hat", CubeListBuilder.create().texOffs(hatX, hatY).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F)), PartPose.ZERO);
    return LayerDefinition.create(mesh, width, height);
  }
}
