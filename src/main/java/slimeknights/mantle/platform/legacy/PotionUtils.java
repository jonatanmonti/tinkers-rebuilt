package slimeknights.mantle.platform.legacy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Helpers for the potion in an item */
public class PotionUtils {
  private PotionUtils() {}

  /** Key used for the potion in fluid NBT */
  public static final String TAG_POTION = "Potion";

  /** Gets the potion from the given NBT, null if missing */
  @Nullable
  public static Holder<Potion> getPotion(@Nullable CompoundTag tag) {
    if (tag == null) {
      return null;
    }
    Identifier id = Identifier.tryParse(tag.getStringOr(TAG_POTION, ""));
    return id == null ? null : BuiltInRegistries.POTION.get(id).orElse(null);
  }

  /** Gets the effects of the potion in the given NBT */
  public static List<MobEffectInstance> getEffects(@Nullable CompoundTag tag) {
    Holder<Potion> potion = getPotion(tag);
    return potion == null ? List.of() : potion.value().getEffects();
  }

  public static PotionContents getContents(ItemStack stack) {
    return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
  }

  /** Gets the potion in the stack, null if it has none */
  @Nullable
  public static Holder<Potion> getPotion(ItemStack stack) {
    return getContents(stack).potion().orElse(null);
  }

  public static ItemStack setPotion(ItemStack stack, @Nullable Holder<Potion> potion) {
    if (potion == null) {
      stack.remove(DataComponents.POTION_CONTENTS);
    } else {
      stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
    }
    return stack;
  }

  public static int getColor(ItemStack stack) {
    return getContents(stack).getColor();
  }

  public static List<MobEffectInstance> getMobEffects(ItemStack stack) {
    List<MobEffectInstance> list = new ArrayList<>();
    getContents(stack).getAllEffects().forEach(list::add);
    return list;
  }
}
