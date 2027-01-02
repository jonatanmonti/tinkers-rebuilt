package slimeknights.mantle.platform.inject;

import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/** Interface for mob effects to choose what cures them and how they look, as the game has no methods for these */
public interface CustomEffect {
  /** Items which cure the effect by default, null for milk */
  @Nullable
  default List<ItemStack> getCurativeItems() {
    return null;
  }

  /** If false, hides the effect in the inventory */
  default boolean isVisibleInInventory(MobEffectInstance instance) {
    return true;
  }

  /** If false, hides the effect in the corner of the screen */
  default boolean isVisibleInGui(MobEffectInstance instance) {
    return true;
  }

  /** Gets the sprite for the effect, null for the default one */
  @Nullable
  default Identifier getIcon(MobEffectInstance instance) {
    return null;
  }

  /** Gets a sprite to draw over the icon in the corner of the screen, null for none */
  @Nullable
  default Identifier getOverlay(MobEffectInstance instance, Player player) {
    return null;
  }

  /** Gets how many of the 18 pixels of the overlay are shown, starting at the bottom */
  default int getOverlayHeight(MobEffectInstance instance, Player player) {
    return 18;
  }
}
