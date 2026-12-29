package slimeknights.mantle.platform.common;

import net.minecraft.world.entity.ai.attributes.Attribute;

/** Attribute which is either on or off */
public class BooleanAttribute extends Attribute {
  public BooleanAttribute(String descriptionId, boolean defaultValue) {
    super(descriptionId, defaultValue ? 1 : 0);
  }

  @Override
  public double sanitizeValue(double value) {
    return Double.isNaN(value) || value <= 0 ? 0 : 1;
  }
}
