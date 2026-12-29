package slimeknights.mantle.platform.event.enchanting;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.Enchantment;
import slimeknights.mantle.platform.event.Event;

import javax.annotation.Nullable;

/** Fired to fetch the enchantment level for entity loot */
@Getter
public class EnchantedEntityLootEvent extends Event {
  private final Holder<Enchantment> enchantment;
  @Nullable
  private final Entity attacker;
  @Setter
  private int enchantmentLevel;

  public EnchantedEntityLootEvent(Holder<Enchantment> enchantment, @Nullable Entity attacker, int enchantmentLevel) {
    this.enchantment = enchantment;
    this.attacker = attacker;
    this.enchantmentLevel = enchantmentLevel;
  }
}
