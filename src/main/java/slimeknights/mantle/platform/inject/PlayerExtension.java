package slimeknights.mantle.platform.inject;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Removed helpers for players */
public interface PlayerExtension {
  private Player self() {
    return (Player) (Object) this;
  }

  default void displayClientMessage(Component message, boolean actionBar) {
    if (actionBar) {
      self().sendOverlayMessage(message);
    } else {
      self().sendSystemMessage(message);
    }
  }

  /** Spawns the sweep attack particle in front of the player */
  default void sweepAttack() {
    if (self().level() instanceof ServerLevel server) {
      double x = -Mth.sin(self().getYRot() * Mth.DEG_TO_RAD);
      double z = Mth.cos(self().getYRot() * Mth.DEG_TO_RAD);
      server.sendParticles(ParticleTypes.SWEEP_ATTACK, self().getX() + x, self().getY(0.5), self().getZ() + z, 0, x, 0, z, 0);
    }
  }

  /** Drops the item in front of the player */
  @org.jetbrains.annotations.Nullable
  default net.minecraft.world.entity.item.ItemEntity drop(net.minecraft.world.item.ItemStack stack, boolean thrownFromHand) {
    return self().drop(stack, thrownFromHand, net.minecraft.util.Prediction.SERVER_ONLY);
  }

  /** Checks for the old numeric permission level, all our uses are level 2 */
  default boolean hasPermissions(int level) {
    return self().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
  }

  /** Starts the riptide attack without a trident */
  default void startAutoSpinAttack(int ticks) {
    self().startAutoSpinAttack(ticks, 0, net.minecraft.world.item.ItemStack.EMPTY);
  }
}
