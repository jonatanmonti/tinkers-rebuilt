package slimeknights.mantle.platform.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/** {@link DeferredHolder} for {@link Block} */
public class DeferredBlock<T extends Block> extends DeferredHolder<Block,T> implements ItemLike {
  protected DeferredBlock(ResourceKey<Block> key) {
    super(key);
  }

  public static <T extends Block> DeferredBlock<T> createBlock(Identifier key) {
    return createBlock(ResourceKey.create(Registries.BLOCK, key));
  }

  public static <T extends Block> DeferredBlock<T> createBlock(ResourceKey<Block> key) {
    return new DeferredBlock<>(key);
  }

  @Override
  public Item asItem() {
    return get().asItem();
  }

  public ItemStack toStack() {
    return new ItemStack(asItem());
  }

  public ItemStack toStack(int count) {
    return new ItemStack(asItem(), count);
  }
}
