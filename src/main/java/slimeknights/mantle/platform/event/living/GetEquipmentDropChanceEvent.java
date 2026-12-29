package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.Event;

/** Fired to fetch the chance of a mob dropping its equipment */
@Getter
public class GetEquipmentDropChanceEvent extends Event {
  private final LivingEntity entity;
  private final DamageSource killingBlow;
  private final EquipmentSlot slot;
  private final boolean preserved;
  @Setter
  private float chance;

  public GetEquipmentDropChanceEvent(LivingEntity entity, DamageSource killingBlow, EquipmentSlot slot, boolean preserved, float chance) {
    this.entity = entity;
    this.killingBlow = killingBlow;
    this.slot = slot;
    this.preserved = preserved;
    this.chance = chance;
  }
}
