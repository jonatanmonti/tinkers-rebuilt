package slimeknights.mantle.mixin.inject;

import slimeknights.mantle.platform.inject.CustomEffect;
import javax.annotation.Nullable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import slimeknights.mantle.platform.inject.EffectExtension;

import java.util.List;

@Mixin(MobEffectInstance.class)
public class MobEffectInstanceExtensionMixin implements EffectExtension {
  /** Items curing this effect, null for just milk. Not saved to disk. Effects are created before items exist, so milk cannot be fetched here */
  @Unique
  @Nullable
  private List<Item> mantle$curativeItems;

  @Override
  public void setCurativeItems(List<ItemStack> items) {
    this.mantle$curativeItems = items.stream().map(ItemStack::getItem).toList();
  }

  @Override
  public boolean isCurativeItem(ItemStack stack) {
    return getCurativeItems().stream().anyMatch(item -> item.is(stack.getItem()));
  }

  @Override
  public List<ItemStack> getCurativeItems() {
    if (this.mantle$curativeItems == null && ((MobEffectInstance)(Object)this).getEffect().value() instanceof CustomEffect custom) {
      List<ItemStack> items = custom.getCurativeItems();
      if (items != null) {
        return items;
      }
    }
    return (this.mantle$curativeItems == null ? List.of(Items.MILK_BUCKET) : this.mantle$curativeItems).stream().map(ItemStack::new).toList();
  }
}
