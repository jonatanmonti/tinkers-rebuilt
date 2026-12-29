package slimeknights.mantle.platform.legacy;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.living.LootingLevelEvent;

/** Loot context no longer knows the looting level, each function computes it from the attacker */
public class LootHelper {
  private LootHelper() {}

  /** Gets the looting level for the given attacker, including modifiers */
  public static int getLooting(LivingEntity target, LivingEntity attacker, DamageSource source) {
    ItemStack weapon = source.getWeaponItem() != null ? source.getWeaponItem() : attacker.getMainHandItem();
    return Platform.EVENT_BUS.post(new LootingLevelEvent(target, source, weapon.getEnchantmentLevel(EnchantmentUtil.get(Enchantments.LOOTING)))).getLootingLevel();
  }

  /** Gets the looting level for the given context, including modifiers */
  public static int getLooting(LootContext context) {
    if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity target)) {
      return 0;
    }
    DamageSource source = context.getOptional(LootContextParams.DAMAGE_SOURCE);
    int level = 0;
    if (context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity attacker) {
      ItemStack weapon = source != null && source.getWeaponItem() != null ? source.getWeaponItem() : attacker.getMainHandItem();
      level = weapon.getEnchantmentLevel(EnchantmentUtil.get(Enchantments.LOOTING));
    }
    return Platform.EVENT_BUS.post(new LootingLevelEvent(target, source, level)).getLootingLevel();
  }
}
