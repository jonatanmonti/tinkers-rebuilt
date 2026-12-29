package slimeknights.mantle.platform.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class PlayerEvent extends Event {
  private final Player entity;

  public PlayerEvent(Player entity) {
    this.entity = entity;
  }

  @Getter
  public static class StartTracking extends PlayerEvent {
    private final Entity target;

    public StartTracking(Player entity, Entity target) {
      super(entity);
      this.target = target;
    }
  }

  @Getter
  @Setter
  public static class BreakSpeed extends PlayerEvent implements ICancellableEvent {
    private final BlockState state;
    private final float originalSpeed;
    private float newSpeed;
    private final BlockPos position;
    private boolean canceled = false;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public BreakSpeed(Player entity, BlockState state, float originalSpeed, float newSpeed, BlockPos position) {
      super(entity);
      this.state = state;
      this.originalSpeed = originalSpeed;
      this.newSpeed = newSpeed;
      this.position = position;
    }
  }

  @Getter
  public static class Clone extends PlayerEvent {
    private final Player original;
    private final boolean wasDeath;

    public Clone(Player entity, Player original, boolean wasDeath) {
      super(entity);
      this.original = original;
      this.wasDeath = wasDeath;
    }
  }

  public static class PlayerRespawnEvent extends PlayerEvent {

    public PlayerRespawnEvent(Player entity) {
      super(entity);
    }
  }

  public static class PlayerLoggedInEvent extends PlayerEvent {

    public PlayerLoggedInEvent(Player entity) {
      super(entity);
    }
  }

  public static class PlayerLoggedOutEvent extends PlayerEvent {

    public PlayerLoggedOutEvent(Player entity) {
      super(entity);
    }
  }

  public static class PlayerChangedDimensionEvent extends PlayerEvent {

    public PlayerChangedDimensionEvent(Player entity) {
      super(entity);
    }
  }

}
