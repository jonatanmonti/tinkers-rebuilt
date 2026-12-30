package slimeknights.mantle.mixin;

import slimeknights.mantle.platform.common.Clamp;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.function.TriConsumer;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Makes the stack ask the item for properties the game reads from components, for items that want it */
@Mixin(ItemStack.class)
public abstract class ItemStackBehaviorMixin implements ItemInstance {
  @Shadow
  public abstract Item getItem();
  @Shadow
  public abstract boolean isEmpty();

  private ItemStack mantle$self() {
    return (ItemStack)(Object)this;
  }

  private boolean mantle$custom() {
    return !isEmpty() && getItem().hasStackBehavior();
  }

  /** Not present in the stack class, overrides the default in the interface */
  @Override
  public int getMaxStackSize() {
    return mantle$custom() ? getItem().getMaxStackSize(mantle$self()) : ItemInstance.super.getMaxStackSize();
  }

  @Inject(method = "isDamageableItem", at = @At("HEAD"), cancellable = true)
  private void mantle$isDamageable(CallbackInfoReturnable<Boolean> cir) {
    if (mantle$custom()) {
      cir.setReturnValue(getItem().isDamageable(mantle$self()) && getItem().getMaxDamage(mantle$self()) > 0);
    }
  }

  @Inject(method = "getMaxDamage", at = @At("HEAD"), cancellable = true)
  private void mantle$getMaxDamage(CallbackInfoReturnable<Integer> cir) {
    if (mantle$custom()) {
      cir.setReturnValue(getItem().getMaxDamage(mantle$self()));
    }
  }

  @Inject(method = "getDamageValue", at = @At("HEAD"), cancellable = true)
  private void mantle$getDamage(CallbackInfoReturnable<Integer> cir) {
    if (mantle$custom()) {
      cir.setReturnValue(Clamp.clamp(getItem().getDamage(mantle$self()), 0, getItem().getMaxDamage(mantle$self())));
    }
  }

  @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
  private void mantle$setDamage(int value, CallbackInfo ci) {
    if (mantle$custom()) {
      getItem().setDamage(mantle$self(), value);
      ci.cancel();
    }
  }

  @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"), cancellable = true)
  private void mantle$damageItem(int amount, LivingEntity owner, EquipmentSlot slot, CallbackInfo ci) {
    if (mantle$custom()) {
      if (!owner.level().isClientSide() && !(owner instanceof Player player && player.hasInfiniteMaterials())) {
        Item item = getItem();
        item.damageItem(mantle$self(), amount, owner, entity -> entity.onEquippedItemBroken(mantle$self(), slot));
      }
      ci.cancel();
    }
  }

  @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
  private void mantle$damageItem(int amount, ServerLevel level, ServerPlayer player, Consumer<ItemStack> onBreak, CallbackInfo ci) {
    if (mantle$custom()) {
      if (player == null || !player.hasInfiniteMaterials()) {
        getItem().damageItem(mantle$self(), amount, player, entity -> onBreak.accept(mantle$self()));
      }
      ci.cancel();
    }
  }

  @Inject(method = "hurtWithoutBreaking", at = @At("HEAD"), cancellable = true)
  private void mantle$damageItem(int amount, Player player, CallbackInfo ci) {
    if (mantle$custom()) {
      if (player instanceof ServerPlayer && !player.hasInfiniteMaterials()) {
        getItem().damageItem(mantle$self(), amount, player, entity -> {});
      }
      ci.cancel();
    }
  }

  @Inject(method = "isEnchantable", at = @At("HEAD"), cancellable = true)
  private void mantle$isEnchantable(CallbackInfoReturnable<Boolean> cir) {
    if (mantle$custom()) {
      cir.setReturnValue(getItem().isEnchantable(mantle$self()));
    }
  }

  @Inject(method = "isValidRepairItem", at = @At("HEAD"), cancellable = true)
  private void mantle$isValidRepairItem(ItemStack repair, CallbackInfoReturnable<Boolean> cir) {
    if (mantle$custom()) {
      cir.setReturnValue(getItem().isValidRepairItem(mantle$self(), repair));
    }
  }

  @Inject(method = "getRarity", at = @At("HEAD"), cancellable = true)
  private void mantle$getRarity(CallbackInfoReturnable<Rarity> cir) {
    if (mantle$custom()) {
      cir.setReturnValue(getItem().getRarity(mantle$self()));
    }
  }

  @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V", at = @At("HEAD"), cancellable = true)
  private void mantle$attributes(EquipmentSlot slot, BiConsumer<Holder<Attribute>,AttributeModifier> consumer, CallbackInfo ci) {
    if (mantle$custom()) {
      getItem().getAttributeModifiers(slot, mantle$self()).forEach(consumer);
    }
  }

  @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V", at = @At("HEAD"), cancellable = true)
  private void mantle$attributes(EquipmentSlotGroup group, TriConsumer<Holder<Attribute>,AttributeModifier,ItemAttributeModifiers.Display> consumer, CallbackInfo ci) {
    // tools with stack behavior show their own attributes in the tooltip
    if (mantle$custom()) {
      ci.cancel();
    }
  }

  @Inject(method = "inventoryTick", at = @At("TAIL"))
  private void mantle$tick(Level level, Entity owner, EquipmentSlot slot, CallbackInfo ci) {
    if (!isEmpty()) {
      int index = -1;
      if (owner instanceof Player player && (slot == null || slot == EquipmentSlot.MAINHAND)) {
        var items = player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
          if (items.get(i) == mantle$self()) {
            index = i;
            break;
          }
        }
      }
      getItem().inventoryTick(mantle$self(), level, owner, index, slot == EquipmentSlot.MAINHAND);
    }
  }
}
