package slimeknights.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.recipe.casting.IDisplayableCastingRecipe;
import slimeknights.tconstruct.library.recipe.melting.IDisplayableMeltingRecipe;
import slimeknights.tconstruct.library.recipe.modifiers.adding.IDisplayModifierRecipe;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Goes through everything the mod adds, looking for what fails or crashes */
public class FullTests {
  private static final BlockPos POS = new BlockPos(3, 2, 3);

  private static ServerPlayer player(GameTestHelper helper) {
    CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "full-player"), false);
    ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
      @Override
      public GameType gameMode() {
        return GameType.SURVIVAL;
      }
    };
    Connection connection = new Connection(PacketFlow.SERVERBOUND);
    new EmbeddedChannel(connection);
    helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
    reset(helper, player);
    return player;
  }

  private static void reset(GameTestHelper helper, ServerPlayer player) {
    player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(POS)));
    player.setDeltaMovement(Vec3.ZERO);
    player.stopUsingItem();
    player.stopRiding();
    player.setHealth(player.getMaxHealth());
    vulnerable(player);
    player.getCooldowns().tick();
    player.removeAllEffects();
    player.clearFire();
    player.getFoodData().setFoodLevel(15);
    player.getInventory().clearContent();
    player.containerMenu = player.inventoryMenu;
  }

  /** The field is private in the last version */
  private static void vulnerable(Entity entity) {
    try {
      var field = Entity.class.getDeclaredField("invulnerableTime");
      field.setAccessible(true);
      field.setInt(entity, 0);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  private static void finish(GameTestHelper helper, String name, int count, Map<String, String> errors) {
    errors.forEach((key, value) -> System.out.println("FULL " + name + " " + key + ": " + value));
    System.out.println("FULL " + name + " checked " + count + ", failed " + errors.size());
    helper.assertTrue(errors.isEmpty(), name + " fail: " + errors.size() + " " + errors.keySet().stream().limit(4).toList());
    helper.succeed();
  }

  private static String describe(Throwable error) {
    while (error.getCause() != null) error = error.getCause();
    String at = java.util.Arrays.stream(error.getStackTrace()).filter(e -> e.getClassName().startsWith("slimeknights") && !e.getClassName().contains("test")).limit(3).map(StackTraceElement::toString).toList().toString();
    return error + " " + at;
  }

  /** Does with the item everything a player can do */
  private static void exercise(GameTestHelper helper, ServerPlayer player, ItemStack original) {
    ServerLevel level = helper.getLevel();
    reset(helper, player);
    for (int x = 1; x <= 5; x++) {
      for (int z = 1; z <= 5; z++) {
        helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
        helper.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
      }
    }
    LivingEntity target = helper.spawnWithNoFreeWill(EntityTypes.HUSK, POS.south(2));
    original.getHoverName().getString();
    EquipmentSlot worn = player.getEquipmentSlotForItem(original);
    player.getInventory().setItem(9, new ItemStack(Items.ARROW, 16));
    if (worn.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
      player.setItemSlot(worn, original.copy());
      for (int i = 0; i < 3; i++) player.doTick();
      vulnerable(player);
      player.hurtServer(level, level.damageSources().mobAttack(target), 6);
      vulnerable(player);
      player.hurtServer(level, level.damageSources().inFire(), 2);
      player.causeFallDamage(8, 1, level.damageSources().fall());
      player.jumpFromGround();
      var source = worn;
      for (var key : slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource.values()) key.name();
      slimeknights.tconstruct.tools.logic.InteractionHandler.startArmorInteract(player, source, slimeknights.mantle.client.TooltipKey.NORMAL);
      player.doTick();
      slimeknights.tconstruct.tools.logic.InteractionHandler.stopArmorInteract(player, source);
      slimeknights.tconstruct.tools.logic.InteractionHandler.startArmorInteract(player, source, slimeknights.mantle.client.TooltipKey.SHIFT);
      if (player.containerMenu != player.inventoryMenu) player.closeContainer();
      player.setItemSlot(worn, ItemStack.EMPTY);
    }
    player.setItemInHand(InteractionHand.MAIN_HAND, original.copy());
    for (int i = 0; i < 2; i++) player.doTick();
    // attack
    player.attack(target);
    vulnerable(target);
    player.interactOn(target, InteractionHand.MAIN_HAND, Vec3.ZERO);
    // break
    for (var block : new net.minecraft.world.level.block.Block[]{Blocks.STONE, Blocks.OAK_LOG, Blocks.IRON_ORE}) {
      BlockPos pos = POS.east();
      helper.setBlock(pos, block);
      player.gameMode.destroyBlock(helper.absolutePos(pos));
    }
    // click a block, then the air, holding for a while
    BlockPos ground = helper.absolutePos(POS.below().west());
    player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
    player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
    for (int i = 0; i < 25; i++) player.doTick();
    player.releaseUsingItem();
    player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
    player.releaseUsingItem();
    player.getMainHandItem().hurtAndBreak(5, player, EquipmentSlot.MAINHAND);
    // kill, for the loot
    vulnerable(target);
    target.setHealth(0.1f);
    player.attack(target);
    if (player.containerMenu != player.inventoryMenu) player.closeContainer();
    // offhand
    player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem().copy());
    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    player.getOffhandItem().use(level, player, InteractionHand.OFF_HAND);
    player.doTick();
    player.releaseUsingItem();
    if (player.fishing != null) player.fishing.discard();
    for (Entity entity : level.getEntities(player, new AABB(helper.absolutePos(POS)).inflate(24), e -> !(e instanceof Player) && !(e instanceof net.minecraft.world.entity.animal.cow.Cow) && !(e instanceof net.minecraft.world.entity.monster.zombie.Zombie) && !(e instanceof net.minecraft.world.entity.item.ItemEntity item && item.getItem().is(net.minecraft.world.item.Items.BEEF)))) {
      // let the projectiles move
      if (entity instanceof net.minecraft.world.entity.projectile.Projectile) {
        for (int i = 0; i < 5 && entity.isAlive(); i++) entity.tick();
      }
      entity.discard();
    }
  }

  private static List<IModifiable> tools() {
    return BuiltInRegistries.ITEM.stream().filter(item -> item instanceof IModifiable).map(item -> (IModifiable) item).toList();
  }

  /** Every tool, weapon and armor, with every material */
  @GameTest(maxTicks = 100)
  public void everyTool(GameTestHelper helper) {
    ServerPlayer player = player(helper);
    Map<String, String> errors = new TreeMap<>();
    int[] count = {0};
    for (IModifiable tool : tools()) {
      String name = BuiltInRegistries.ITEM.getKey(tool.asItem()).getPath();
      int before = count[0];
      ToolBuildHandler.addVariants(stack -> {
        count[0]++;
        ToolStack data = ToolStack.from(stack);
        String key = name + " " + data.getMaterials().getList().stream().map(m -> m.getId().getPath()).toList();
        try {
          if (stack.isDamageableItem() && !(data.getStats().get(ToolStats.DURABILITY) > 0)) errors.put(key, "no durability");
          if (data.getModifierList().isEmpty() && data.getDefinition().hasMaterials()) System.out.println("FULL no traits " + key);
          exercise(helper, player, stack);
        } catch (Throwable e) {
          errors.put(key, describe(e));
        }
      }, tool, "");
      System.out.println("FULL tool " + name + " x" + (count[0] - before));
    }
    player.discard();
    finish(helper, "tools", count[0], errors);
  }

  /** Every upgrade and trait, in tools of each kind */
  @GameTest(maxTicks = 100)
  public void everyModifier(GameTestHelper helper) {
    ServerPlayer player = player(helper);
    Map<String, String> errors = new TreeMap<>();
    int count = 0;
    List<String> names = List.of("pickaxe", "sword", "longbow", "crossbow", "fishing_rod", "javelin", "arrow", "sky_staff", "travelers_helmet", "plate_chestplate", "travelers_leggings", "slime_boots", "plate_shield", "melting_pan");
    List<IModifiable> tools = tools().stream().filter(t -> names.contains(BuiltInRegistries.ITEM.getKey(t.asItem()).getPath())).toList();
    helper.assertTrue(tools.size() == names.size(), "Tools found " + tools);
    List<ItemStack> stacks = tools.stream().map(t -> ToolBuildHandler.buildItemRandomMaterials(t, net.minecraft.util.RandomSource.create(5))).toList();
    for (Modifier modifier : ModifierManager.INSTANCE.getAllValues().toList()) {
      for (ItemStack stack : stacks) {
        for (int level : new int[]{1, 3}) {
          count++;
          String key = modifier.getId().getPath() + " " + level + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
          try {
            ToolStack tool = ToolStack.copyFrom(stack);
            tool.addModifier(modifier.getId(), level);
            ItemStack result = tool.createStack();
            exercise(helper, player, result);
            modifier.getDisplayName(level).getString();
            modifier.getDescriptionList(level).forEach(net.minecraft.network.chat.Component::getString);
          } catch (Throwable e) {
            errors.putIfAbsent(modifier.getId().getPath(), key + " " + describe(e));
          }
        }
      }
    }
    player.discard();
    finish(helper, "modifiers", count, errors);
  }

  /** Every recipe of the crafting table */
  @GameTest
  public void everyCraftingRecipe(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    Map<String, String> errors = new TreeMap<>();
    int count = 0;
    List<String> special = new ArrayList<>();
    for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
      if (!holder.id().identifier().getNamespace().equals("tconstruct") || !(holder.value() instanceof CraftingRecipe recipe)) continue;
      String key = holder.id().identifier().getPath();
      try {
        var info = recipe.placementInfo();
        if (info.isImpossibleToPlace()) {
          special.add(key);
          continue;
        }
        count++;
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        List<ItemStack> items = new ArrayList<>();
        for (int index : info.slotsToIngredientIndex()) {
          items.add(index < 0 ? ItemStack.EMPTY : first(level, info.ingredients().get(index)));
        }
        while (items.size() % width != 0) items.add(ItemStack.EMPTY);
        CraftingInput input = CraftingInput.of(width, items.size() / width, items);
        if (!recipe.matches(input, level)) {
          errors.put(key, "does not match " + items);
          continue;
        }
        if (recipe.assemble(input).isEmpty()) errors.put(key, "no result");
        var found = level.getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level).orElseThrow();
        if (!found.id().equals(holder.id()) && !ItemStack.matches(found.value().assemble(input), recipe.assemble(input))) {
          errors.put(key, "covered by " + found.id().identifier() + " with " + items);
        }
      } catch (Throwable e) {
        errors.put(key, describe(e));
      }
    }
    System.out.println("FULL recipes that need special items " + special);
    finish(helper, "crafting", count, errors);
  }

  private static ItemStack first(ServerLevel level, Ingredient ingredient) {
    if (ingredient.getCustomIngredient() != null) {
      return ingredient.display().resolveForFirstStack(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level)).copy();
    }
    return new ItemStack(ingredient.items().findFirst().orElseThrow());
  }

  /** Every upgrade recipe, in the anvil */
  @GameTest
  public void everyModifierRecipe(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    helper.setBlock(POS, TinkerTables.tinkersAnvil.get());
    TinkerStationBlockEntity station = helper.getBlockEntity(POS, TinkerStationBlockEntity.class);
    Map<String, String> errors = new TreeMap<>();
    int count = 0;
    for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
      if (!(holder.value() instanceof IDisplayModifierRecipe recipe)) continue;
      String key = holder.id().identifier().getPath();
      try {
        List<ItemStack> tools = recipe.getToolWithoutModifier();
        if (tools.isEmpty()) {
          errors.put(key, "no tools");
          continue;
        }
        boolean needsItems = false;
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < recipe.getInputCount(); i++) {
          List<ItemStack> options = recipe.getDisplayItems(i);
          if (options.isEmpty()) needsItems = true;
          else inputs.add(options.getFirst());
        }
        if (needsItems) {
          errors.put(key, "input without items");
          continue;
        }
        count++;
        for (int i = 0; i < station.getContainerSize(); i++) station.setItem(i, ItemStack.EMPTY);
        // only one that fits is needed, but all of them must work
        String error = null;
        boolean any = false;
        for (ItemStack tool : tools) {
          ToolStack copy = ToolStack.copyFrom(tool);
          for (var type : new slimeknights.tconstruct.library.tools.SlotType[]{slimeknights.tconstruct.library.tools.SlotType.UPGRADE, slimeknights.tconstruct.library.tools.SlotType.ABILITY, slimeknights.tconstruct.library.tools.SlotType.DEFENSE}) {
            copy.getPersistentData().addSlots(type, 10);
          }
          copy.rebuildStats();
          station.setItem(0, copy.createStack());
          for (int i = 0; i < inputs.size(); i++) station.setItem(i + 1, inputs.get(i).copy());
          ItemStack result = station.calcResult(null);
          if (result.isEmpty()) {
            error = BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath() + " with " + inputs + ": " + (station.getCurrentError() == null ? "no recipe" : station.getCurrentError().getString());
          } else {
            any = true;
          }
        }
        // these two need another upgrade first, and say it
        if (!any && !(key.endsWith("/drill_attack") || key.endsWith("/long_fall")) || error != null && error.endsWith("no recipe")) errors.put(key, error);
      } catch (Throwable e) {
        errors.put(key, describe(e));
      }
    }
    finish(helper, "modifier recipes", count, errors);
  }

  /** Every casting and melting recipe has what it needs and what it makes */
  @GameTest
  public void everyFluidRecipe(GameTestHelper helper) {
    Map<String, String> errors = new TreeMap<>();
    int count = 0;
    for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
      String key = holder.id().identifier().getPath();
      try {
        if (holder.value() instanceof IDisplayableCastingRecipe recipe) {
          count++;
          if (recipe.getFluids().isEmpty() || recipe.getFluids().stream().anyMatch(FluidStack::isEmpty)) errors.put(key, "no fluid");
          else if (recipe.getOutputs().isEmpty()) errors.put(key, "no output");
          else if (recipe.hasCast() && recipe.getCastItems().isEmpty()) errors.put(key, "no cast");
          else if (recipe.getCoolingTime() < 0) errors.put(key, "time");
        } else if (holder.value() instanceof IDisplayableMeltingRecipe recipe) {
          count++;
          if (recipe.getInputs().isEmpty()) errors.put(key, "no input");
          else if (recipe.getOutputs().isEmpty() || recipe.getOutputs().getFirst().isEmpty()) errors.put(key, "no output");
          else if (recipe.getTime() <= 0) errors.put(key, "time");
        }
      } catch (Throwable e) {
        errors.put(key, describe(e));
      }
    }
    finish(helper, "fluid recipes", count, errors);
  }
}
