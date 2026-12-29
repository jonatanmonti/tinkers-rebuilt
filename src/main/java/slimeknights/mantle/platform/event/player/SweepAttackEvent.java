package slimeknights.mantle.platform.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.platform.event.CancellableEvent;

/** Fired when a player attacks to determine if it sweeps */
@Getter
public class SweepAttackEvent extends CancellableEvent {
  private final Player entity;
  private final Entity target;
  private final boolean vanillaSweep;
  @Setter
  private boolean sweeping;

  public SweepAttackEvent(Player entity, Entity target, boolean vanillaSweep, boolean sweeping) {
    this.entity = entity;
    this.target = target;
    this.vanillaSweep = vanillaSweep;
    this.sweeping = sweeping;
  }
}
