package slimeknights.mantle.platform.event.player;

import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Fired by our own mixins and callbacks, same meaning as the Forge event */
@Getter
public class PlayerInteractEvent extends Event {
  private final Player entity;

  public PlayerInteractEvent(Player entity) {
    this.entity = entity;
  }

  @Getter
  @Setter
  public static class RightClickBlock extends PlayerInteractEvent implements ICancellableEvent {
    private final InteractionHand hand;
    private final BlockPos pos;
    private final BlockHitResult hitVec;
    private InteractionResult cancellationResult;
    private boolean canceled = false;
    private Result useItem = Result.DEFAULT;
    private Result useBlock = Result.DEFAULT;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public RightClickBlock(Player entity, InteractionHand hand, BlockPos pos, BlockHitResult hitVec, InteractionResult cancellationResult) {
      super(entity);
      this.hand = hand;
      this.pos = pos;
      this.hitVec = hitVec;
      this.cancellationResult = cancellationResult;
    }

    public Level getLevel() { return getEntity().level(); }
    public ItemStack getItemStack() { return getEntity().getItemInHand(hand); }
  }

  @Getter
  public static class LeftClickBlock extends PlayerInteractEvent implements ICancellableEvent {
    private final BlockPos pos;
    private final @Nullable Direction face;
    private final InteractionHand hand = InteractionHand.MAIN_HAND;
    @Setter
    private InteractionResult cancellationResult = InteractionResult.PASS;
    private boolean canceled = false;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public LeftClickBlock(Player entity, BlockPos pos, @Nullable Direction face) {
      super(entity);
      this.pos = pos;
      this.face = face;
    }

    public Level getLevel() { return getEntity().level(); }
    public ItemStack getItemStack() { return getEntity().getMainHandItem(); }
  }

  @Getter
  @Setter
  public static class EntityInteract extends PlayerInteractEvent implements ICancellableEvent {
    private final InteractionHand hand;
    private final Entity target;
    private InteractionResult cancellationResult;
    private boolean canceled = false;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public EntityInteract(Player entity, InteractionHand hand, Entity target, InteractionResult cancellationResult) {
      super(entity);
      this.hand = hand;
      this.target = target;
      this.cancellationResult = cancellationResult;
    }

    public Level getLevel() { return getEntity().level(); }
    public ItemStack getItemStack() { return getEntity().getItemInHand(hand); }
  }

}
