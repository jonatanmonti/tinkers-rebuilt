package slimeknights.tconstruct.tools.client;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.tools.item.CrystalshotItem.CrystalshotEntity;

import java.util.HashMap;
import java.util.Map;

/** Arrow with a texture for each crystal */
public class CrystalshotRenderer extends ArrowRenderer<CrystalshotEntity,CrystalshotRenderer.State> {
  private static final Map<String,Identifier> TEXTURES = new HashMap<>();

  public CrystalshotRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(CrystalshotEntity arrow, State state, float partialTicks) {
    super.extractRenderState(arrow, state, partialTicks);
    state.variant = arrow.getVariant();
  }

  @Override
  protected Identifier getTextureLocation(State state) {
    return TEXTURES.computeIfAbsent(state.variant, variant -> TConstruct.getResource("textures/entity/arrow/" + variant + ".png"));
  }

  public static class State extends ArrowRenderState {
    private String variant = "";
  }
}
