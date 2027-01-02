package slimeknights.mantle.platform.legacy;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.platform.Platform;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;

/** Holds all capabilities attached to an entity or stack */
public class CapabilityDispatcher implements ICapabilityProvider {
  private static final String TAG_CAPABILITIES = "mantle:capabilities";

  private final Map<Identifier,ICapabilityProvider> capabilities;
  private CapabilityDispatcher(Map<Identifier,ICapabilityProvider> capabilities) {
    this.capabilities = capabilities;
  }

  /** Creates the capabilities for the given entity */
  public static CapabilityDispatcher gather(Entity entity) {
    AttachCapabilitiesEvent<Entity> event = Platform.EVENT_BUS.post(new AttachCapabilitiesEvent<>(entity));
    return new CapabilityDispatcher(event.getCapabilities());
  }

  /** Creates the capabilities for the given stack */
  public static CapabilityDispatcher gather(ItemStack stack) {
    AttachCapabilitiesEvent<ItemStack> event = Platform.EVENT_BUS.post(new AttachCapabilitiesEvent<>(stack));
    return new CapabilityDispatcher(event.getCapabilities());
  }

  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
    for (ICapabilityProvider provider : capabilities.values()) {
      LazyOptional<T> optional = provider.getCapability(capability, side);
      if (optional.isPresent()) {
        return optional;
      }
    }
    return LazyOptional.empty();
  }

  /** Saves all serializable capabilities */
  public CompoundTag serializeNBT() {
    CompoundTag tag = new CompoundTag();
    for (Entry<Identifier,ICapabilityProvider> entry : capabilities.entrySet()) {
      if (entry.getValue() instanceof INBTSerializable<?> serializable) {
        tag.put(entry.getKey().toString(), serializable.serializeNBT());
      }
    }
    return tag;
  }

  /** Loads all serializable capabilities */
  @SuppressWarnings("unchecked")
  public void deserializeNBT(CompoundTag tag) {
    for (Entry<Identifier,ICapabilityProvider> entry : capabilities.entrySet()) {
      Tag child = tag.get(entry.getKey().toString());
      if (child != null && entry.getValue() instanceof INBTSerializable<?> serializable) {
        try {
          ((INBTSerializable<Tag>) serializable).deserializeNBT(child);
        } catch (ClassCastException e) {
          Mantle.logger.error("Wrong tag type for capability {}", entry.getKey(), e);
        }
      }
    }
  }

  public void save(ValueOutput output) {
    CompoundTag tag = serializeNBT();
    if (!tag.isEmpty()) {
      output.store(TAG_CAPABILITIES, CompoundTag.CODEC, tag);
    }
  }

  /** Loads from the input, only creating the capabilities if there is data for them */
  public static void load(ValueInput input, Supplier<CapabilityDispatcher> getter) {
    input.read(TAG_CAPABILITIES, CompoundTag.CODEC).ifPresent(tag -> getter.get().deserializeNBT(tag));
  }
}
