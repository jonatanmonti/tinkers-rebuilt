package slimeknights.tconstruct.tools.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.component.DamageResistant;
import slimeknights.mantle.item.tooltip.TooltipItem;

public class DragonScaleItem extends TooltipItem {
  public DragonScaleItem(Properties properties) {
    super(properties);
  }

  /** Makes the dropped item immune to explosions */
  public static Properties explosionResistant(Properties properties) {
    return properties.delayedComponent(DataComponents.DAMAGE_RESISTANT, context -> new DamageResistant(context.getOrThrow(DamageTypeTags.IS_EXPLOSION)));
  }
}
