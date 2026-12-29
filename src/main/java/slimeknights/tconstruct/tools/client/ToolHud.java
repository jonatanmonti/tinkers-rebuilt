package slimeknights.tconstruct.tools.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.EventPriority;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.library.events.ToolEquipmentChangeEvent;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.capability.TinkerDataCapability;
import slimeknights.tconstruct.library.tools.capability.inventory.ToolInventoryCapability;
import slimeknights.tconstruct.library.tools.context.EquipmentChangeContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.utils.Orientation2D;
import slimeknights.tconstruct.library.utils.Orientation2D.Orientation1D;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.modules.armor.MinimapModule;
import slimeknights.tconstruct.tools.modules.armor.SleevesModule;

import java.util.ArrayList;
import java.util.List;

/** Draws the items inside the armor over the world */
public class ToolHud {
  private static final Identifier ICONS = TConstruct.getResource("textures/gui/icons.png");
  private static final Identifier MAP_BACKGROUND = Identifier.withDefaultNamespace("textures/map/map_background.png");
  private static final Identifier MAP_BACKGROUND_CHECKERBOARD = Identifier.withDefaultNamespace("textures/map/map_background_checkerboard.png");
  private static final int SLOT_BACKGROUND_SIZE = 22;
  /** Size of the border around the map */
  private static final int MAP_PADDING = 7;
  /** Total map size */
  private static final int MAP_SIZE = 2 * MAP_PADDING + 128;

  private static ItemStack nextOffhand = ItemStack.EMPTY;
  private static ItemStack currentSleeve = ItemStack.EMPTY;
  /** Items to render for the item frame modifier */
  private static final List<ItemStack> itemFrames = new ArrayList<>();
  private static final MapRenderState mapState = new MapRenderState();

  private ToolHud() {}

  static void init() {
    HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, TConstruct.getResource("armor_items"), ToolHud::render);
    Platform.EVENT_BUS.addListener(EventPriority.NORMAL, false, ToolEquipmentChangeEvent.class, ToolHud::equipmentChange);
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
      nextOffhand = ItemStack.EMPTY;
      currentSleeve = ItemStack.EMPTY;
      itemFrames.clear();
    }));
  }

  /** Gets the modifier in the slot, or empty if missing */
  private static ModifierEntry getModifier(EquipmentChangeContext context, EquipmentSlot slot, ModifierId modifier) {
    IToolStackView tool = context.getToolInSlot(slot);
    return tool == null ? ModifierEntry.EMPTY : tool.getModifiers().getEntry(modifier);
  }

  /** Updates the items when the armor changes */
  private static void equipmentChange(ToolEquipmentChangeEvent event) {
    if (event.getEntity() != Minecraft.getInstance().player) {
      return;
    }
    EquipmentChangeContext context = event.getContext();
    EquipmentSlot slot = context.getChangedSlot();
    IToolStackView tool = context.getToolInSlot(slot);
    if (slot == EquipmentSlot.LEGS) {
      ModifierEntry entry = getModifier(context, slot, TinkerModifiers.shieldStrap.getId());
      nextOffhand = entry == ModifierEntry.EMPTY ? ItemStack.EMPTY : entry.getHook(ToolInventoryCapability.HOOK).getStack(tool, entry, 0);
    } else if (slot == EquipmentSlot.CHEST) {
      ModifierEntry entry = getModifier(context, slot, TinkerModifiers.sleeves.getId());
      currentSleeve = entry == ModifierEntry.EMPTY ? ItemStack.EMPTY : entry.getHook(ToolInventoryCapability.HOOK).getStack(tool, entry, tool.getPersistentData().getInt(SleevesModule.SELECTED_SLOT));
    } else if (slot == EquipmentSlot.HEAD) {
      itemFrames.clear();
      ModifierEntry entry = getModifier(context, slot, TinkerModifiers.itemFrame.getId());
      if (entry.intEffectiveLevel() > 0) {
        entry.getHook(ToolInventoryCapability.HOOK).getAllStacks(tool, entry, itemFrames);
      }
    }
  }

  /** Gets the offset to apply for potion effects on the player */
  private static int getEffectOffset(Player player) {
    boolean hasBeneficial = false;
    for (MobEffectInstance instance : player.getActiveEffects()) {
      if (instance.showIcon()) {
        if (instance.getEffect().value().isBeneficial()) {
          hasBeneficial = true;
        } else {
          // negative effects means offset two rows
          return 52;
        }
      }
    }
    // if we found a positive effect, only need one row. Otherwise none
    return hasBeneficial ? 26 : 0;
  }

  private static void background(GuiGraphicsExtractor graphics, int x, int y, int u) {
    graphics.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, y, u, 0, SLOT_BACKGROUND_SIZE, SLOT_BACKGROUND_SIZE, 256, 256);
  }

  private static void item(GuiGraphicsExtractor graphics, Player player, ItemStack stack, int x, int y, int seed) {
    if (!stack.isEmpty()) {
      graphics.item(player, stack, x, y, seed);
      graphics.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
  }

  /** Renders all items next to the hotbar */
  private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    Minecraft minecraft = Minecraft.getInstance();
    Player player = minecraft.player;
    if (player == null || player != minecraft.getCameraEntity() || minecraft.gameMode == null || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
      return;
    }
    int width = graphics.guiWidth();
    int height = graphics.guiHeight();
    boolean emptyOffhand = player.getOffhandItem().isEmpty();
    boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
    // want just above the normal offhand item
    if (Config.CLIENT.renderShieldSlotItem.get() && !nextOffhand.isEmpty()) {
      int x = width / 2 + (rightHanded ? -117 : 101);
      int y = height - 38;
      background(graphics, x - 3, y - 3, emptyOffhand ? 211 : 189);
      item(graphics, player, nextOffhand, x, y, 11);
    }
    // want to the side above the normal offhand item
    if (Config.CLIENT.renderSleevesItem.get() && !currentSleeve.isEmpty()) {
      int x = width / 2 + (rightHanded ? -136 : 120);
      int y = height - 19;
      background(graphics, x - 3, y - 3, emptyOffhand ? 211 : rightHanded ? 145 : 123);
      item(graphics, player, currentSleeve, x, y, 11);
    }

    // render map
    float mapScale = Config.CLIENT.mapScale.get().floatValue();
    Orientation2D mapLocation = null;
    int mapOffset = 0;
    TinkerDataCapability.Holder data = mapScale > 0 ? TinkerDataCapability.getData(player) : null;
    ItemStack map = data == null ? ItemStack.EMPTY : data.get(MinimapModule.MAP, ItemStack.EMPTY);
    if (!map.isEmpty()) {
      mapLocation = Config.CLIENT.mapLocation.get();
      mapOffset = (int)(MAP_SIZE * mapScale);
      int xStart = mapLocation.getX().align(width - mapOffset) + Config.CLIENT.mapXOffset.get();
      int yStart = mapLocation.getY().align(height - mapOffset) + Config.CLIENT.mapYOffset.get();
      // if top right, compute potion offset
      if (mapLocation == Orientation2D.TOP_RIGHT) {
        int effectOffset = getEffectOffset(player);
        yStart += effectOffset;
        mapOffset += effectOffset;
      }
      renderMap(graphics, minecraft, map, xStart, yStart, mapScale);
    }

    if (Config.CLIENT.renderItemFrame.get() && !itemFrames.isEmpty()) {
      renderItemFrames(graphics, player, mapLocation, mapOffset);
    }
  }

  private static void renderMap(GuiGraphicsExtractor graphics, Minecraft minecraft, ItemStack map, int x, int y, float scale) {
    MapId id = map.get(DataComponents.MAP_ID);
    MapItemSavedData data = MapItem.getSavedData(id, minecraft.level);
    graphics.pose().pushMatrix();
    graphics.pose().translate(x, y);
    graphics.pose().scale(scale, scale);
    graphics.blit(RenderPipelines.GUI_TEXTURED, data == null ? MAP_BACKGROUND : MAP_BACKGROUND_CHECKERBOARD, 0, 0, 0, 0, MAP_SIZE, MAP_SIZE, MAP_SIZE, MAP_SIZE);
    if (data != null) {
      graphics.pose().translate(MAP_PADDING, MAP_PADDING);
      minecraft.getMapRenderer().extractRenderState(id, data, mapState);
      graphics.map(mapState);
    }
    graphics.pose().popMatrix();
  }

  private static void renderItemFrames(GuiGraphicsExtractor graphics, Player player, Orientation2D mapLocation, int mapOffset) {
    // determine how many items need to be rendered
    int columns = Config.CLIENT.itemsPerRow.get();
    int count = itemFrames.size();
    // need to split items over multiple lines potentially, the last one may be incomplete
    int rows = (count + columns - 1) / columns;
    int inLastRow = count - (rows - 1) * columns;
    // determine placement of the items
    Orientation2D location = Config.CLIENT.itemFrameLocation.get();
    Orientation1D xOrientation = location.getX();
    Orientation1D yOrientation = location.getY();
    int xStart = xOrientation.align(graphics.guiWidth() - SLOT_BACKGROUND_SIZE * columns) + Config.CLIENT.itemFrameXOffset.get();
    int yStart = yOrientation.align(graphics.guiHeight() - SLOT_BACKGROUND_SIZE * rows) + Config.CLIENT.itemFrameYOffset.get();
    // if the map and item frame are at the same spot, offset item frame below
    if (location == mapLocation) {
      switch (yOrientation) {
        case START -> yStart += mapOffset;
        // add in an extra half set of the slots as we don't want to center it since the map took center
        case MIDDLE -> yStart += (mapOffset + SLOT_BACKGROUND_SIZE * rows) / 2;
        case END -> yStart -= mapOffset;
      }
    }
    // handle potions as well, though its already been handled in the map offset if present
    else if (location == Orientation2D.TOP_RIGHT) {
      yStart += getEffectOffset(player);
    }
    // last row will be aligned in the direction of x orientation (center, left, or right)
    int lastRowOffset = xOrientation.align((columns - inLastRow) * 2) * SLOT_BACKGROUND_SIZE / 2;
    for (int i = 0; i < count; i++) {
      int row = i / columns;
      int x = xStart + i % columns * SLOT_BACKGROUND_SIZE + (row == rows - 1 ? lastRowOffset : 0);
      int y = yStart + row * SLOT_BACKGROUND_SIZE;
      background(graphics, x, y, 167);
      item(graphics, player, itemFrames.get(i), x + 3, y + 3, i);
    }
  }
}
