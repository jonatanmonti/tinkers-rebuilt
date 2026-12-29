package slimeknights.mantle.platform.legacy;

import net.minecraft.world.item.Item;

/** Base class for tools */
public class TieredItem extends Item {
  public TieredItem(Tier tier, Properties properties) {
    super(properties);
  }
}
