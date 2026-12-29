package slimeknights.mantle.platform.event.player;

import lombok.Getter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class AttackEntityEvent extends PlayerEvent implements ICancellableEvent {
  private final Entity target;
  private boolean canceled = false;

  @Override
  public boolean isCanceled() { return canceled; }

  @Override
  public void setCanceled(boolean canceled) { this.canceled = canceled; }

  public AttackEntityEvent(Player entity, Entity target) {
    super(entity);
    this.target = target;
  }
}
