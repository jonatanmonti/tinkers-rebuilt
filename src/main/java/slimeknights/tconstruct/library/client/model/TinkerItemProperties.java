package slimeknights.tconstruct.library.client.model;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import slimeknights.mantle.client.model.OverridesItemModel;
import slimeknights.mantle.platform.common.ItemAbilities;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableCrossbowItem;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableLauncherItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** Properties for tinker tools */
public class TinkerItemProperties {
  private TinkerItemProperties() {}

  /** Registers the properties used in the models */
  public static void register() {
    OverridesItemModel.PROPERTIES.put(TConstruct.getResource("broken"), (stack, entity) -> ToolDamageUtil.isBroken(stack) ? 1 : 0);
    // no sense having two keys for ammo, just set 1 for arrow, 2 for fireworks
    OverridesItemModel.PROPERTIES.put(TConstruct.getResource("ammo"), (stack, entity) -> {
      if (!ModifierUtil.checkPersistentPresent(stack, ModifiableCrossbowItem.KEY_CROSSBOW_AMMO)) {
        return 0;
      }
      CompoundTag ammo = ToolStack.from(stack).getPersistentData().getCompound(ModifiableCrossbowItem.KEY_CROSSBOW_AMMO);
      return ammo.isEmpty() ? 0 : "minecraft:firework_rocket".equals(ammo.getStringOr("id", "")) ? 2 : 1;
    });
    OverridesItemModel.PROPERTIES.put(TConstruct.getResource("charging"), (stack, holder) -> {
      if (holder != null && holder.isUsingItem() && holder.getUseItem() == stack) {
        ItemUseAnimation anim = stack.getUseAnimation();
        if (anim == ItemUseAnimation.BLOCK) {
          return ModifierUtil.checkPersistentPresent(stack, ModifiableLauncherItem.KEY_DRAWBACK_AMMO) ? 2.5f : 2;
        }
        if (anim == ItemUseAnimation.SPEAR || anim == ItemUseAnimation.TRIDENT) {
          return 1.75f;
        }
        if (anim != ItemUseAnimation.EAT && anim != ItemUseAnimation.DRINK) {
          return ModifierUtil.checkPersistentPresent(stack, ModifiableLauncherItem.KEY_DRAWBACK_AMMO) ? 1.5f : 1;
        }
      }
      return 0;
    });
    OverridesItemModel.PROPERTIES.put(TConstruct.getResource("charge"), (stack, holder) -> {
      if (holder == null || holder.getUseItem() != stack) {
        return 0;
      }
      int drawtime = ModifierUtil.getPersistentInt(stack, GeneralInteractionModifierHook.KEY_DRAWTIME, -1);
      return drawtime == -1 ? 0 : (float)(stack.getUseDuration(holder) - holder.getUseItemRemainingTicks()) / drawtime;
    });
    OverridesItemModel.PROPERTIES.put(TConstruct.getResource("cast"), (stack, holder) -> {
      if (holder instanceof Player player && player.fishing != null && stack.canPerformAction(ItemAbilities.FISHING_ROD_CAST)) {
        // if both hands have fishing rods, must be the one in the main hand
        ItemStack mainhand = holder.getMainHandItem();
        if (mainhand == stack || holder.getOffhandItem() == stack && !mainhand.canPerformAction(ItemAbilities.FISHING_ROD_CAST)) {
          return 1;
        }
      }
      return 0;
    });
  }
}
