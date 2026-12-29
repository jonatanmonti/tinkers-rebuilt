package slimeknights.mantle.platform.inject;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Removed helpers for living entities */
public interface LivingExtension {
  private LivingEntity self() {
    return (LivingEntity) (Object) this;
  }

  default void broadcastBreakEvent(EquipmentSlot slot) {
    self().onEquippedItemBroken(self().getItemBySlot(slot), slot);
  }

  default void broadcastBreakEvent(InteractionHand hand) {
    broadcastBreakEvent(hand.asEquipmentSlot());
  }

  default Iterable<ItemStack> getArmorSlots() {
    return List.of(self().getItemBySlot(EquipmentSlot.FEET), self().getItemBySlot(EquipmentSlot.LEGS), self().getItemBySlot(EquipmentSlot.CHEST), self().getItemBySlot(EquipmentSlot.HEAD));
  }

  /** Old swing signature, animation comes from the held item */
  default void swing(InteractionHand hand, boolean updateSelf) {
    self().swing(hand, self().getItemInHand(hand).getOrDefault(DataComponents.INTERACT_ANIMATION, SwingAnimation.DEFAULT), updateSelf);
  }

  /** Knockback with no particular source */
  default void knockback(double strength, double x, double z) {
    self().knockback(strength, x, z, self().damageSources().generic(), 0);
  }

  default boolean randomTeleport(double x, double y, double z, boolean particles) {
    return self().randomTeleport(x, y, z, particles, state -> false);
  }

  /** Removes all effects cured by the given item */
  default boolean curePotionEffects(ItemStack stack) {
    boolean removed = false;
    for (MobEffectInstance instance : List.copyOf(self().getActiveEffects())) {
      if (instance.isCurativeItem(stack)) {
        removed |= self().removeEffect(instance.getEffect());
      }
    }
    return removed;
  }

  default void swing(InteractionHand hand) {
    swing(hand, false);
  }
}
