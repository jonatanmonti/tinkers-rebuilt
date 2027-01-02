package slimeknights.tconstruct.library.client.model;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.platform.legacy.ResourceColorManager;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.tools.item.ModifierCrystalItem;

/** Color of the modifier in a modifier crystal */
public class ModifierTintSource implements ItemTintSource {
  public static final ModifierTintSource INSTANCE = new ModifierTintSource();
  public static final MapCodec<ModifierTintSource> MAP_CODEC = MapCodec.unit(INSTANCE);

  private ModifierTintSource() {}

  @Override
  public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
    ModifierId modifier = ModifierCrystalItem.getModifier(stack);
    return modifier == null ? -1 : 0xFF000000 | ResourceColorManager.getColor(net.minecraft.util.Util.makeDescriptionId("modifier", modifier));
  }

  @Override
  public MapCodec<ModifierTintSource> type() {
    return MAP_CODEC;
  }
}
