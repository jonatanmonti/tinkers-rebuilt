package slimeknights.mantle.registration.deferred;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.mojang.serialization.MapCodec;
import slimeknights.mantle.platform.registries.DeferredHolder;
import slimeknights.mantle.platform.registries.DeferredRegister;

/** {@link DeferredRegister} for {@link MapCodec<? extends LootItemCondition>}, providing a non-supplier register method. */
public class LootConditionDeferredRegister extends DeferredRegister<MapCodec<? extends LootItemCondition>> {
  public LootConditionDeferredRegister(String namespace) {
    super(Registries.LOOT_CONDITION_TYPE, namespace);
  }

  /** Registers a loot condition from the given codec */
  public DeferredHolder<MapCodec<? extends LootItemCondition>, MapCodec<? extends LootItemCondition>> register(String name, MapCodec<? extends LootItemCondition> codec) {
    return register(name, () -> codec);
  }
}
