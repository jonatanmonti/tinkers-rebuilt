package slimeknights.tconstruct.library.client.armor.texture;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.ArmorTexture;

/** Armor texture with a color and light */
public record TintedArmorTexture(Identifier texture, int color, int luminosity) implements ArmorTexture {
  /** Creates a copy with a different color */
  public TintedArmorTexture color(int color) {
    return new TintedArmorTexture(texture, color, luminosity);
  }

  @Override
  public <S> void submit(Model<? super S> model, S state, PoseStack matrices, OrderedSubmitNodeCollector collector, int light, int outline, boolean hasGlint) {
    if (luminosity > 0) {
      light = FluidRenderer.withBlockLight(light, luminosity);
    }
    collector.submitModel(model, state, matrices, hasGlint ? RenderTypes.armorCutoutNoCullGlint(texture) : RenderTypes.armorCutoutNoCull(texture), light, OverlayTexture.NO_OVERLAY, color, null, outline);
  }
}
