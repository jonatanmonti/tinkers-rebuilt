package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.enchanting.EnchantedEntityLootEvent;
import slimeknights.mantle.platform.event.living.LootingLevelEvent;

/** Lets attributes and tools change the looting level */
@Mixin({EnchantedCountIncreaseFunction.class, LootItemRandomChanceWithEnchantedBonusCondition.class})
public class EntityLootEnchantmentMixin {
  @Shadow(remap = false) @Final
  private Holder<Enchantment> enchantment;

  @ModifyExpressionValue(method = {"run", "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I"))
  private int mantle$level(int level, @Local(argsOnly = true) LootContext context) {
    if (enchantment.is(Enchantments.LOOTING) && context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity target) {
      level = Platform.EVENT_BUS.post(new LootingLevelEvent(target, context.getOptional(LootContextParams.DAMAGE_SOURCE), level)).getLootingLevel();
    }
    return Platform.EVENT_BUS.post(new EnchantedEntityLootEvent(enchantment, context.getOptional(LootContextParams.ATTACKING_ENTITY), level)).getEnchantmentLevel();
  }
}
