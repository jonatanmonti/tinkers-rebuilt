package slimeknights.test;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import slimeknights.mantle.platform.legacy.RecipeLookup;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.plugin.jei.TConstructJEIConstants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Checks everything we show in JEI. Only runs when asked, as it needs JEI */
@JeiPlugin
public class JeiTests implements IModPlugin {
  static volatile IJeiRuntime runtime;

  @Override
  public Identifier getPluginUid() {
    return Identifier.fromNamespaceAndPath("tconstruct-test", "jei");
  }

  @Override
  public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
    runtime = jeiRuntime;
  }

  @Override
  public void onRuntimeUnavailable() {
    runtime = null;
  }

  /** Our recipe categories and the vanilla ones we add recipes to */
  private static final List<IRecipeType<?>> OURS = List.of(
    TConstructJEIConstants.CASTING_BASIN, TConstructJEIConstants.CASTING_TABLE, TConstructJEIConstants.MOLDING, TConstructJEIConstants.MELTING,
    TConstructJEIConstants.ENTITY_MELTING, TConstructJEIConstants.ALLOY, TConstructJEIConstants.FOUNDRY, TConstructJEIConstants.FUEL,
    TConstructJEIConstants.MODIFIERS, TConstructJEIConstants.SEVERING, TConstructJEIConstants.TOOL_BUILDING, TConstructJEIConstants.TOOL_MODIFICATION,
    TConstructJEIConstants.MATERIALS, TConstructJEIConstants.PART_BUILDER, TConstructJEIConstants.MODIFIER_WORKTABLE);
  private static final List<IRecipeType<?>> VANILLA = List.of(RecipeTypes.CRAFTING, RecipeTypes.SMELTING, RecipeTypes.SMOKING, RecipeTypes.BLASTING, RecipeTypes.CAMPFIRE_COOKING, RecipeTypes.STONECUTTING, RecipeTypes.SMITHING);

  private static final Set<String> HIDDEN = Set.of("tables/scorched_forge", "tables/tinkers_forge", "tables/seared_forge_material", "tables/scorched_forge_material", "tables/crafting_table_repair", "tools/modifiers/tasty_crafting_table",
    "tables/scorched_anvil_material", "tables/tinkers_anvil_material", "tools/parts/fake_ingot_to_block", "tools/parts/fake_block_to_ingots");

  private static boolean ours(Identifier id) {
    return id != null && (id.getNamespace().equals("tconstruct") || id.getNamespace().equals("mantle"));
  }

  static void waitForJei(ClientGameTestContext context) {
    context.waitFor(client -> runtime != null, 2400);
  }

  /** Number of recipes by category, to compare a local world and a server */
  static Map<String,Integer> counts() {
    Map<String,Integer> counts = new java.util.TreeMap<>();
    for (IRecipeType<?> type : OURS) counts.put(type.getUid().toString(), (int)runtime.getRecipeManager().createRecipeLookup(type).includeHidden().get().count());
    for (IRecipeType<?> type : VANILLA) counts.put(type.getUid().toString(), (int)recipes(type).stream().count());
    return counts;
  }

  /** Opens the recipes of the casting table */
  static void show() {
    runtime.getRecipesGui().showTypes(List.of(TConstructJEIConstants.CASTING_TABLE));
  }

  @SuppressWarnings("unchecked")
  private static <T> List<T> recipes(IRecipeType<T> type) {
    IRecipeCategory<T> category = runtime.getRecipeManager().getRecipeCategory(type);
    return runtime.getRecipeManager().createRecipeLookup(type).get().filter(recipe -> OURS.contains(type) || ours(category.getIdentifier(recipe))).toList();
  }

  private static <T> void hidden(IRecipeType<T> type) {
    IRecipeCategory<T> category = runtime.getRecipeManager().getRecipeCategory(type);
    List<T> shown = runtime.getRecipeManager().createRecipeLookup(type).get().toList();
    List<String> hidden = runtime.getRecipeManager().createRecipeLookup(type).includeHidden().get().filter(recipe -> !shown.contains(recipe)).map(recipe -> String.valueOf(category.getIdentifier(recipe)).replace("tconstruct:smeltery/", "")).toList();
    if (!hidden.isEmpty()) EverythingTests.say("JEI ocultas " + type.getUid() + " " + hidden);
  }

  /** Draws recipes one next to another */
  private static class Sheet extends Screen {
    private final List<IRecipeLayoutDrawable<?>> layouts = new ArrayList<>();
    String error;
    boolean drawn;

    protected Sheet() {
      super(Component.literal("Sheet"));
    }

    /** Adds recipes from the index, returns the next to add */
    int fill(List<IRecipeLayoutDrawable<?>> all, int from) {
      int x = 6, y = 6, row = 0;
      int i = from;
      for (; i < all.size(); i++) {
        Rect2i area = all.get(i).getRectWithBorder();
        if (x + area.getWidth() > width - 4) {
          x = 6;
          y += row + 4;
          row = 0;
        }
        if (y + area.getHeight() > height - 4 && i > from) break;
        all.get(i).setPosition(x + 4, y + 4);
        x += area.getWidth() + 4;
        row = Math.max(row, area.getHeight());
        layouts.add(all.get(i));
      }
      return i;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.fill(0, 0, width, height, 0xff404048);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      for (IRecipeLayoutDrawable<?> layout : layouts) {
        try {
          layout.drawRecipe(graphics, -1, -1);
        } catch (Throwable e) {
          error = layout.getRecipeCategory().getRecipeType().getUid() + " " + layout.getRecipe() + ": " + e;
        }
      }
      drawn = true;
    }
  }

  private static <T> String check(IRecipeLayoutDrawable<T> layout) {
    // each slot has something, and its text can be shown
    int outputs = 0, inputs = 0;
    for (IRecipeSlotView slot : layout.getRecipeSlotsView().getSlotViews()) {
      if (slot.getRole() == RecipeIngredientRole.OUTPUT && !slot.isEmpty()) outputs++;
      if (slot.getRole() == RecipeIngredientRole.INPUT && !slot.isEmpty()) inputs++;
      if (!slot.isEmpty() && slot.getDisplayedIngredient().isEmpty()) return "casilla sin nada que mostrar";
      if (!slot.isEmpty() && slot instanceof IRecipeSlotDrawable drawable) {
        List<Component> tooltip = drawable.getTooltip();
        if (tooltip.isEmpty()) return "casilla sin texto";
        for (Component line : tooltip) {
          String text = line.getString();
          if (text.contains("tconstruct.") || text.contains("mantle.") || text.contains("item.minecraft") || text.contains("%s")) return "texto sin traducir: " + text;
        }
      }
    }
    if (inputs == 0 && outputs == 0) return "receta vacia";
    if (inputs == 0 && layout.getRecipeCategory().getRecipeType() != TConstructJEIConstants.MATERIALS) return "sin ingredientes";
    return null;
  }

  static void run(ClientGameTestContext context, TestSingleplayerContext game) {
    waitForJei(context);
    context.getInput().resizeWindow(1920, 1080);
    context.waitTicks(5);
    // recipes
    context.runOnClient(client -> {
      counts().forEach((type, count) -> EverythingTests.say("JEI " + type + " " + count));
      for (IRecipeType<?> type : OURS) EverythingTests.result("jei categorias con recetas", type.getUid().toString(), recipes(type).isEmpty() ? "vacia" : null);
      for (IRecipeType<?> type : OURS) hidden(type);
      EverythingTests.say("JEI liquidos " + runtime.getIngredientManager().getAllIngredients(slimeknights.mantle.plugin.jei.JeiFluids.TYPE).stream().map(fluid -> BuiltInRegistries.FLUID.getKey(fluid.getFluidVariant().getFluid()).getPath()).sorted().toList());
      List<String> fluids = runtime.getIngredientManager().getAllIngredients(slimeknights.mantle.plugin.jei.JeiFluids.TYPE).stream().map(fluid -> BuiltInRegistries.FLUID.getKey(fluid.getFluidVariant().getFluid()).getPath()).toList();
      for (String name : List.of("molten_iron", "earth_slime", "honey", "milk", "blazing_blood", "potion")) EverythingTests.result("jei liquidos en la lista", name, fluids.contains(name) ? null : "falta");
      for (String name : List.of("molten_tin", "molten_bronze", "flowing_molten_iron")) EverythingTests.result("jei liquidos en la lista", name, fluids.contains(name) ? "sobra" : null);
      // ingredients
      for (var type : runtime.getIngredientManager().getRegisteredIngredientTypes()) EverythingTests.say("JEI ingrediente " + type.getUid() + " " + runtime.getIngredientManager().getAllIngredients(type).size());
      // all our recipes for vanilla categories, once
      Map<Identifier,Integer> shown = new HashMap<>();
      for (IRecipeType<?> type : VANILLA) for (Object recipe : recipes(type)) shown.merge(((RecipeHolder<?>)recipe).id().identifier(), 1, Integer::sum);
      Set<Object> types = new HashSet<>(List.of(net.minecraft.world.item.crafting.RecipeType.CRAFTING, net.minecraft.world.item.crafting.RecipeType.SMELTING, net.minecraft.world.item.crafting.RecipeType.SMOKING, net.minecraft.world.item.crafting.RecipeType.BLASTING, net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING, net.minecraft.world.item.crafting.RecipeType.STONECUTTING, net.minecraft.world.item.crafting.RecipeType.SMITHING));
      for (RecipeHolder<?> holder : RecipeLookup.of(client.level).getRecipes()) {
        Identifier id = holder.id().identifier();
        if (!ours(id) || !types.contains(holder.value().getType())) continue;
        int times = shown.getOrDefault(id, 0);
        // hidden by the mod on purpose, shown through the repair of tools, or impossible without materials of other mods
        if (HIDDEN.contains(id.getPath())) {
          EverythingTests.result("jei recetas que no se muestran", id.toString(), times == 0 ? null : "aparece");
          continue;
        }
        EverythingTests.result("jei recetas de mesa, horno y demas", id.toString(), times == 1 ? null : times == 0 ? "no aparece, " + holder.value().getClass().getSimpleName() : "repetida " + times);
      }
    });
    // each recipe
    for (IRecipeType<?> type : java.util.stream.Stream.concat(OURS.stream(), VANILLA.stream()).toList()) {
      List<IRecipeLayoutDrawable<?>> layouts = new ArrayList<>();
      String name = type.getUid().getPath();
      context.runOnClient(client -> collect(type, layouts, name));
      int[] at = {0};
      int sheet = 0;
      int total = layouts.size();
      while (at[0] < total) {
        Sheet[] screen = new Sheet[1];
        int from = at[0];
        context.runOnClient(client -> {
          screen[0] = new Sheet();
          client.gui.setScreen(screen[0]);
          at[0] = screen[0].fill(layouts, from);
        });
        context.waitFor(client -> screen[0].drawn, 200);
        context.waitTicks(2);
        if (sheet < 4 || at[0] >= total) context.takeScreenshot(TestScreenshotOptions.of("jei_" + name + "_" + sheet));
        EverythingTests.result("jei hojas dibujadas", name + " " + sheet, screen[0].error);
        sheet++;
      }
    }
    entities(context);
    context.runOnClient(client -> client.gui.setScreen(null));
    screens(context);
    transfer(context, game);
    EverythingTests.finish();
  }

  /** Every living entity as drawn in the recipes */
  private static void entities(ClientGameTestContext context) {
    boolean[] ready = {false};
    context.runOnClient(client -> {
      var renderer = new slimeknights.mantle.plugin.jei.entity.EntityIngredientRenderer(32);
      List<slimeknights.mantle.recipe.ingredient.EntityIngredient.EntityInput> inputs = BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(type)).map(slimeknights.mantle.recipe.ingredient.EntityIngredient.EntityInput::new).toList();
      EverythingTests.say("JEI criaturas " + inputs.size() + " " + inputs.stream().map(input -> BuiltInRegistries.ENTITY_TYPE.getKey(input.type()).getPath()).toList());
      client.gui.setScreen(new Sheet() {
        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
          for (int i = 0; i < inputs.size(); i++) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(10 + i % 11 * 38, 6 + i / 11 * 34);
            graphics.outline(0, 0, 32, 32, 0xff808080);
            renderer.render(graphics, inputs.get(i));
            graphics.pose().popMatrix();
          }
          ready[0] = true;
        }
      });
    });
    context.waitFor(client -> ready[0], 200);
    context.waitTicks(3);
    context.takeScreenshot("jei_criaturas");
  }

  private static <T> void collect(IRecipeType<T> type, List<IRecipeLayoutDrawable<?>> layouts, String name) {
    IRecipeCategory<T> category = runtime.getRecipeManager().getRecipeCategory(type);
    for (T recipe : recipes(type)) {
      Identifier id = category.getIdentifier(recipe);
      String key = (id == null ? recipe.toString() : id.toString()) + " " + layouts.size();
      try {
        var layout = runtime.getRecipeManager().createRecipeLayoutDrawable(category, recipe, runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup());
        if (layout.isEmpty()) {
          EverythingTests.result("jei recetas " + name, key, "no se pudo mostrar");
        } else {
          layouts.add(layout.get());
          EverythingTests.result("jei recetas " + name, key, check(layout.get()));
        }
      } catch (Throwable e) {
        EverythingTests.result("jei recetas " + name, key, e.toString());
      }
    }
  }

  /** The real JEI screen, and looking for how to make and use each of our items */
  private static void screens(ClientGameTestContext context) {
    for (IRecipeType<?> type : OURS) {
      context.runOnClient(client -> {
        client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
        runtime.getRecipesGui().showTypes(List.of(type));
      });
      context.waitTicks(4);
      EverythingTests.result("jei pantallas abiertas", type.getUid().toString(), context.computeOnClient(client -> runtime.getRecipesGui().isOpen()) ? null : "no abrio");
      context.takeScreenshot(TestScreenshotOptions.of("jei_pantalla_" + type.getUid().getPath()));
    }
    context.runOnClient(client -> {
      client.gui.setScreen(null);
      var focuses = runtime.getJeiHelpers().getFocusFactory();
      Map<String,Integer> none = new java.util.TreeMap<>();
      int with = 0, total = 0;
      for (ItemStack stack : runtime.getIngredientManager().getAllItemStacks()) {
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(TConstruct.MOD_ID)) continue;
        total++;
        try {
          long made = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(focuses.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack))).get().count();
          long used = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(focuses.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack))).get().count();
          if (made > 0) with++;
          else none.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), 1, Integer::sum);
          EverythingTests.result("jei busquedas por objeto", stack.toString() + total, null);
        } catch (Throwable e) {
          EverythingTests.result("jei busquedas por objeto", stack.toString() + total, e.toString());
        }
      }
      EverythingTests.say("JEI objetos " + total + ", con receta para hacerlo " + with + ", sin receta " + none);
    });
  }

  @SuppressWarnings("unchecked")
  private static <T> String move(Minecraft client, IRecipeType<T> type, Identifier id, boolean transfer) {
    if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return "sin pantalla";
    IRecipeCategory<T> category = runtime.getRecipeManager().getRecipeCategory(type);
    T recipe = recipes(type).stream().filter(r -> id.equals(category.getIdentifier(r))).findFirst().orElse(null);
    if (recipe == null) return "no encontre la receta " + id;
    var layout = runtime.getRecipeManager().createRecipeLayoutDrawable(category, recipe, runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
    if (runtime.getRecipeTransferManager().getRecipeTransferHandler(screen.getMenu(), category).isEmpty()) return "sin boton +";
    var error = runtime.getRecipeTransferManager().transferRecipe(screen, layout, client.player, false, transfer);
    return error.map(e -> "error " + e.getType()).orElse(null);
  }

  /** Fills the tables with the + button */
  private static void transfer(ClientGameTestContext context, TestSingleplayerContext game) {
    record Case(String name, net.minecraft.world.level.block.Block block, IRecipeType<?> type, Identifier id, List<ItemStack> items) {}
    List<Case> cases = List.of(
      new Case("mesa de trabajo", slimeknights.tconstruct.tables.TinkerTables.craftingStation.get(), RecipeTypes.CRAFTING, TConstruct.getResource("tables/pattern"), List.of(new ItemStack(net.minecraft.world.item.Items.STICK, 4), new ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 4))),
      new Case("mesa de herramientas", slimeknights.tconstruct.tables.TinkerTables.tinkerStation.get(), TConstructJEIConstants.MODIFIERS, TConstruct.getResource("tools/modifiers/upgrade/diamond"), List.of(slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.createSingleMaterial(slimeknights.tconstruct.tools.TinkerTools.pickaxe.get(), slimeknights.tconstruct.library.materials.definition.MaterialVariant.of(slimeknights.tconstruct.tools.data.material.MaterialIds.iron, "")), new ItemStack(net.minecraft.world.item.Items.DIAMOND, 3))),
      new Case("fundidor", slimeknights.tconstruct.smeltery.TinkerSmeltery.searedMelter.get(), null, null, List.of())
    );
    for (Case test : cases) {
      game.getServer().runOnServer(server -> {
        var player = server.getPlayerList().getPlayers().getFirst();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().clearContent();
        var pos = player.blockPosition().offset(1, 0, 1);
        if (test.type == null) server.overworld().setBlockAndUpdate(pos.below(), slimeknights.tconstruct.smeltery.TinkerSmeltery.searedHeater.get().defaultBlockState());
        server.overworld().setBlockAndUpdate(pos, test.type == null ? test.block.defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.controller.ControllerBlock.IN_STRUCTURE, true) : test.block.defaultBlockState());
        if (server.overworld().getBlockEntity(pos) instanceof slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity melter) {
          melter.getTank().fill(new slimeknights.mantle.platform.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(), 500), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE);
        }
        for (ItemStack stack : test.items) player.getInventory().add(stack.copy());
      });
      context.waitTicks(20);
      game.getServer().runOnServer(server -> {
        var player = server.getPlayerList().getPlayers().getFirst();
        var pos = player.blockPosition().offset(1, 0, 1);
        server.overworld().getBlockState(pos).useWithoutItem(server.overworld(), player, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
      });
      context.waitTicks(15);
      if (test.id == null) {
        // the tank shows its fluid to JEI
        EverythingTests.result("jei liquido bajo el mouse", test.name, context.computeOnClient(client -> {
          if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return "sin pantalla";
          Set<String> found = new java.util.TreeSet<>();
          for (int x = 0; x < screen.width; x += 3) for (int y = 0; y < screen.height; y += 3) {
            runtime.getScreenHelper().getClickableIngredientUnderMouse(screen, x, y).forEach(ingredient -> {
              if (ingredient.getTypedIngredient().getIngredient() instanceof mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient fluid) found.add(BuiltInRegistries.FLUID.getKey(fluid.getFluidVariant().getFluid()) + " " + fluid.getAmount() / 81);
            });
          }
          return found.contains("tconstruct:molten_iron 500") ? null : "encontro " + found;
        }));
      } else {
        String empty = context.computeOnClient(client -> move(client, test.type, test.id, false));
        String error = empty != null ? empty : context.computeOnClient(client -> move(client, test.type, test.id, true));
        context.waitTicks(10);
        String result = game.getServer().computeOnServer(server -> {
          var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
          if (test.type == TConstructJEIConstants.MODIFIERS) {
            // just the diamond, the tool is up to the player
            List<ItemStack> table = menu.slots.stream().filter(slot -> !(slot.container instanceof net.minecraft.world.entity.player.Inventory)).map(slot -> slot.getItem()).filter(stack -> !stack.isEmpty()).toList();
            return table.size() == 1 && table.getFirst().is(net.minecraft.world.item.Items.DIAMOND) && table.getFirst().getCount() == 1 ? null : "quedo " + table;
          }
          long filled = menu.slots.subList(0, 9).stream().filter(slot -> slot.hasItem()).count();
          return filled == 4 && !menu.slots.get(9).getItem().isEmpty() ? null : "quedo " + menu.slots.subList(0, 10).stream().map(slot -> slot.getItem().toString()).toList();
        });
        EverythingTests.result("jei boton +", test.name, error != null ? error : result);
      }
      context.takeScreenshot("jei_mas_" + test.name.replace(' ', '_'));
      context.runOnClient(client -> client.player.closeContainer());
      context.waitTicks(5);
    }
  }
}
