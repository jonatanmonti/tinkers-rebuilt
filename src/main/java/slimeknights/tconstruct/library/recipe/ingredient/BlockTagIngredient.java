package slimeknights.tconstruct.library.recipe.ingredient;

import slimeknights.mantle.network.codec.StreamableCodec;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import lombok.RequiredArgsConstructor;
import slimeknights.mantle.data.loadable.Loadables;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.util.RegistryHelper;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.platform.legacy.IngredientLoadable;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.TConstruct;
import slimeknights.mantle.platform.legacy.AbstractIngredient;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.codec.LoadableMapCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.mojang.serialization.MapCodec;
/** Item ingredient matching items with a block form in the given tag */
@RequiredArgsConstructor
public class BlockTagIngredient extends AbstractIngredient {
  public static final Identifier ID = TConstruct.getResource("block_tag");
  public static final RecordLoadable<BlockTagIngredient> LOADER = RecordLoadable.create(Loadables.BLOCK_TAG.requiredField("tag", i -> i.tag), BlockTagIngredient::new);
  public static final IngredientType<BlockTagIngredient> TYPE = new IngredientType<>(new LoadableMapCodec<>(LOADER), new StreamableCodec<>(LOADER));

  private final TagKey<Block> tag;

  @Override
  public boolean test(ItemStack stack) {
    return stack.getItem() instanceof BlockItem item && item.getBlock().builtInRegistryHolder().is(tag);
  }

  @Override
  public boolean isSimple() {
    return true;
  }

  @Override
  protected Stream<ItemStack> findItems() {
    return RegistryHelper.getTagValueStream(BuiltInRegistries.BLOCK, tag).map(Block::asItem).filter(item -> item != Items.AIR).distinct().map(ItemStack::new);
  }

  @Override
  public IngredientType<?> getType() {
    return TYPE;
  }
}
