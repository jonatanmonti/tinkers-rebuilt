package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.enchanting.EnchantedBlockLootEvent;

/** Lets attributes change the fortune level */
@Mixin({ApplyBonusCount.class, BonusLevelTableCondition.class})
public class BlockLootEnchantmentMixin {
  @Shadow(remap = false) @Final
  private Holder<Enchantment> enchantment;

  @ModifyExpressionValue(method = {"run", "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemInstance;)I"))
  private int mantle$level(int level, @Local(argsOnly = true) LootContext context) {
    return Platform.EVENT_BUS.post(new EnchantedBlockLootEvent(enchantment, context.getOptional(LootContextParams.THIS_ENTITY), level)).getEnchantmentLevel();
  }
}
