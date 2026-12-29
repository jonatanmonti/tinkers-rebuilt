package slimeknights.mantle.platform.legacy;

import net.minecraft.sounds.SoundEvent;

/** Look and sound of an armor set, stats are up to the item */
public interface ArmorMaterial {
  String getName();

  SoundEvent getEquipSound();
}
