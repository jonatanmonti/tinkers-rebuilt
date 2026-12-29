package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.tools.definition.module.material.ToolMaterialHook;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.Arrays;
import java.util.List;

/** Builds scenes just to take pictures for the page of the mod */
class GalleryTests {
  private final ClientGameTestContext context;
  private final TestSingleplayerContext game;
  private final BlockPos o;
  private int displays = 0;

  GalleryTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    this.context = context;
    this.game = game;
    this.o = o;
  }

  private void run(String command, Object... args) {
    game.getServer().runCommand(String.format(java.util.Locale.ROOT, command, args));
  }

  private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
    run("fill %d %d %d %d %d %d %s", o.getX() + x1, o.getY() + y1, o.getZ() + z1, o.getX() + x2, o.getY() + y2, o.getZ() + z2, block);
  }

  private void set(int x, int y, int z, String block) {
    run("setblock %d %d %d %s", o.getX() + x, o.getY() + y, o.getZ() + z, block);
  }

  private void camera(double x, double y, double z, double yaw, double pitch) {
    run("tp @a %.2f %.2f %.2f %.1f %.1f", o.getX() + x, o.getY() + y, o.getZ() + z, yaw, pitch);
    context.waitTicks(25);
  }

  /** Makes a tool with the first material in the head, and the rest repeated in the other parts */
  private static ItemStack tool(String name, String... materials) {
    Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("tconstruct", name));
    int count = ToolMaterialHook.stats(((IModifiable)item).getToolDefinition()).size();
    String[] all = new String[count];
    for (int i = 0; i < count; i++) {
      all[i] = materials[i < materials.length ? i : materials.length - 1];
    }
    return ClientTests.tool(item, -1, null, all);
  }

  /** Shows an item floating, turned around the axis which looks at the camera */
  private void show(ItemStack stack, double x, double y, double z, double scale, double yaw, double roll) {
    String tag = "gallery" + displays++;
    double half = Math.toRadians(roll) / 2;
    run("summon minecraft:item_display %.3f %.3f %.3f {Tags:[\"%s\"],Rotation:[%.1ff,0f],transformation:{translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff],left_rotation:[0f,0f,%.4ff,%.4ff],right_rotation:[0f,0f,0f,1f]}}",
        o.getX() + x, o.getY() + y, o.getZ() + z, tag, yaw, scale, scale, scale, Math.sin(half), Math.cos(half));
    game.getServer().runOnServer(server -> {
      for (Entity entity : server.overworld().getAllEntities()) {
        if (entity.entityTags().contains(tag)) {
          entity.getSlot(0).set(stack);
        }
      }
    });
  }

  private void stand(double x, double y, double z, float yaw, ItemStack hand, ItemStack... armor) {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, level);
      stand.snapTo(o.getX() + x, o.getY() + y, o.getZ() + z, yaw, 0);
      stand.setShowArms(true);
      stand.setNoBasePlate(true);
      stand.setRightArmPose(new Rotations(-35, 0, 12));
      stand.setLeftArmPose(new Rotations(5, 0, -8));
      EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
      for (int i = 0; i < armor.length; i++) {
        stand.setItemSlot(slots[i], armor[i]);
      }
      stand.setItemSlot(EquipmentSlot.MAINHAND, hand);
      level.addFreshEntity(stand);
    });
  }

  private static ItemStack[] plate(String plating, String maille) {
    return Arrays.stream(new ArmorType[] {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS})
                 .map(type -> ClientTests.tool(TinkerTools.plateArmor.get(type), -1, null, plating, maille)).toArray(ItemStack[]::new);
  }

  void run() {
    run("gamemode spectator @a");
    run("time set 6000");
    run("kill @e[type=!player]");
    context.runOnClient(client -> {
      client.options.fov().set(55);
      client.options.renderDistance().set(12);
    });
    smeltery();
    armor();
    workshop();
    context.runOnClient(client -> client.options.fov().set(70));
  }

  /** A room with the tables and a wall full of tools */
  private void workshop() {
    fill(-10, -1, -4, 10, 7, 13, "tconstruct:seared_bricks");
    fill(-9, 0, -3, 9, 6, 12, "air");
    fill(-9, -1, -3, 9, -1, 12, "spruce_planks");
    fill(-4, -1, -3, 4, -1, 12, "tconstruct:seared_paver");
    fill(-10, 7, -4, 10, 7, 13, "dark_oak_planks");
    fill(-8, 1, 13, 8, 5, 13, "stripped_spruce_log[axis=x]");
    for (int x : new int[] {-9, 9}) {
      fill(x, 0, 12, x, 6, 12, "dark_oak_log");
    }
    for (int x : new int[] {-9, -3, 3, 9}) {
      fill(x, 6, -3, x, 6, 12, "dark_oak_log[axis=z]");
    }
    for (int z : new int[] {1, 5, 9}) {
      fill(-10, 1, z, -10, 4, z + 1, "tconstruct:clear_glass");
      fill(10, 1, z, 10, 4, z + 1, "tconstruct:clear_glass");
      set(-6, 5, z, "lantern[hanging=true]");
      set(0, 6, z, "lantern[hanging=true]");
      set(6, 5, z, "lantern[hanging=true]");
      fill(-7, 6, z, -5, 6, z, "dark_oak_planks");
      fill(5, 6, z, 7, 6, z, "dark_oak_planks");
    }
    fill(-9, 6, 12, 9, 6, 12, "dark_oak_log[axis=x]");
    fill(-8, 0, 12, 8, 0, 12, "dark_oak_planks");
    set(-8, 0, 11, "tconstruct:tinkers_chest[facing=north]");
    set(-7, 0, 11, "tconstruct:part_chest[facing=north]");
    set(-6, 0, 11, "tconstruct:part_builder[facing=north]");
    set(-5, 0, 11, "tconstruct:crafting_station[facing=north]");
    set(-1, 0, 10, "tconstruct:tinkers_anvil[facing=north]");
    set(1, 0, 10, "tconstruct:scorched_anvil[facing=north]");
    set(5, 0, 11, "tconstruct:tinker_station[facing=north]");
    set(6, 0, 11, "tconstruct:modifier_worktable[facing=north]");
    set(7, 0, 11, "tconstruct:cast_chest[facing=north]");
    // light without a visible source
    for (int x = -8; x <= 8; x += 2) {
      set(x, 5, 10, "light[level=15]");
      set(x, 3, 11, "light[level=15]");
      set(x, 2, 8, "light[level=15]");
      set(x, 5, 4, "light[level=15]");
      set(x, 2, 0, "light[level=15]");
    }
    String[][] wall = {
      {"sledge_hammer", "cobalt", "wood", "manyullyn", "manyullyn"}, {"cleaver", "manyullyn", "cobalt", "obsidian"}, {"broad_axe", "queens_slime", "wood", "rose_gold"},
      {"excavator", "rose_gold", "wood", "cobalt"}, {"scythe", "hepatizon", "wood", "rose_gold"}, {"vein_hammer", "amethyst_bronze", "wood", "cobalt"},
      {"pickaxe", "manyullyn", "wood", "rose_gold"}, {"sword", "cobalt", "rose_gold", "wood"}, {"hand_axe", "slimesteel", "wood", "cobalt"},
      {"mattock", "hepatizon", "wood", "amethyst_bronze"}, {"kama", "queens_slime", "wood", "cobalt"}, {"dagger", "rose_gold", "wood"}
    };
    int index = 0;
    for (double y : new double[] {4.35, 2.15}) {
      for (int c = 0; c < 6; c++) {
        double x = 6.75 - c * 2.7;
        String[] t = wall[index++];
        show(tool(t[0], Arrays.copyOfRange(t, 1, t.length)), x + 0.5, y, 12.92, List.of("sledge_hammer", "cleaver", "broad_axe", "excavator", "scythe", "vein_hammer").contains(t[0]) ? 1.15 : 1.5, 180, 0);
      }
    }
    // what is being worked on
    camera(0.5, 1.2, 0.2, 0, 0);
    ClientTests.shot(context, "gallery_workshop");
    camera(-6.5, 2.0, 1.5, -30, 5);
    ClientTests.shot(context, "gallery_workshop_side");
    camera(0.5, 1.6, 4.4, 0, 0);
    ClientTests.shot(context, "gallery_tools");
  }

  /** A big smeltery with some metals in layers, pouring them */
  private void smeltery() {
    int x = 40;
    fill(x - 10, -1, -12, x + 10, -1, 14, "deepslate_tiles");
    fill(x - 14, 0, -12, x + 14, 12, 20, "air");
    fill(x - 3, -1, 4, x + 3, -1, 10, "tconstruct:seared_bricks");
    fill(x - 3, 0, 4, x + 3, 4, 10, "tconstruct:seared_bricks");
    fill(x - 2, 0, 5, x + 2, 4, 9, "air");
    fill(x - 2, 2, 4, x + 2, 4, 4, "tconstruct:seared_glass");
    fill(x - 3, 2, 5, x - 3, 4, 9, "tconstruct:seared_glass");
    fill(x + 3, 2, 5, x + 3, 4, 9, "tconstruct:seared_glass");
    fill(x - 1, 0, 4, x + 1, 1, 4, "tconstruct:seared_glass");
    set(x, 0, 4, "tconstruct:seared_fuel_tank");
    set(x, 1, 4, "tconstruct:smeltery_controller[facing=north]");
    for (int side : new int[] {-2, 2}) {
      set(x + side, 1, 4, "tconstruct:seared_drain[facing=north]");
      set(x + side, 0, 3, "tconstruct:seared_basin");
      set(x + side, 1, 3, "tconstruct:seared_faucet[facing=north]");
    }
    // forest around
    for (int i = 0; i < 2; i++) {
      int side = i == 0 ? -9 : 9;
      set(x + side, 0, 5, "tconstruct:seared_bricks_wall");
      set(x + side, 1, 5, "lantern");
      set(x + side, 0, 0, "tconstruct:seared_bricks_wall");
      set(x + side, 1, 0, "lantern");
      set(x + (i == 0 ? -6 : 6), 0, 7, "tconstruct:cobalt_block");
      set(x + (i == 0 ? -7 : 7), 0, 8, "tconstruct:manyullyn_block");
      set(x + (i == 0 ? -7 : 7), 0, 7, "tconstruct:rose_gold_block");
      set(x + (i == 0 ? -7 : 7), 1, 8, "tconstruct:hepatizon_block");
    }
    for (int[] tree : new int[][] {{-12, 17}, {-7, 19}, {-1, 18}, {5, 19}, {11, 17}, {-17, 12}, {17, 11}, {-16, 4}, {18, 3}, {-20, 18}, {21, 18}, {-3, 25}, {8, 26}, {-13, 26}, {16, 25}}) {
      run("place feature minecraft:%s %d %d %d", (tree[0] & 1) == 0 ? "spruce" : "pine", o.getX() + x + tree[0], o.getY(), o.getZ() + tree[1]);
    }
    context.waitTicks(60);
    Fluid[] fluids = {TinkerFluids.moltenGold.get(), TinkerFluids.moltenCobalt.get(), TinkerFluids.moltenManyullyn.get(), TinkerFluids.moltenIron.get()};
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ((ITankBlockEntity)level.getBlockEntity(o.offset(x, 0, 4))).getTank().fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 4000), FluidAction.EXECUTE);
      HeatingStructureBlockEntity smeltery = (HeatingStructureBlockEntity)level.getBlockEntity(o.offset(x, 1, 4));
      System.out.println("GALLERY smeltery " + (smeltery.getStructure() != null) + " " + smeltery.getStructureResult() + " " + smeltery.getTank().getCapacity());
      for (Fluid fluid : fluids) {
        smeltery.getTank().fill(new FluidStack(fluid, smeltery.getTank().getCapacity() * 9 / 40), FluidAction.EXECUTE);
      }
    });
    context.waitTicks(30);
    String[] names = {"gallery_smeltery", "gallery_smeltery_dusk"};
    for (int i = 0; i < 2; i++) {
      run("time set %d", i == 0 ? 3000 : 12400);
      camera(x + 5.7, 2.3, -3.2, 36, 6);
      pour(x);
      ClientTests.shot(context, names[i]);
    }
    camera(x + 0.5, 2.0, -3.6, 0, 2);
    pour(x);
    ClientTests.shot(context, "gallery_smeltery_front");
    run("time set 6000");
  }

  /** Starts both faucets again */
  private void pour(int x) {
    for (int side : new int[] {-2, 2}) {
      set(x + side, 0, 3, "air");
      set(x + side, 1, 3, "air");
      set(x + side, 0, 3, "tconstruct:seared_basin");
      set(x + side, 1, 3, "tconstruct:seared_faucet[facing=north]");
    }
    context.waitTicks(10);
    game.getServer().runOnServer(server -> {
      for (int side : new int[] {-2, 2}) {
        ((FaucetBlockEntity)server.overworld().getBlockEntity(o.offset(x + side, 1, 3))).activate();
      }
    });
    context.waitTicks(30);
  }

  /** Sets of armor with a tool each */
  private void armor() {
    int x = -40;
    fill(x - 16, -1, -8, x + 16, -1, 12, "polished_deepslate");
    fill(x - 12, 0, -8, x + 12, 10, 12, "air");
    fill(x - 16, 0, 7, x + 16, 10, 7, "deepslate_bricks");
    for (int c = -16; c <= 16; c += 4) {
      fill(x + c, 0, 6, x + c, 5, 6, "polished_deepslate_wall");
      set(x + c, 6, 6, "lantern");
    }
    List<ItemStack[]> sets = List.of(plate("cobalt", "rose_gold"), plate("manyullyn", "cobalt"), plate("queens_slime", "hepatizon"), plate("rose_gold", "manyullyn"));
    List<ItemStack> hands = List.of(tool("sword", "manyullyn", "cobalt", "wood"), tool("sledge_hammer", "cobalt", "wood", "manyullyn"), tool("broad_axe", "rose_gold", "wood", "queens_slime"), tool("cleaver", "queens_slime", "cobalt", "wood"));
    for (int i = 0; i < 4; i++) {
      int px = x + 3 - i * 2;
      set(px, 0, 4, "polished_deepslate");
      set(px, 3, 2, "light[level=15]");
      set(px, 4, 5, "light[level=15]");
      stand(px + 0.5, 1, 4.5, 180, hands.get(i), sets.get(i));
    }
    camera(x + 0.5, 1.5, 0.0, 0, 5);
    ClientTests.shot(context, "gallery_armor");
    camera(x + 5.0, 1.3, 1.2, 46, 0);
    ClientTests.shot(context, "gallery_armor_side");
  }
}
