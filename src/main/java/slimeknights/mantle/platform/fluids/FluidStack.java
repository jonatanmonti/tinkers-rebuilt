package slimeknights.mantle.platform.fluids;

import slimeknights.mantle.client.SafeClientAccess;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.CompoundTag;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.platform.common.MutableDataComponentHolder;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/** Fluid with an amount in millibuckets and data components, the fluid counterpart of {@link net.minecraft.world.item.ItemStack} */
public final class FluidStack implements MutableDataComponentHolder {
  private static final Codec<Holder<Fluid>> HOLDER_CODEC = BuiltInRegistries.FLUID.holderByNameCodec();
  public static final Codec<FluidStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    HOLDER_CODEC.fieldOf("id").forGetter(FluidStack::getFluidHolder),
    ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidStack::getAmount),
    DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidStack::getComponentsPatch)
  ).apply(instance, FluidStack::new));
  public static final Codec<FluidStack> OPTIONAL_CODEC = ExtraCodecs.optionalEmptyMap(CODEC)
    .xmap(o -> o.orElse(FluidStack.EMPTY), s -> s.isEmpty() ? Optional.empty() : Optional.of(s));
  private static final StreamCodec<RegistryFriendlyByteBuf,Holder<Fluid>> HOLDER_STREAM = ByteBufCodecs.holderRegistry(Registries.FLUID);
  public static final StreamCodec<RegistryFriendlyByteBuf,FluidStack> OPTIONAL_STREAM_CODEC = StreamCodec.of((buffer, stack) -> {
    if (stack.isEmpty()) {
      buffer.writeVarInt(0);
    } else {
      buffer.writeVarInt(stack.getAmount());
      HOLDER_STREAM.encode(buffer, stack.getFluidHolder());
      DataComponentPatch.STREAM_CODEC.encode(buffer, stack.getComponentsPatch());
    }
  }, buffer -> {
    int amount = buffer.readVarInt();
    if (amount <= 0) {
      return FluidStack.EMPTY;
    }
    Holder<Fluid> fluid = HOLDER_STREAM.decode(buffer);
    return new FluidStack(fluid, amount, DataComponentPatch.STREAM_CODEC.decode(buffer));
  });
  public static final StreamCodec<RegistryFriendlyByteBuf,FluidStack> STREAM_CODEC = OPTIONAL_STREAM_CODEC.map(FluidStack::requireNonEmpty, FluidStack::requireNonEmpty);

  public static final FluidStack EMPTY = new FluidStack();

  private final Fluid fluid;
  private int amount;
  private final PatchedDataComponentMap components;

  private FluidStack() {
    this.fluid = Fluids.EMPTY;
    this.amount = 0;
    this.components = new PatchedDataComponentMap(DataComponentMap.EMPTY);
  }

  private FluidStack(Fluid fluid, int amount, PatchedDataComponentMap components) {
    this.fluid = fluid;
    this.amount = amount;
    this.components = components;
  }

  public FluidStack(Fluid fluid, int amount) {
    this(fluid, amount, new PatchedDataComponentMap(DataComponentMap.EMPTY));
  }

  public FluidStack(Holder<Fluid> fluid, int amount) {
    this(fluid.value(), amount);
  }

  public FluidStack(Holder<Fluid> fluid, int amount, DataComponentPatch patch) {
    this(fluid.value(), amount, PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, patch));
  }

  private static FluidStack requireNonEmpty(FluidStack stack) {
    if (stack.isEmpty()) {
      throw new IllegalStateException("Empty FluidStack not allowed");
    }
    return stack;
  }

  public boolean isEmpty() {
    return this == EMPTY || fluid == Fluids.EMPTY || amount <= 0;
  }

  public Fluid getFluid() {
    return isEmpty() ? Fluids.EMPTY : fluid;
  }

  public Holder<Fluid> getFluidHolder() {
    return getFluid().builtInRegistryHolder();
  }

  public FluidType getFluidType() {
    return FluidType.of(getFluid());
  }

  public int getAmount() {
    return isEmpty() ? 0 : amount;
  }

  public void setAmount(int amount) {
    if (this != EMPTY) {
      this.amount = amount;
    }
  }

  public void grow(int amount) {
    setAmount(this.amount + amount);
  }

  public void shrink(int amount) {
    grow(-amount);
  }

  public void limitSize(int amount) {
    if (!isEmpty() && this.amount > amount) {
      setAmount(amount);
    }
  }

  public FluidStack split(int amount) {
    int taken = Math.min(amount, this.amount);
    FluidStack result = copyWithAmount(taken);
    shrink(taken);
    return result;
  }

  public FluidStack copy() {
    return isEmpty() ? EMPTY : new FluidStack(fluid, amount, components.copy());
  }

  public FluidStack copyWithAmount(int amount) {
    if (isEmpty() || amount <= 0) {
      return EMPTY;
    }
    return new FluidStack(fluid, amount, components.copy());
  }

  public boolean is(Fluid fluid) { return getFluid() == fluid; }
  public boolean is(TagKey<Fluid> tag) { return getFluidHolder().is(tag); }
  public boolean is(HolderSet<Fluid> set) { return set.contains(getFluidHolder()); }
  public boolean is(Predicate<Holder<Fluid>> predicate) { return predicate.test(getFluidHolder()); }

  public Component getHoverName() {
    return getFluidType().getDescription(this);
  }

  public String getDescriptionId() {
    return getFluidType().getDescriptionId(this);
  }

  /* Components */

  @Override
  public DataComponentMap getComponents() {
    return isEmpty() ? DataComponentMap.EMPTY : components;
  }

  public DataComponentPatch getComponentsPatch() {
    return isEmpty() ? DataComponentPatch.EMPTY : components.asPatch();
  }

  public boolean isComponentsPatchEmpty() {
    return getComponentsPatch().isEmpty();
  }

  @Nullable
  @Override
  public <T> T set(DataComponentType<T> type, @Nullable T value) {
    return this == EMPTY ? null : components.set(type, value);
  }

  @Nullable
  @Override
  public <T> T remove(DataComponentType<? extends T> type) {
    return this == EMPTY ? null : components.remove(type);
  }

  @Override
  public void applyComponents(DataComponentPatch patch) {
    if (this != EMPTY) {
      components.applyPatch(patch);
    }
  }

  @Override
  public void applyComponents(DataComponentMap map) {
    if (this != EMPTY) {
      components.setAll(map);
    }
  }

  /* Comparing */

  public static boolean matches(FluidStack first, FluidStack second) {
    return first == second || first.getAmount() == second.getAmount() && isSameFluidSameComponents(first, second);
  }

  public static boolean isSameFluid(FluidStack first, FluidStack second) {
    return first.getFluid() == second.getFluid();
  }

  public static boolean isSameFluidSameComponents(FluidStack first, FluidStack second) {
    if (!isSameFluid(first, second)) {
      return false;
    }
    return first.isEmpty() && second.isEmpty() || Objects.equals(first.components, second.components);
  }

  public static int hashFluidAndComponents(@Nullable FluidStack stack) {
    return stack == null ? 0 : 31 * (31 + stack.getFluid().hashCode()) + stack.getComponents().hashCode();
  }

  @Override
  public String toString() {
    return getAmount() + " " + getFluid();
  }

  /* Tag based methods, the tag is in the custom data component */

  public FluidStack(FluidStack stack, int amount) {
    this(stack.getFluidHolder(), amount, stack.getComponentsPatch());
  }

  public FluidStack(Fluid fluid, int amount, @Nullable CompoundTag tag) {
    this(fluid, amount);
    if (tag != null) {
      setTag(tag.copy());
    }
  }

  @Nullable
  public CompoundTag getTag() {
    CustomData data = get(DataComponents.CUSTOM_DATA);
    return data == null ? null : data.copyTag();
  }

  public boolean hasTag() {
    return has(DataComponents.CUSTOM_DATA);
  }

  public void setTag(@Nullable CompoundTag tag) {
    if (tag == null || tag.isEmpty()) {
      remove(DataComponents.CUSTOM_DATA);
    } else {
      set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
  }

  /** Checks if the fluid and components match, ignoring the amount */
  public boolean isFluidEqual(FluidStack other) {
    return isSameFluidSameComponents(this, other);
  }

  public Component getDisplayName() {
    return getHoverName();
  }

  public CompoundTag writeToNBT(CompoundTag nbt) {
    if (!isEmpty()) {
      nbt.merge((CompoundTag) CODEC.encodeStart(SafeClientAccess.getRegistryAccess().createSerializationContext(NbtOps.INSTANCE), this).getOrThrow());
    }
    return nbt;
  }

  public static FluidStack loadFluidStackFromNBT(@Nullable CompoundTag nbt) {
    if (nbt == null || nbt.isEmpty()) {
      return EMPTY;
    }
    return CODEC.parse(SafeClientAccess.getRegistryAccess().createSerializationContext(NbtOps.INSTANCE), nbt).result().orElse(EMPTY);
  }

  public void writeToPacket(RegistryFriendlyByteBuf buffer) {
    OPTIONAL_STREAM_CODEC.encode(buffer, this);
  }

  public static FluidStack readFromPacket(RegistryFriendlyByteBuf buffer) {
    return OPTIONAL_STREAM_CODEC.decode(buffer);
  }

  public static boolean areFluidStackTagsEqual(FluidStack first, FluidStack second) {
    return java.util.Objects.equals(first.components.asPatch(), second.components.asPatch());
  }
}
