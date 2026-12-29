package slimeknights.mantle.platform.inject;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.fluids.FluidStack;

import javax.annotation.Nullable;

/** Stack and registry helpers for buffers */
public interface BufferExtension {
  private RegistryFriendlyByteBuf self() {
    return (RegistryFriendlyByteBuf) (Object) this;
  }

  default ItemStack readItem() {
    return ItemStack.OPTIONAL_STREAM_CODEC.decode(self());
  }

  default void writeItem(ItemStack stack) {
    ItemStack.OPTIONAL_STREAM_CODEC.encode(self(), stack);
  }

  default FluidStack readFluidStack() {
    return FluidStack.OPTIONAL_STREAM_CODEC.decode(self());
  }

  default void writeFluidStack(FluidStack stack) {
    FluidStack.OPTIONAL_STREAM_CODEC.encode(self(), stack);
  }

  default <T> void writeId(Registry<T> registry, T value) {
    self().writeVarInt(registry.getId(value));
  }

  @Nullable
  default <T> T readById(Registry<T> registry) {
    return registry.byId(self().readVarInt());
  }

  @Nullable
  default CompoundTag readAnySizeNbt() {
    return (CompoundTag) self().readNbt(NbtAccounter.unlimitedHeap());
  }
}
