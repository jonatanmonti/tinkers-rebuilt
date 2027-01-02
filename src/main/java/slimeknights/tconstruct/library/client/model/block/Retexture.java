package slimeknights.tconstruct.library.client.model.block;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.client.FluidDisplay;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo.TintedSprite;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;

/**
 * Everything that changes the textures of a block or its item. The faces to change are marked in the model with a tint index.
 * @param block       Block to take the texture from
 * @param material    Material to take the texture from, if there is no block
 * @param fluid       Fluid shown inside
 * @param fluidColor  Color of the fluid
 * @param fluidLight  Light of the fluid
 */
public record Retexture(@Nullable Block block, @Nullable MaterialVariantId material, @Nullable Fluid fluid, int fluidColor, int fluidLight) {
  /** Tint index of faces using the texture of a block */
  public static final int BLOCK = 100;
  /** Tint index of faces using the texture of a block or a material */
  public static final int MATERIAL = 101;
  /** Tint index of faces using the texture of a fluid */
  public static final int FLUID = 102;

  /** Creates an instance, or null if there is nothing to change */
  @Nullable
  public static Retexture of(@Nullable Block block, @Nullable MaterialVariantId material, @Nullable FluidStack fluid) {
    if (block == Blocks.AIR) {
      block = null;
    }
    if (fluid != null && fluid.isEmpty()) {
      fluid = null;
    }
    if (block == null && material == null && fluid == null) {
      return null;
    }
    return new Retexture(block, material, fluid == null ? null : fluid.getFluid(), fluid == null ? -1 : FluidDisplay.getColor(fluid), fluid == null ? 0 : fluid.getFluid().getFluidType().getLightLevel(fluid));
  }

  /** If true, the tint index marks a face that changes */
  public static boolean isMark(int tintIndex) {
    return tintIndex >= BLOCK && tintIndex <= FLUID;
  }

  /** Gets the texture for a marked face, or null to keep the one it has */
  @Nullable
  public TintedSprite getSprite(int mark, TextureAtlasSprite base) {
    if (mark == FLUID) {
      return fluid == null ? null : new TintedSprite(FluidDisplay.getStillSprite(new FluidStack(fluid, 1)), fluidColor, fluidLight);
    }
    if (block != null) {
      return new TintedSprite(Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(block.defaultBlockState()).sprite(), -1, 0);
    }
    if (mark == MATERIAL && material != null) {
      MaterialRenderInfo info = MaterialRenderInfoLoader.INSTANCE.getRenderInfo(material).orElse(null);
      if (info != null) {
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        return info.getSprite(base.contents().name(), atlas::getSprite);
      }
    }
    return null;
  }

  /** Moves a horizontal texture coordinate to another sprite */
  static float moveU(float u, TextureAtlasSprite from, TextureAtlasSprite to) {
    return to.getU0() + (u - from.getU0()) * (to.getU1() - to.getU0()) / (from.getU1() - from.getU0());
  }

  /** Moves a vertical texture coordinate to another sprite */
  static float moveV(float v, TextureAtlasSprite from, TextureAtlasSprite to) {
    return to.getV0() + (v - from.getV0()) * (to.getV1() - to.getV0()) / (from.getV1() - from.getV0());
  }
}
