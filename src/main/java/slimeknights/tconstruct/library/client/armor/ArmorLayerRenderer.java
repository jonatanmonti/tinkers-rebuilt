package slimeknights.tconstruct.library.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SkullBlock;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.ArmorTexture;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.TextureType;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.item.armor.ModifiableArmorItem;
import slimeknights.tconstruct.library.tools.item.armor.MultilayerArmorItem;
import slimeknights.tconstruct.library.tools.nbt.MaterialIdNBT;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.tools.item.SlimeskullItem;
import slimeknights.tconstruct.world.TinkerHeadType;
import slimeknights.tconstruct.world.client.SkullModelHelper;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Draws our armor on whoever wears it */
public class ArmorLayerRenderer {
  private ArmorLayerRenderer() {}

  /** Heads for each slimeskull material */
  private static final Map<MaterialId,Head> HEADS = new HashMap<>();
  /** Baked heads, cleared on resource reload */
  private static final Map<MaterialId,SkullModelBase> HEAD_MODELS = new HashMap<>();

  static {
    registerHead(MaterialIds.blaze, TinkerHeadType.BLAZE);
    registerHead(MaterialIds.enderPearl, TinkerHeadType.ENDERMAN);
    registerHead(MaterialIds.dragonScale, SkullBlock.Types.DRAGON);
    registerHead(MaterialIds.gunpowder, SkullBlock.Types.CREEPER);
    registerHead(MaterialIds.bone, SkullBlock.Types.SKELETON);
    registerHead(MaterialIds.necroticBone, SkullBlock.Types.WITHER_SKELETON);
    registerHead(MaterialIds.ice, TinkerHeadType.STRAY);
    registerHead(MaterialIds.leather, SkullBlock.Types.ZOMBIE);
    registerHead(MaterialIds.iron, TinkerHeadType.HUSK);
    registerHead(MaterialIds.copper, TinkerHeadType.DROWNED);
    registerHead(MaterialIds.string, TinkerHeadType.SPIDER);
    registerHead(MaterialIds.darkthread, TinkerHeadType.CAVE_SPIDER);
    registerHead(MaterialIds.gold, SkullBlock.Types.PIGLIN);
    registerHead(MaterialIds.roseGold, TinkerHeadType.PIGLIN_BRUTE);
    registerHead(MaterialIds.pigIron, TinkerHeadType.ZOMBIFIED_PIGLIN);
    // head type is null as it is not a block
    HEADS.put(MaterialIds.knightmetal, new Head(null, TConstruct.getResource("textures/entity/skull/fluid_cannon.png")));
  }

  /** Registers a head for a slimeskull material */
  public static void registerHead(MaterialId material, SkullBlock.Type type) {
    HEADS.put(material, new Head(type, SkullBlockRenderer.SKIN_BY_TYPE.get(type)));
  }

  /** Clears cached models */
  public static void clearCache() {
    HEAD_MODELS.clear();
  }

  /** Gets the name of the model for the given stack, null if its not one of our armors */
  @Nullable
  private static Identifier getModelName(ItemStack stack) {
    if (stack.getItem() instanceof MultilayerArmorItem armor) {
      return armor.getModelName();
    }
    if (stack.getItem() instanceof SlimeskullItem skull) {
      return skull.getModelName();
    }
    return null;
  }

  /**
   * Draws the armor
   * @return  Order for the next thing to draw, or -1 if this is not one of our armors and the game should draw it
   */
  public static <S> int submit(LayerType layer, Model<? super S> model, S state, ItemStack stack, PoseStack matrices, SubmitNodeCollector collector, int light, int outline, int order) {
    Identifier name = getModelName(stack);
    if (name == null) {
      return -1;
    }
    TextureType type = TextureType.fromLayer(layer);
    if (type == null || type == TextureType.WINGS && !ModifierUtil.checkVolatileFlag(stack, ModifiableArmorItem.ELYTRA)) {
      return order;
    }
    boolean glint = stack.hasFoil();
    boolean slimeskull = stack.getItem() instanceof SlimeskullItem;
    if (slimeskull) {
      submitHead(model, state, stack, matrices, collector, light, outline, order, glint);
      // move helmet to be around the head
      matrices.pushPose();
      matrices.translate(0, -0.025f, 0);
      matrices.scale(1.1f, 1.1f, 1.1f);
      order++;
    }
    for (ArmorTextureSupplier supplier : ArmorModelManager.getModel(name).layers()) {
      ArmorTexture texture = supplier.getArmorTexture(stack, type);
      if (texture != ArmorTexture.EMPTY) {
        texture.submit(model, state, matrices, collector.order(order++), light, outline, glint);
        glint = false;
      }
    }
    if (slimeskull) {
      matrices.popPose();
    }
    return order;
  }

  /** Draws the head inside a slimeskull */
  private static <S> void submitHead(Model<? super S> model, S state, ItemStack stack, PoseStack matrices, SubmitNodeCollector collector, int light, int outline, int order, boolean glint) {
    MaterialId material = MaterialIdNBT.getMaterial(stack, 0).getId();
    Head head = HEADS.get(material);
    if (head == null) {
      return;
    }
    SkullModelBase skull = HEAD_MODELS.computeIfAbsent(material, id -> head.createModel());
    matrices.pushPose();
    if (model instanceof HumanoidModel<?> humanoid) {
      // pose of the head is needed now, though the model draws later
      model.setupAnim(state);
      humanoid.head.translateAndRotate(matrices);
    }
    matrices.scale(1.115f, 1.115f, 1.115f);
    SkullModelBase.State skullState = new SkullModelBase.State();
    if (state instanceof LivingEntityRenderState living) {
      skullState.animationPos = living.wornHeadAnimationPos;
    }
    collector.order(order).submitModel(skull, skullState, matrices,
      glint ? RenderTypes.armorCutoutNoCullGlint(head.texture) : RenderTypes.entityCutoutZOffset(head.texture),
      light, OverlayTexture.NO_OVERLAY, getHeadColor(stack), null, outline);
    matrices.popPose();
  }

  /** Dyed uses the dye, otherwise color of the slime */
  private static int getHeadColor(ItemStack stack) {
    ModifierId dyed = TinkerModifiers.dyed.getId();
    if (ModifierUtil.getModifierLevel(stack, dyed) > 0) {
      return 0xFF000000 | ModifierUtil.getPersistentInt(stack, dyed, -1);
    }
    return MaterialRenderInfoLoader.INSTANCE.getRenderInfo(MaterialIdNBT.getMaterial(stack, 1)).map(MaterialRenderInfo::vertexColor).orElse(-1);
  }

  /** Head to draw inside a slimeskull */
  private record Head(@Nullable SkullBlock.Type type, Identifier texture) {
    private SkullModelBase createModel() {
      var models = Minecraft.getInstance().getEntityModels();
      return type == null ? new SkullModel(models.bakeLayer(SkullModelHelper.FLUID_CANNON)) : SkullBlockRenderer.createModel(models, type);
    }
  }
}
