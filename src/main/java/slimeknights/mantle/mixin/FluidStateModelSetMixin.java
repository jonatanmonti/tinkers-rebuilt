package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.fluid.texture.FluidTexture;
import slimeknights.mantle.fluid.texture.FluidTextureManager;

import java.util.HashMap;
import java.util.Map;

/** Adds the models for our fluids */
@Mixin(FluidStateModelSet.class)
public class FluidStateModelSetMixin {
  @ModifyReturnValue(method = "bake", at = @At("RETURN"))
  private static Map<Fluid,FluidModel> mantle$addFluids(Map<Fluid,FluidModel> original, MaterialBaker materials) {
    Map<Fluid,FluidModel> models = new HashMap<>(original);
    for (Fluid fluid : BuiltInRegistries.FLUID) {
      if (!models.containsKey(fluid) && FluidTextureManager.hasData(fluid.getFluidType())) {
        FluidTexture texture = FluidTextureManager.getData(fluid.getFluidType());
        models.put(fluid, new FluidModel.Unbaked(
          new Material(texture.still()), new Material(texture.flowing()),
          texture.overlay() == null ? null : new Material(texture.overlay()),
          texture.color() == -1 ? null : BlockTintSources.constant(texture.color())
        ).bake(materials, () -> BuiltInRegistries.FLUID.getKey(fluid).toString()));
      }
    }
    return models;
  }
}
