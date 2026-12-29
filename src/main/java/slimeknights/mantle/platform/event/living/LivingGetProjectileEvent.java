package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.event.Event;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
@Setter
public class LivingGetProjectileEvent extends LivingEvent {
  private final ItemStack projectileWeaponItemStack;
  private ItemStack projectileItemStack;

  public LivingGetProjectileEvent(LivingEntity entity, ItemStack projectileWeaponItemStack, ItemStack projectileItemStack) {
    super(entity);
    this.projectileWeaponItemStack = projectileWeaponItemStack;
    this.projectileItemStack = projectileItemStack;
  }
}
