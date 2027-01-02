package slimeknights.tconstruct.shared.block;

import slimeknights.mantle.platform.common.DyeColors;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.item.DyeColor;
import slimeknights.tconstruct.shared.block.ClearStainedGlassBlock.GlassColor;


import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ClearStainedGlassPaneBlock extends ClearGlassPaneBlock implements BeaconBeamBlock {

  private final GlassColor glassColor;
  public ClearStainedGlassPaneBlock(Properties builder, GlassColor glassColor) {
    super(builder);
    this.glassColor = glassColor;
  }

  @Override
  public int getColor() {
    return DyeColors.getTexture(this.glassColor.getDye());
  }
}
