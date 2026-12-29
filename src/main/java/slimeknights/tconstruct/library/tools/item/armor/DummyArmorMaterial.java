package slimeknights.tconstruct.library.tools.item.armor;

import net.minecraft.world.item.equipment.ArmorType;
import slimeknights.mantle.platform.legacy.EmptyIngredient;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import slimeknights.mantle.platform.legacy.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.registration.object.IdAwareObject;

/** Armor material that returns 0 except for name, since we bypass all the usages */
@RequiredArgsConstructor
@Getter
public class DummyArmorMaterial implements ArmorMaterial, IdAwareObject {
  private final Identifier id;
  private final SoundEvent equipSound;

  @Override
  public String getName() {
    return id.toString();
  }


}
