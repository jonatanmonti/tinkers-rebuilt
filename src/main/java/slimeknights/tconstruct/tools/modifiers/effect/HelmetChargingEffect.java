package slimeknights.tconstruct.tools.modifiers.effect;

import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.platform.inject.CustomEffect;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.TinkerModifiers;

import java.util.ArrayList;
import java.util.List;

/** Effect for rendering the charge up when you start using a helmet */
public class HelmetChargingEffect extends MobEffect implements CustomEffect {
  private static final Identifier BAR = TConstruct.getResource("mob_effect/helmet_charging_bar");

  public HelmetChargingEffect() {
    super(MobEffectCategory.NEUTRAL, -1);
  }

  @Override
  public List<ItemStack> getCurativeItems() {
    return new ArrayList<>();
  }

  @Override
  public boolean isVisibleInInventory(MobEffectInstance instance) {
    return false;
  }

  /** Gets the time to charge the helmet, 0 if it is not charging */
  private static int getDrawtime(Player player) {
    ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
    return helmet.isEmpty() ? 0 : ModifierUtil.getPersistentInt(helmet, GeneralInteractionModifierHook.KEY_DRAWTIME, 0);
  }

  @Override
  public Identifier getOverlay(MobEffectInstance instance, Player player) {
    int drawtime = getDrawtime(player);
    return drawtime > 0 && instance.getDuration() < drawtime + 20 ? BAR : null;
  }

  @Override
  public int getOverlayHeight(MobEffectInstance instance, Player player) {
    int duration = instance.getDuration();
    if (duration < 20) {
      return 18;
    }
    int drawtime = getDrawtime(player);
    return (drawtime + 20 - duration) * 18 / drawtime;
  }

  /* Helpers */

  /** Starts using the helmet with the charge time rendering */
  public static int startUsingHelmet(IToolStackView tool, LivingEntity living, float speedFactor) {
    int time = GeneralInteractionModifierHook.startDrawing(tool, living, speedFactor);
    living.addEffect(new MobEffectInstance(TinkerModifiers.helmetCharging.holder(), time + 20, 0, true, false, true));
    return time;
  }
}
