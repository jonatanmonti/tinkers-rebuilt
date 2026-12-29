package slimeknights.mantle.registration.holder;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import com.mojang.serialization.MapCodec;
import slimeknights.mantle.platform.registries.DeferredHolder;

/** {@link DeferredHolder} for a {@link LootItemFunctionType}. */
public class DeferredLootFunction<T extends LootItemFunction> extends DeferredHolder<MapCodec<? extends LootItemFunction>,MapCodec<T>> {
  protected DeferredLootFunction(ResourceKey<MapCodec<? extends LootItemFunction>> key) {
    super(key);
  }

  /** Creates a new instance for the given resource location */
  public static <T extends LootItemFunction> DeferredLootFunction<T> createType(Identifier key) {
    return createType(ResourceKey.create(Registries.LOOT_FUNCTION_TYPE, key));
  }

  /** Creates a new instance for the given resource key */
  public static <T extends LootItemFunction> DeferredLootFunction<T> createType(ResourceKey<MapCodec<? extends LootItemFunction>> key) {
    return new DeferredLootFunction<>(key);
  }
}
