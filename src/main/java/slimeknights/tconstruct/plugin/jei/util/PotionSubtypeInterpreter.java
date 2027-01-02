package slimeknights.tconstruct.plugin.jei.util;

import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.platform.legacy.PotionUtils;

/** Tells apart containers of the potion fluid by their potion */
public interface PotionSubtypeInterpreter<T> extends ISubtypeInterpreter<T> {
  /** Gets the tag with the potion */
  @Nullable
  CompoundTag getTag(T ingredient);

  @Nullable
  @Override
  default Object getSubtypeData(T ingredient, UidContext context) {
    CompoundTag tag = getTag(ingredient);
    if (tag == null) {
      return null;
    }
    StringBuilder builder = new StringBuilder(PotionUtils.getName(PotionUtils.getPotion(tag)));
    PotionUtils.getEffects(tag).forEach(effect -> builder.append(';').append(effect));
    return builder.toString();
  }
}
