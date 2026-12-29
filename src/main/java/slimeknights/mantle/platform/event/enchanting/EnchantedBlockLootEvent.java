package slimeknights.mantle.platform.event.enchanting;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.Enchantment;
import slimeknights.mantle.platform.event.Event;

import javax.annotation.Nullable;

/** Fired to fetch the enchantment level for block loot */
@Getter
public class EnchantedBlockLootEvent extends Event {
  private final Holder<Enchantment> enchantment;
  @Nullable
  private final Entity entity;
  @Setter
  private int enchantmentLevel;

  public EnchantedBlockLootEvent(Holder<Enchantment> enchantment, @Nullable Entity entity, int enchantmentLevel) {
    this.enchantment = enchantment;
    this.entity = entity;
    this.enchantmentLevel = enchantmentLevel;
  }
}
