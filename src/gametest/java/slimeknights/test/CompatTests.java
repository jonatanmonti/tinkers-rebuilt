package slimeknights.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.platform.items.IItemHandler;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.world.TinkerWorld;

/** Checks how our blocks work with vanilla and with other mods */
public class CompatTests {
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  /** Uses the item on a block, and checks the result */
  private static void checkUse(GameTestHelper helper, ItemStack stack, BlockState from, BlockState to) {
    helper.setBlock(POS, from);
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    BlockPos pos = helper.absolutePos(POS);
    stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
    BlockState result = helper.getBlockState(POS);
    // platforms change their sides when placed alone
    helper.assertTrue(result.getBlock() == to.getBlock() && result.getOptionalValue(RotatedPillarBlock.AXIS).equals(to.getOptionalValue(RotatedPillarBlock.AXIS)), "Expected " + to + " after using " + stack + " on " + from + ", got " + result);
    helper.assertTrue(stack.getDamageValue() > 0, stack + " was not damaged");
  }

  @GameTest
  public void axes(GameTestHelper helper) {
    for (boolean vanilla : new boolean[] {true, false}) {
      for (Block[] pair : new Block[][] {
        {TinkerWorld.greenheart.getLog(), TinkerWorld.greenheart.getStrippedLog()}, {TinkerWorld.skyroot.getWood(), TinkerWorld.skyroot.getStrippedWood()},
        {TinkerWorld.bloodshroom.getLog(), TinkerWorld.bloodshroom.getStrippedLog()}, {TinkerWorld.enderbark.getLog(), TinkerWorld.enderbark.getStrippedLog()}, {Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG}
      }) {
        checkUse(helper, axe(vanilla), pair[0].defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X), pair[1].defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X));
      }
      checkUse(helper, axe(vanilla), TinkerCommons.copperPlatform.get(WeatherState.OXIDIZED).defaultBlockState(), TinkerCommons.copperPlatform.get(WeatherState.WEATHERED).defaultBlockState());
      checkUse(helper, axe(vanilla), TinkerCommons.waxedCopperPlatform.get(WeatherState.EXPOSED).defaultBlockState(), TinkerCommons.copperPlatform.get(WeatherState.EXPOSED).defaultBlockState());
    }
    helper.succeed();
  }

  private static ItemStack axe(boolean vanilla) {
    if (vanilla) {
      return new ItemStack(Items.IRON_AXE);
    }
    MaterialNBT materials = MaterialNBT.builder().add(MaterialVariant.of(MaterialVariantId.parse(MaterialIds.iron.toString()))).add(MaterialVariant.of(MaterialVariantId.parse(MaterialIds.wood.toString()))).add(MaterialVariant.of(MaterialVariantId.parse(MaterialIds.wood.toString()))).build();
    return ToolStack.createTool(TinkerTools.handAxe.get(), TinkerTools.handAxe.get().getToolDefinition(), materials).createStack();
  }

  /** A vanilla hopper fills the melter, and another one takes from the chute like chest */
  @GameTest(maxTicks = 100)
  public void hoppers(GameTestHelper helper) {
    helper.setBlock(POS, TinkerSmeltery.searedMelter.get());
    helper.setBlock(POS.above(), Blocks.HOPPER.defaultBlockState());
    helper.getBlockEntity(POS.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.RAW_IRON, 5));
    helper.succeedWhen(() -> {
      IItemHandler melter = helper.getBlockEntity(POS, net.minecraft.world.level.block.entity.BlockEntity.class).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElseThrow(AssertionError::new);
      int count = 0;
      for (int i = 0; i < melter.getSlots(); i++) {
        count += melter.getStackInSlot(i).getCount();
      }
      int hopper = helper.getBlockEntity(POS.above(), HopperBlockEntity.class).getItem(0).getCount();
      helper.assertTrue(count == 3 && hopper == 2, "Melter has " + count + " items, hopper has " + hopper);
    });
  }

  /** Nothing changes until the end of the transaction */
  @GameTest
  public void transactions(GameTestHelper helper) {
    helper.setBlock(POS, TinkerSmeltery.searedTank.get(TankType.FUEL_TANK));
    Storage<FluidVariant> tank = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.UP);
    helper.assertTrue(tank != null, "The tank has no storage");
    FluidVariant lava = FluidVariant.of(Fluids.LAVA);
    try (Transaction transaction = Transaction.openOuter()) {
      check(helper, FluidConstants.BUCKET, tank.insert(lava, FluidConstants.BUCKET, transaction));
    }
    check(helper, 0, amount(tank));
    try (Transaction transaction = Transaction.openOuter()) {
      check(helper, 3 * FluidConstants.BUCKET, tank.insert(lava, 3 * FluidConstants.BUCKET, transaction));
      // the tank fits 4 buckets
      try (Transaction nested = transaction.openNested()) {
        check(helper, FluidConstants.BUCKET, tank.insert(lava, 9 * FluidConstants.BUCKET, nested));
      }
      check(helper, FluidConstants.BUCKET / 2, tank.insert(lava, FluidConstants.BUCKET / 2, transaction));
      check(helper, 0, tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction));
      transaction.commit();
    }
    check(helper, 7 * FluidConstants.BUCKET / 2, amount(tank));
    try (Transaction transaction = Transaction.openOuter()) {
      check(helper, FluidConstants.BUCKET, tank.extract(lava, FluidConstants.BUCKET, transaction));
      transaction.commit();
    }
    check(helper, 5 * FluidConstants.BUCKET / 2, amount(tank));

    helper.setBlock(POS, TinkerSmeltery.searedMelter.get());
    Storage<ItemVariant> melter = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.UP);
    helper.assertTrue(melter != null, "The melter has no storage");
    ItemVariant iron = ItemVariant.of(Items.RAW_IRON);
    try (Transaction transaction = Transaction.openOuter()) {
      check(helper, 3, melter.insert(iron, 10, transaction));
      transaction.commit();
    }
    check(helper, 3, amount(melter));
    try (Transaction transaction = Transaction.openOuter()) {
      check(helper, 1, melter.extract(iron, 1, transaction));
    }
    check(helper, 3, amount(melter));
    try (Transaction transaction = Transaction.openOuter()) {
      check(helper, 1, melter.extract(iron, 1, transaction));
      transaction.commit();
    }
    check(helper, 2, amount(melter));
    helper.succeed();
  }

  private static void check(GameTestHelper helper, long expected, long found) {
    helper.assertTrue(expected == found, "Expected " + expected + ", got " + found);
  }

  private static <T> long amount(Storage<T> storage) {
    long amount = 0;
    for (var view : storage) {
      amount += view.getAmount();
    }
    return amount;
  }
}
