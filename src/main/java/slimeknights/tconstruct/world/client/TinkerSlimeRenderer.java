package slimeknights.tconstruct.world.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.entity.ArmoredSlimeEntity;

/** Renderer of the sky and ender slimes */
public class TinkerSlimeRenderer extends AbstractCubeMobRenderer<ArmoredSlimeEntity,SlimeArmorLayer.State,SlimeModel> {
  private final Identifier slime;
  private final Identifier metal;

  public TinkerSlimeRenderer(EntityRendererProvider.Context context, String slime, String metal) {
    super(context, new SlimeModel(context.bakeLayer(ModelLayers.SLIME)));
    this.slime = TConstruct.getResource("textures/entity/" + slime + ".png");
    this.metal = TConstruct.getResource("textures/entity/" + metal + ".png");
    this.addLayer(new OuterLayer(this, new SlimeModel(context.bakeLayer(ModelLayers.SLIME_OUTER))));
    this.addLayer(new SlimeArmorLayer<>(this, context, false));
  }

  @Override
  protected void scale(SlimeArmorLayer.State state, PoseStack matrices) {
    this.downscaleSlightly(matrices);
    super.scale(state, matrices);
  }

  @Override
  public SlimeArmorLayer.State createRenderState() {
    return new SlimeArmorLayer.State();
  }

  @Override
  public void extractRenderState(ArmoredSlimeEntity entity, SlimeArmorLayer.State state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
    state.metal = entity.isMetal();
  }

  @Override
  public Identifier getTextureLocation(SlimeArmorLayer.State state) {
    return state.metal ? metal : slime;
  }

  /** Transparent part of the slime */
  private static class OuterLayer extends RenderLayer<SlimeArmorLayer.State,SlimeModel> {
    private final TinkerSlimeRenderer renderer;
    private final SlimeModel model;

    private OuterLayer(TinkerSlimeRenderer renderer, SlimeModel model) {
      super(renderer);
      this.renderer = renderer;
      this.model = model;
    }

    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector collector, int light, SlimeArmorLayer.State state, float yRot, float xRot) {
      if (!state.isInvisible) {
        collector.order(1).submitModel(model, state, matrices, RenderTypes.entityTranslucent(renderer.getTextureLocation(state)), light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
      }
    }
  }
}
