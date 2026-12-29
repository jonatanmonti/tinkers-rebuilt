package slimeknights.mantle.platform.inject;

import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import slimeknights.mantle.platform.common.ItemAbility;
import slimeknights.mantle.platform.common.StackNbt;
import slimeknights.mantle.platform.legacy.Capability;
import slimeknights.mantle.platform.legacy.LazyOptional;

import javax.annotation.Nullable;

/** Tag, capability and tool action methods for item stacks. The tag lives in the custom data component. */
public interface StackExtension {
  private ItemStack self() {
    return (ItemStack) (Object) this;
  }

  /** Gets the live tag of this stack, or null if it has none. Changes to it apply to the stack, see {@code ItemStackMixin} for how copies are kept separate. */
  @Nullable
  default CompoundTag getTag() {
    CustomData data = self().get(DataComponents.CUSTOM_DATA);
    return data == null || data == CustomData.EMPTY ? null : data.tag;
  }

  default boolean hasTag() {
    CompoundTag tag = getTag();
    return tag != null && !tag.isEmpty();
  }

  default CompoundTag getOrCreateTag() {
    CompoundTag tag = getTag();
    if (tag == null) {
      tag = new CompoundTag();
      setTag(tag);
    }
    return tag;
  }

  /** Sets the tag without copying it */
  default void setTag(@Nullable CompoundTag tag) {
    if (tag == null) {
      self().remove(DataComponents.CUSTOM_DATA);
    } else {
      self().set(DataComponents.CUSTOM_DATA, new CustomData(tag));
    }
  }

  @Nullable
  default CompoundTag getTagElement(String key) {
    CompoundTag tag = getTag();
    return tag == null ? null : tag.getCompound(key).orElse(null);
  }

  default CompoundTag getOrCreateTagElement(String key) {
    CompoundTag tag = getOrCreateTag();
    CompoundTag child = tag.getCompound(key).orElse(null);
    if (child == null) {
      child = new CompoundTag();
      tag.put(key, child);
    }
    return child;
  }

  default void removeTagKey(String key) {
    CompoundTag tag = getTag();
    if (tag != null) {
      tag.remove(key);
      if (tag.isEmpty()) {
        setTag(null);
      }
    }
  }

  default <T> LazyOptional<T> getCapability(Capability<T> capability) {
    return Capability.get(self(), capability);
  }

  default boolean canPerformAction(ItemAbility action) {
    return self().getItem().canPerformAction(self(), action);
  }

  default boolean hasCraftingRemainingItem() {
    return self().getItem().hasCraftingRemainingItem(self());
  }

  default ItemStack getCraftingRemainingItem() {
    return self().getItem().getCraftingRemainingItem(self());
  }

  default boolean hasCustomHoverName() {
    return self().has(DataComponents.CUSTOM_NAME);
  }

  default ItemStack setHoverName(@Nullable Component name) {
    self().set(DataComponents.CUSTOM_NAME, name);
    return self();
  }

  default void resetHoverName() {
    self().remove(DataComponents.CUSTOM_NAME);
  }

  @Nullable
  default FoodProperties getFoodProperties(@Nullable LivingEntity entity) {
    return self().get(DataComponents.FOOD);
  }

  default String getDescriptionId() {
    return self().getItem().getDescriptionId(self());
  }

  default boolean makesPiglinsNeutral(LivingEntity wearer) {
    return self().getItem().makesPiglinsNeutral(self(), wearer);
  }

  default Multimap<Holder<Attribute>,AttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
    ImmutableMultimap.Builder<Holder<Attribute>,AttributeModifier> builder = ImmutableMultimap.builder();
    self().forEachModifier(slot, builder::put);
    return builder.build();
  }

  /** Saves the stack into the given tag */
  default CompoundTag save(CompoundTag tag) {
    return StackNbt.save(self(), slimeknights.mantle.client.SafeClientAccess.getRegistryAccess(), tag);
  }

  default InteractionResult onItemUseFirst(UseOnContext context) {
    return self().getItem().onItemUseFirst(self(), context);
  }

  default boolean doesSneakBypassUse(LevelReader level, BlockPos pos, Player player) {
    return self().isEmpty() || self().getItem().doesSneakBypassUse(self(), level, pos, player);
  }

  /** Gets the level of the enchantment, including levels added by the item */
  default int getEnchantmentLevel(Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
    return self().getItem().getEnchantmentLevel(self(), enchantment);
  }
}
