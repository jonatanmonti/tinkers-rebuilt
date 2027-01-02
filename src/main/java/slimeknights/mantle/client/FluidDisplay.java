package slimeknights.mantle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.fluid.PotionFluidType;
import slimeknights.mantle.fluid.texture.FluidTextureManager;
import slimeknights.mantle.platform.fluids.FluidStack;

/** Sprites and colors to draw a fluid out of the world */
public class FluidDisplay {
  /** Color of the water in most biomes */
  private static final int WATER_COLOR = 0xFF3F76E4;

  private FluidDisplay() {}

  /** Gets the model for the given fluid */
  public static FluidModel getModel(Fluid fluid) {
    return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
  }

  /** Gets the sprite of the still fluid */
  public static TextureAtlasSprite getStillSprite(FluidStack fluid) {
    return getModel(fluid.getFluid()).stillMaterial().sprite();
  }

  /** Gets the sprite of the flowing fluid */
  public static TextureAtlasSprite getFlowingSprite(FluidStack fluid) {
    return getModel(fluid.getFluid()).flowingMaterial().sprite();
  }

  /** Gets the color to tint the sprite with */
  public static int getColor(FluidStack fluid) {
    if (fluid.getFluid().getFluidType() instanceof PotionFluidType) {
      return 0xFF000000 | fluid.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getColor();
    }
    if (FluidTextureManager.hasData(fluid.getFluid().getFluidType())) {
      return FluidTextureManager.getColor(fluid.getFluid().getFluidType());
    }
    // the color of the water depends on the biome, so out of the world the game gives none
    if (fluid.is(Fluids.WATER)) {
      return WATER_COLOR;
    }
    BlockTintSource tint = getModel(fluid.getFluid()).tintSource();
    return tint == null ? -1 : 0xFF000000 | tint.color(fluid.getFluid().defaultFluidState().createLegacyBlock());
  }
}
