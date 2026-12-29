package slimeknights.tconstruct.world.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.SkullBlock;

import java.util.function.Function;

/** Draws the helmet of our slimes */
public class SlimeArmorLayer<M extends EntityModel<? super SlimeArmorLayer.State>> extends RenderLayer<SlimeArmorLayer.State,M> {
  private final HumanoidModel<HumanoidRenderState> helmetModel;
  private final EquipmentLayerRenderer equipmentRenderer;
  private final Function<SkullBlock.Type,SkullModelBase> skullModels;
  private final boolean lavaSlime;

  public SlimeArmorLayer(RenderLayerParent<State,M> renderer, EntityRendererProvider.Context context, boolean lavaSlime) {
    super(renderer);
    this.helmetModel = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel<HumanoidRenderState>::new).get(EquipmentSlot.HEAD);
    this.equipmentRenderer = context.getEquipmentRenderer();
    this.skullModels = Util.memoize(type -> SkullBlockRenderer.createModel(context.getModelSet(), type));
    this.lavaSlime = lavaSlime;
  }

  @Override
  public void submit(PoseStack matrices, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
    ItemStack helmet = state.helmet;
    if (helmet.isEmpty()) {
      return;
    }
    matrices.pushPose();
    matrices.translate(0, lavaSlime ? 1.5 - 0.425 * Math.max(state.squish, 0) : 1.5, 0);
    matrices.scale(0.9f, 0.9f, 0.9f);
    if (HumanoidArmorLayer.shouldRender(helmet, EquipmentSlot.HEAD)) {
      Equippable equippable = helmet.get(DataComponents.EQUIPPABLE);
      equipmentRenderer.renderLayers(EquipmentClientInfo.LayerType.HUMANOID, equippable.assetId().orElseThrow(), helmetModel, state.humanoid, helmet, matrices, collector, light, state.outlineColor);
    } else if (state.wornHeadType != null) {
      matrices.scale(1.1875F, 1.1875F, 1.1875F);
      SkullModelBase model = skullModels.apply(state.wornHeadType);
      if (model != null) {
        SkullBlockRenderer.submitSkull(state.wornHeadAnimationPos, matrices, collector, light, model, SkullBlockRenderer.getSkullRenderType(state.wornHeadType, null), state.outlineColor, null);
      }
    } else {
      CustomHeadLayer.translateToHead(matrices, CustomHeadLayer.Transforms.DEFAULT);
      state.headItem.submit(matrices, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
    matrices.popPose();
  }

  /** Slime with a helmet */
  public static class State extends SlimeRenderState {
    public ItemStack helmet = ItemStack.EMPTY;
    public boolean metal = false;
    private final HumanoidRenderState humanoid = new HumanoidRenderState();
  }
}
