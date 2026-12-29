package slimeknights.mantle.platform.inject;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import slimeknights.mantle.platform.common.ItemAbility;
import slimeknights.mantle.platform.common.StackNbt;
import slimeknights.mantle.platform.legacy.ICapabilityProvider;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Consumer;

/** Stack sensitive item behavior which vanilla handles through components. The mixins call these for items that ask for it with {@link #hasStackBehavior()}. */
public interface ItemExtension {
  private Item self() {
    return (Item) (Object) this;
  }

  /** If true, the mixins query the stack sensitive methods in this interface instead of the components */
  default boolean hasStackBehavior() {
    return false;
  }

  /* Durability */

  default int getMaxStackSize(ItemStack stack) {
    return stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
  }

  default boolean canBeDepleted() {
    return self().components().has(DataComponents.MAX_DAMAGE);
  }

  default boolean isDamageable(ItemStack stack) {
    return canBeDepleted();
  }

  default int getMaxDamage(ItemStack stack) {
    return stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
  }

  default int getDamage(ItemStack stack) {
    return stack.getOrDefault(DataComponents.DAMAGE, 0);
  }

  default void setDamage(ItemStack stack, int damage) {
    stack.set(DataComponents.DAMAGE, Math.max(0, damage));
  }

  default <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T damager, Consumer<T> onBroken) {
    return amount;
  }

  default boolean isRepairable(ItemStack stack) {
    return stack.has(DataComponents.REPAIRABLE);
  }

  default boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
    net.minecraft.world.item.enchantment.Repairable repairable = toRepair.get(DataComponents.REPAIRABLE);
    return repairable != null && repairable.isValidRepairItem(repair);
  }

  /* Enchantments */

  default boolean isEnchantable(ItemStack stack) {
    return stack.has(DataComponents.ENCHANTABLE);
  }

  default int getEnchantmentValue() {
    return 0;
  }

  default boolean isBookEnchantable(ItemStack stack, ItemStack book) {
    return true;
  }

  default boolean canApplyAtEnchantingTable(ItemStack stack, Holder<Enchantment> enchantment) {
    return enchantment.value().isPrimaryItem(stack);
  }

  default int getEnchantmentLevel(ItemStack stack, Holder<Enchantment> enchantment) {
    return stack.getEnchantments().getLevel(enchantment);
  }

  @Nullable
  default Map<Holder<Enchantment>,Integer> getAllEnchantments(ItemStack stack) {
    return null;
  }

  /* Display */

  default Rarity getRarity(ItemStack stack) {
    return stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
  }

  default int getDefaultTooltipHideFlags(ItemStack stack) {
    return 0;
  }

  default String getDescriptionId(ItemStack stack) {
    return self().getDescriptionId();
  }

  default boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
    return !oldStack.equals(newStack);
  }

  default boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
    return !ItemStack.isSameItemSameComponents(oldStack, newStack);
  }

  /* Loading */

  /** Provider for the capabilities on this stack, created every time the stack is queried */
  @Nullable
  default ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
    return null;
  }

  default void verifyTagAfterLoad(CompoundTag nbt) {}

  /* Equipment */

  default boolean canPerformAction(ItemStack stack, ItemAbility action) {
    return slimeknights.mantle.platform.common.ItemAbilities.vanillaCanPerform(stack, action);
  }

  @Nullable
  default EquipmentSlot getEquipmentSlot(ItemStack stack) {
    Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
    return equippable == null ? null : equippable.slot();
  }

  default Multimap<Holder<Attribute>,AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
    return ImmutableMultimap.of();
  }

  default boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
    return stack.is(net.minecraft.tags.ItemTags.PIGLIN_SAFE_ARMOR);
  }

  default boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
    return stack.is(net.minecraft.world.item.Items.LEATHER_BOOTS);
  }

  default boolean isEnderMask(ItemStack stack, Player player, Enderman enderman) {
    return stack.is(net.minecraft.tags.ItemTags.GAZE_DISGUISE_EQUIPMENT);
  }

  default boolean canElytraFly(ItemStack stack, LivingEntity entity) {
    return false;
  }

  default boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
    return false;
  }

  /* Usage */

  /** Ticks the item, called on both sides unlike the vanilla method. Slot is -1 for equipment */
  default void inventoryTick(ItemStack stack, Level level, Entity entity, int itemSlot, boolean isSelected) {}

  default InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
    return InteractionResult.PASS;
  }

  default boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
    return false;
  }

  default boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
    return false;
  }

  default boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, BlockPos pos, Player player) {
    return false;
  }

  default boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
    return stack.has(DataComponents.WEAPON) && stack.get(DataComponents.WEAPON).disableBlockingForSeconds() > 0;
  }

  default void onStopUsing(ItemStack stack, LivingEntity entity, int timeLeft) {}

  default boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
    return ItemStack.isSameItem(oldStack, newStack);
  }

  default boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot) {
    return false;
  }

  /* Crafting */

  default boolean hasCraftingRemainingItem(ItemStack stack) {
    return self().getCraftingRemainder() != null;
  }

  default ItemStack getCraftingRemainingItem(ItemStack stack) {
    return StackNbt.craftingRemainder(stack);
  }

  /* Item entity */

  default boolean hasCustomEntity(ItemStack stack) {
    return false;
  }

  @Nullable
  default Entity createEntity(Level level, Entity original, ItemStack stack) {
    return null;
  }
}
