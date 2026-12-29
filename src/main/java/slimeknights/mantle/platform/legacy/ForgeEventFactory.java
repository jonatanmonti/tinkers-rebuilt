package slimeknights.mantle.platform.legacy;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import javax.annotation.Nullable;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.entity.ProjectileImpactEvent;

/** Events fired by our own logic */
public class ForgeEventFactory {
  private ForgeEventFactory() {}

  /** No event listeners exist for this in the port, returns null to continue */
  @Nullable
  public static InteractionResult onArrowNock(ItemStack bow, Level level, Player player, InteractionHand hand, boolean hasAmmo) {
    return null;
  }

  public static int onArrowLoose(ItemStack bow, Level level, Player player, int charge, boolean hasAmmo) {
    return charge;
  }

  public static void firePlayerCraftingEvent(Player player, ItemStack crafted, Object container) {}

  /** Returns true if the impact should be ignored */
  public static boolean onProjectileImpact(Projectile projectile, HitResult hit) {
    return Platform.EVENT_BUS.post(new ProjectileImpactEvent(projectile, hit)).isCanceled();
  }

  /** Nothing listens to this in the port */
  public static void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand) {}
}
