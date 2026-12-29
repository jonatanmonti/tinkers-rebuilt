package slimeknights.mantle.platform.common;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/** Ranged attribute where the value is a percentage */
public class PercentageAttribute extends RangedAttribute {
  public PercentageAttribute(String descriptionId, double defaultValue, double min, double max) {
    super(descriptionId, defaultValue, min, max);
  }
}
