package slimeknights.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.LongTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.leveling.ToolLeveling;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.ModifierIds;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

import java.util.UUID;

/** Checks the extra slots and the levels of the tools */
public class LevelTests {
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  private static void equal(GameTestHelper helper, Object expected, Object actual, String name) {
    helper.assertTrue(expected.equals(actual), name + ": expected " + expected + ", got " + actual);
  }

  /** Same as the one from the helper, but in survival */
  private static ServerPlayer player(GameTestHelper helper, GameType type) {
    CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
    ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
      @Override
      public GameType gameMode() {
        return type;
      }
    };
    Connection connection = new Connection(PacketFlow.SERVERBOUND);
    new EmbeddedChannel(connection);
    helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
    player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(POS)));
    return player;
  }

  /** Builds a tool with the first materials that fit */
  private static ItemStack tool(IModifiable item) {
    return ToolBuildHandler.buildItemRandomMaterials(item, RandomSource.create(0));
  }

  private static void check(GameTestHelper helper, ItemStack stack, int level, long experience) {
    ToolStack tool = ToolStack.from(stack);
    equal(helper, level, ToolLeveling.getLevel(tool.getPersistentData()), "Level");
    equal(helper, experience, ToolLeveling.getExperience(tool.getPersistentData()), "Experience");
  }

  private static void mine(GameTestHelper helper, ServerPlayer player, Block block, int times) {
    for (int i = 0; i < times; i++) {
      player.getMainHandItem().mineBlock(helper.getLevel(), block.defaultBlockState(), helper.absolutePos(POS), player);
    }
  }

  /** Applies items to a tool in the station */
  private static ItemStack apply(GameTestHelper helper, ItemStack tool, ItemStack... items) {
    helper.setBlock(POS, TinkerTables.tinkerStation.get());
    TinkerStationBlockEntity station = helper.getBlockEntity(POS, TinkerStationBlockEntity.class);
    for (int i = 0; i < 4; i++) {
      station.setItem(i, i == 0 ? tool.copy() : i <= items.length ? items[i - 1] : ItemStack.EMPTY);
    }
    return station.calcResult(null).copy();
  }

  @GameTest
  public void extraSlots(GameTestHelper helper) {
    ItemStack stack = TinkersTests.pickaxe(helper, MaterialIds.iron);
    int slots = ToolStack.from(stack).getFreeSlots(SlotType.UPGRADE);
    ItemStack[][] recipes = {{new ItemStack(Items.DIAMOND), new ItemStack(Items.GOLD_BLOCK)}, {new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), new ItemStack(Items.DIAMOND_BLOCK)}, {new ItemStack(Items.NETHER_STAR)}};
    String[] names = {"opulent", "exalted", "stellar"};
    for (int i = 0; i < 3; i++) {
      ItemStack result = apply(helper, stack, recipes[i]);
      helper.assertTrue(!result.isEmpty(), names[i] + " was not applied");
      equal(helper, 1, ToolStack.from(result).getModifierLevel(new ModifierId("tconstruct", names[i])), names[i]);
      equal(helper, slots + i + 1, ToolStack.from(result).getFreeSlots(SlotType.UPGRADE), "Slots after " + names[i]);
      stack = result;
      helper.assertTrue(apply(helper, stack, recipes[i]).isEmpty(), names[i] + " was applied twice");
    }
    // those with similar items keep working
    equal(helper, 1, ToolStack.from(apply(helper, stack, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE))).getModifierLevel(ModifierIds.shiny), "Shiny");
    equal(helper, 1, ToolStack.from(apply(helper, stack, new ItemStack(Items.DIAMOND))).getModifierLevel(ModifierIds.diamond), "Diamond");
    helper.succeed();
  }

  @GameTest
  public void levelMining(GameTestHelper helper) {
    ServerPlayer player = player(helper, GameType.SURVIVAL);
    ItemStack stack = TinkersTests.pickaxe(helper, MaterialIds.iron);
    ToolStack tool = ToolStack.from(stack);
    int upgrades = tool.getFreeSlots(SlotType.UPGRADE), abilities = tool.getFreeSlots(SlotType.ABILITY);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    mine(helper, player, Blocks.STONE, 3);
    check(helper, player.getMainHandItem(), 0, 3);
    // not its job, or free
    mine(helper, player, Blocks.DIRT, 3);
    mine(helper, player, Blocks.SHORT_GRASS, 3);
    check(helper, player.getMainHandItem(), 0, 3);
    // each level doubles
    long[] needed = {500, 1000, 2000, 4000, 8000};
    for (int level = 0; level < needed.length; level++) {
      equal(helper, needed[level], ToolLeveling.getNeeded(level), "Needed for level " + (level + 1));
      ToolStack.from(player.getMainHandItem()).getPersistentData().put(ToolLeveling.EXPERIENCE, LongTag.valueOf(needed[level] - 1));
      mine(helper, player, Blocks.STONE, 1);
      check(helper, player.getMainHandItem(), level + 1, 0);
      tool = ToolStack.from(player.getMainHandItem());
      equal(helper, upgrades + level + 1, tool.getFreeSlots(SlotType.UPGRADE), "Upgrades at level " + (level + 1));
      equal(helper, abilities + (level + 1) / 5, tool.getFreeSlots(SlotType.ABILITY), "Abilities at level " + (level + 1));
    }
    // the slot can be used, and the level stays when changing the tool
    ItemStack result = apply(helper, player.getMainHandItem(), new ItemStack(Items.REDSTONE, 45));
    check(helper, result, 5, 0);
    equal(helper, upgrades + 4, ToolStack.from(result).getFreeSlots(SlotType.UPGRADE), "Upgrades after redstone");
    result = apply(helper, result, slimeknights.tconstruct.tools.TinkerToolParts.pickHead.get().withMaterial(MaterialIds.cobalt));
    helper.assertTrue(!result.isEmpty(), "Head was not replaced");
    check(helper, result, 5, 0);
    equal(helper, MaterialIds.cobalt.toString(), ToolStack.from(result).getMaterial(0).getId().toString(), "New head");
    // a lot at once skips levels, and huge levels do not overflow
    tool = ToolStack.from(player.getMainHandItem());
    tool.getPersistentData().putInt(ToolLeveling.LEVEL, 0);
    ToolLeveling.addExperience(tool, player, 1600);
    check(helper, player.getMainHandItem(), 2, 100);
    helper.assertTrue(ToolLeveling.getNeeded(1000) > 0, "Overflow");
    // broken tools do not learn
    tool.setDamage(100000);
    mine(helper, player, Blocks.STONE, 1);
    check(helper, player.getMainHandItem(), 2, 100);
    helper.getLevel().getServer().getPlayerList().remove(player);
    helper.succeed();
  }

  @GameTest
  public void creativeDoesNotLevel(GameTestHelper helper) {
    ServerPlayer player = player(helper, GameType.CREATIVE);
    player.setItemInHand(InteractionHand.MAIN_HAND, TinkersTests.pickaxe(helper, MaterialIds.iron));
    mine(helper, player, Blocks.STONE, 3);
    check(helper, player.getMainHandItem(), 0, 0);
    helper.getLevel().getServer().getPlayerList().remove(player);
    helper.succeed();
  }

  @GameTest
  public void levelFighting(GameTestHelper helper) {
    ServerPlayer player = player(helper, GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, tool(TinkerTools.sword.get()));
    // the attributes of the tool are only added when the player ticks
    player.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(30);
    // stands are free to hit
    ToolAttackUtil.attackEntity(player.getMainHandItem(), player, helper.spawn(EntityTypes.ARMOR_STAND, POS.above()));
    check(helper, player.getMainHandItem(), 0, 0);
    LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, POS.above());
    ToolAttackUtil.attackEntity(player.getMainHandItem(), player, golem);
    long dealt = Math.round(golem.getMaxHealth() - golem.getHealth());
    helper.assertTrue(dealt > 0, "The golem was not hurt");
    check(helper, player.getMainHandItem(), 0, dealt);

    // the bow learns from its arrows
    player.setItemInHand(InteractionHand.MAIN_HAND, tool(TinkerTools.longbow.get()));
    LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, POS.above());
    Projectile arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), player.getMainHandItem());
    cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow((Arrow)arrow, player), 4);
    check(helper, player.getMainHandItem(), 0, 4);
    helper.getLevel().getServer().getPlayerList().remove(player);
    helper.succeed();
  }
}
