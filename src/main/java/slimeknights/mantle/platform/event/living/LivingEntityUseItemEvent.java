package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.event.Event;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class LivingEntityUseItemEvent extends Event {
  private final LivingEntity entity;

  public LivingEntityUseItemEvent(LivingEntity entity) {
    this.entity = entity;
  }

  @Getter
  @Setter
  public static class Finish extends LivingEntityUseItemEvent {
    private final ItemStack item;
    private final int duration;
    private ItemStack resultStack;

    public Finish(LivingEntity entity, ItemStack item, int duration, ItemStack resultStack) {
      super(entity);
      this.item = item;
      this.duration = duration;
      this.resultStack = resultStack;
    }
  }

}
