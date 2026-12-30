package slimeknights.tconstruct.tools.client;

import slimeknights.mantle.platform.common.Clamp;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableBowItem;
import slimeknights.tconstruct.library.modifiers.modules.technical.ArmorLevelModule;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import net.minecraft.core.component.DataComponents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.library.tools.capability.TinkerDataCapability;
import slimeknights.tconstruct.library.tools.capability.TinkerDataKeys;
import slimeknights.tconstruct.library.tools.item.IModifiableDisplay;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.modifiers.modules.technical.ArmorStatModule;
import slimeknights.tconstruct.library.modifiers.data.FloatMultiplier;
import slimeknights.tconstruct.shared.TinkerAttributes;
import slimeknights.tconstruct.shared.TinkerEffects;
import slimeknights.tconstruct.tools.logic.DoubleJumpHandler;
import slimeknights.tconstruct.tools.logic.InteractionHandler;
import slimeknights.tconstruct.tools.network.InteractWithAirPacket;
import slimeknights.tconstruct.tools.network.TinkerControlPacket;

/** Keys and other client logic of the tools. The mixins call part of these methods. */
public class ToolClientEvents {
  private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(TConstruct.getResource("main"));
  private static final KeyMapping HELMET_INTERACT = new KeyMapping(TConstruct.makeTranslationKey("key", "helmet_interact"), InputConstants.KEY_Z, CATEGORY);
  private static final KeyMapping LEGGINGS_INTERACT = new KeyMapping(TConstruct.makeTranslationKey("key", "leggings_interact"), InputConstants.KEY_I, CATEGORY);

  // values to check if a key was being pressed last tick, safe as a static value as we only care about a single player client side
  private static boolean wasJumping = false;
  private static boolean wasHelmetInteracting = false;
  private static boolean wasLeggingsInteracting = false;

  private ToolClientEvents() {}

  public static void init() {
    ToolHud.init();
    KeyMappingHelper.registerKeyMapping(HELMET_INTERACT);
    KeyMappingHelper.registerKeyMapping(LEGGINGS_INTERACT);
    ClientTickEvents.START_CLIENT_TICK.register(ToolClientEvents::handleKeyBindings);
    // suppress durability from advanced, we display our own
    ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
      if (stack.getItem() instanceof IModifiableDisplay) {
        lines.removeIf(text -> text.getContents() instanceof TranslatableContents translatable && translatable.getKey().equals("item.durability"));
      }
    });
  }

  private static void handleKeyBindings(Minecraft minecraft) {
    LocalPlayer player = minecraft.player;
    if (player == null || player.isSpectator() || minecraft.isPaused()) {
      return;
    }
    // jumping in mid air for double jump
    // ensure we pressed the key since the last tick, holding should not use all your jumps at once
    boolean isJumping = minecraft.options.keyJump.isDown();
    if (!wasJumping && isJumping) {
      if (TinkerEffects.antigravity.get().antigravityJump(player)) {
        TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.ANTIGRAVITY_JUMP);
      } else if (DoubleJumpHandler.extraJump(player)) {
        TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.DOUBLE_JUMP);
      }
    }
    wasJumping = isJumping;

    // helmet interaction
    boolean isHelmetInteracting = isPressed(HELMET_INTERACT);
    if (!wasHelmetInteracting && isHelmetInteracting) {
      TooltipKey key = SafeClientAccess.getTooltipKey();
      if (InteractionHandler.startArmorInteract(player, EquipmentSlot.HEAD, key)) {
        TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.getStartHelmetInteract(key));
      }
    }
    if (wasHelmetInteracting && !isHelmetInteracting && InteractionHandler.stopArmorInteract(player, EquipmentSlot.HEAD)) {
      TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.STOP_HELMET_INTERACT);
    }
    wasHelmetInteracting = isHelmetInteracting;

    // leggings interaction
    boolean isLeggingsInteracting = isPressed(LEGGINGS_INTERACT);
    if (!wasLeggingsInteracting && isLeggingsInteracting) {
      TooltipKey key = SafeClientAccess.getTooltipKey();
      if (InteractionHandler.startArmorInteract(player, EquipmentSlot.LEGS, key)) {
        TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.getStartLeggingsInteract(key));
      }
    }
    if (wasLeggingsInteracting && !isLeggingsInteracting && InteractionHandler.stopArmorInteract(player, EquipmentSlot.LEGS)) {
      TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.STOP_LEGGINGS_INTERACT);
    }
    wasLeggingsInteracting = isLeggingsInteracting;
  }

  /** Checks if the key is held or was pressed since the last tick, as a quick press can start and end between two ticks */
  private static boolean isPressed(KeyMapping key) {
    boolean pressed = key.isDown();
    while (key.consumeClick()) {
      pressed = true;
    }
    return pressed;
  }

  /** Gets how much the speed changes while using an item, 1 is the vanilla speed */
  public static float getUseItemSpeed(Player player) {
    ItemStack using = player.getUseItem();
    // start with the attribute
    double speed = player.getAttributeValue(TinkerAttributes.USE_ITEM_SPEED.holder());
    // start by calculating tool stat, not an attribute to ensure both hands get their say
    if (using.is(TinkerTags.Items.HELD)) {
      speed += ToolStack.from(using).getStats().get(ToolStats.USE_ITEM_SPEED) - ToolStats.USE_ITEM_SPEED.getDefaultValue();
    }
    // next, add in deprecated key bonus, and multiply by 5 to cancel out the vanilla 20%
    return (float)Clamp.clamp(speed + ArmorStatModule.getStat(player, TinkerDataKeys.USE_ITEM_SPEED), 0, 1) * 5;
  }

  /** Checks if the item in the hand is being fired by a ballista in the other hand */
  public static boolean isFiredByBallista(InteractionHand hand) {
    Player player = Minecraft.getInstance().player;
    if (player == null || player.getItemInHand(hand).isEmpty()) {
      return false;
    }
    ItemStack opposite = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
    return opposite.is(TinkerTags.Items.BALLISTAS) && ModifierUtil.getPersistentInt(opposite, ModifiableBowItem.KEY_BALLISTA, 0) == ModifiableBowItem.FLAG_BALLISTA_HELD;
  }

  /** Checks if the arm should be shown when vanilla does not show it */
  public static boolean showArm(InteractionHand hand, ItemStack stack) {
    // some items prefer to render your arm with them, like gloves
    if (!stack.isEmpty()) {
      return stack.is(TinkerTags.Items.SHOW_HAND);
    }
    // show the empty offhand when chestplate modifiers use it
    Player player = Minecraft.getInstance().player;
    return hand == InteractionHand.OFF_HAND && player != null && !player.getMainHandItem().has(DataComponents.MAP_ID) && ArmorLevelModule.getLevel(player, TinkerDataKeys.SHOW_EMPTY_OFFHAND) > 0;
  }

  /** Changes the zoom of the camera */
  public static float modifyFov(Player player, float fov, float effectScale) {
    TinkerDataCapability.Holder data = TinkerDataCapability.getData(player);
    if (data == null) {
      return fov;
    }
    // scaled effects only apply if we have FOV scaling, nothing to do if 0
    if (effectScale > 0) {
      FloatMultiplier scaledZoom = data.get(TinkerDataKeys.SCALED_FOV_MODIFIER);
      if (scaledZoom != null) {
        // undo the scaling before multiplying to make sure we apply the proper amount
        float original = (fov - 1) / effectScale + 1;
        fov = Mth.lerp(effectScale, 1, original * scaledZoom.getValue());
      }
    }
    // non-scaled effects are much easier to deal with
    FloatMultiplier constZoom = data.get(TinkerDataKeys.FOV_MODIFIER);
    return constZoom != null ? fov * constZoom.getValue() : fov;
  }

  /** Runs the logic after an interaction in the client, returns true if it did something */
  private static boolean finish(LocalPlayer player, InteractionHand hand, InteractionResult result) {
    if (result instanceof InteractionResult.Success success) {
      if (success.swingSource() == InteractionResult.SwingSource.PREDICTED) {
        player.swing(hand);
      }
      player.itemUsed(hand);
      return true;
    }
    return result.consumesAction();
  }

  /** Uses the chestplate with an empty hand, returns true if it did something */
  public static boolean rightClickEmpty(LocalPlayer player, InteractionHand hand) {
    ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
    if (!player.isSpectator() && chestplate.is(TinkerTags.Items.INTERACTABLE_ARMOR)) {
      TinkerNetwork.getInstance().sendToServer(InteractWithAirPacket.fromChestplate(hand));
      return finish(player, hand, InteractionHandler.onChestplateUse(player, chestplate, hand));
    }
    return false;
  }

  /** Attacks the air with a tool */
  public static void leftClickEmpty(LocalPlayer player) {
    ItemStack tool = player.getMainHandItem();
    if (!player.isSpectator() && tool.is(TinkerTags.Items.INTERACTABLE_LEFT)) {
      TinkerNetwork.getInstance().sendToServer(InteractWithAirPacket.LEFT_CLICK);
      finish(player, InteractionHand.MAIN_HAND, InteractionHandler.onLeftClickInteraction(player, tool, InteractionHand.MAIN_HAND));
    }
  }
}
