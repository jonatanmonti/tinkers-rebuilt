package slimeknights.tconstruct.world.client;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.MagmaCubeModel;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.entity.TerracubeEntity;

/** Renderer of the terracube */
public class TerracubeRenderer extends AbstractCubeMobRenderer<TerracubeEntity,SlimeArmorLayer.State,MagmaCubeModel> {
  private static final Identifier TEXTURE = TConstruct.getResource("textures/entity/terracube.png");

  public TerracubeRenderer(EntityRendererProvider.Context context) {
    super(context, new MagmaCubeModel(context.bakeLayer(ModelLayers.MAGMA_CUBE)));
    this.addLayer(new SlimeArmorLayer<>(this, context, true));
  }

  @Override
  public SlimeArmorLayer.State createRenderState() {
    return new SlimeArmorLayer.State();
  }

  @Override
  public void extractRenderState(TerracubeEntity entity, SlimeArmorLayer.State state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
  }

  @Override
  public Identifier getTextureLocation(SlimeArmorLayer.State state) {
    return TEXTURE;
  }
}
