package slimeknights.mantle.platform.common;

import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** Reads and writes stacks and text on NBT */
public class StackNbt {
  private StackNbt() {}

  /** Saves the stack on top of the passed tag */
  public static CompoundTag save(ItemStack stack, Provider registries, CompoundTag tag) {
    if (!stack.isEmpty()) {
      tag.merge((CompoundTag) ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow());
    }
    return tag;
  }

  /** Saves the stack to a new tag, empty if the stack is empty */
  public static CompoundTag save(ItemStack stack, Provider registries) {
    return save(stack, registries, new CompoundTag());
  }

  /** Reads a stack, giving empty if the tag is empty or invalid */
  public static ItemStack parse(Provider registries, CompoundTag tag) {
    if (tag.isEmpty() || !tag.contains("id")) {
      return ItemStack.EMPTY;
    }
    return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(ItemStack.EMPTY);
  }

  public static Tag saveText(Component text, Provider registries) {
    return ComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).getOrThrow();
  }

  @Nullable
  public static Component parseText(@Nullable Tag tag, Provider registries) {
    return tag == null ? null : ComponentSerialization.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(null);
  }

  /** Gets the item left in the grid after crafting */
  public static ItemStack craftingRemainder(ItemStack stack) {
    ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
    return remainder == null ? ItemStack.EMPTY : remainder.create();
  }
}
