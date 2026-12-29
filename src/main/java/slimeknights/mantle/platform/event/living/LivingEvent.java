package slimeknights.mantle.platform.event.living;

import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class LivingEvent extends Event {
  private final LivingEntity entity;

  public LivingEvent(LivingEntity entity) {
    this.entity = entity;
  }

  public static class LivingTickEvent extends LivingEvent implements ICancellableEvent {
    private boolean canceled = false;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public LivingTickEvent(LivingEntity entity) {
      super(entity);
    }
  }

  public static class LivingJumpEvent extends LivingEvent {

    public LivingJumpEvent(LivingEntity entity) {
      super(entity);
    }
  }

  @Getter
  @Setter
  public static class LivingVisibilityEvent extends LivingEvent {
    private double visibilityModifier;
    private final @Nullable Entity lookingEntity;

    public LivingVisibilityEvent(LivingEntity entity, double visibilityModifier, @Nullable Entity lookingEntity) {
      super(entity);
      this.visibilityModifier = visibilityModifier;
      this.lookingEntity = lookingEntity;
    }

    public void modifyVisibility(double modifier) { visibilityModifier *= modifier; }
  }

}
