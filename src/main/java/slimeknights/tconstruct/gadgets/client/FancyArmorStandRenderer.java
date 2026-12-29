package slimeknights.tconstruct.gadgets.client;

import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Armor stand with a texture for each type */
public class FancyArmorStandRenderer extends ArmorStandRenderer {
  private static final Map<StandType,Identifier> TEXTURES = new EnumMap<>(StandType.class);
  static {
    for (StandType type : StandType.values()) {
      TEXTURES.put(type, TConstruct.getResource("textures/entity/armorstand/" + type.name().toLowerCase(Locale.ROOT) + ".png"));
    }
  }

  public FancyArmorStandRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  public ArmorStandRenderState createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(ArmorStand entity, ArmorStandRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    FancyArmorStandEntity stand = (FancyArmorStandEntity)entity;
    State fancy = (State)state;
    fancy.type = stand.getStandType();
    fancy.hidden = stand.isClearHidden();
  }

  @Override
  protected void finalizeRenderState(ArmorStand entity, ArmorStandRenderState state) {
    super.finalizeRenderState(entity, state);
    if (((State)state).type.isFullbright()) {
      state.lightCoords = 0x00F000F0;
    }
  }

  @Override
  public Identifier getTextureLocation(ArmorStandRenderState state) {
    return TEXTURES.get(((State)state).type);
  }

  @Override
  protected boolean isBodyVisible(ArmorStandRenderState state) {
    return super.isBodyVisible(state) && !((State)state).hidden;
  }

  private static class State extends ArmorStandRenderState {
    private StandType type = StandType.values()[0];
    private boolean hidden = false;
  }
}
