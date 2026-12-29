package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.event.Event;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class LivingEquipmentChangeEvent extends LivingEvent {
  private final EquipmentSlot slot;
  private final ItemStack from;
  private final ItemStack to;

  public LivingEquipmentChangeEvent(LivingEntity entity, EquipmentSlot slot, ItemStack from, ItemStack to) {
    super(entity);
    this.slot = slot;
    this.from = from;
    this.to = to;
  }
}
