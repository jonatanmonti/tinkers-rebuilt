package slimeknights.mantle.registration.deferred;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import com.mojang.serialization.MapCodec;
import slimeknights.mantle.platform.registries.DeferredHolder;
import slimeknights.mantle.platform.registries.DeferredRegister;

/** {@link DeferredRegister} for {@link MapCodec<? extends LootPoolEntryContainer>}, providing a non-supplier register method. */
public class LootEntryDeferredRegister extends DeferredRegister<MapCodec<? extends LootPoolEntryContainer>> {
  public LootEntryDeferredRegister(String namespace) {
    super(Registries.LOOT_POOL_ENTRY_TYPE, namespace);
  }

  /** Registers a loot condition from the given codec */
  public DeferredHolder<MapCodec<? extends LootPoolEntryContainer>, MapCodec<? extends LootPoolEntryContainer>> register(String name, MapCodec<? extends LootPoolEntryContainer> codec) {
    return register(name, () -> codec);
  }
}
