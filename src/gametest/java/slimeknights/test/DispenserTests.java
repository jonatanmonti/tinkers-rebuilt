package slimeknights.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.AABB;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.world.TinkerWorld;

import java.util.List;

/** Checks dispensers and fluids, both are different since 26.4 */
public class DispenserTests {
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  private static void check(GameTestHelper helper, boolean condition, String message) {
    helper.assertTrue(condition, Component.literal(message));
  }

  /** Fires the item towards the south, and returns what is left in the dispenser */
  private static ItemStack dispense(GameTestHelper helper, ItemStack stack) {
    helper.setBlock(POS.south(), Blocks.AIR);
    helper.setBlock(POS, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
    DispenserBlockEntity dispenser = helper.getBlockEntity(POS, DispenserBlockEntity.class);
    dispenser.setItem(0, stack);
    helper.getBlockState(POS).tick(helper.getLevel(), helper.absolutePos(POS), helper.getLevel().getRandom());
    return dispenser.getItem(0);
  }

  /** Fires the item, expecting it to become an entity */
  private static void shoot(GameTestHelper helper, ItemStack stack, EntityType<?> type) {
    if (stack.has(DataComponents.MAX_DAMAGE) || stack.is(TinkerTools.arrow.get()) || stack.is(TinkerTools.shuriken.get())) {
      ToolStack.ensureInitialized(stack);
    }
    AABB area = new AABB(helper.absolutePos(POS)).inflate(3);
    String name = stack.toString();
    ItemStack left = dispense(helper, stack);
    List<Entity> found = helper.getLevel().getEntitiesOfClass(Entity.class, area, e -> e.getType() == type);
    List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
    check(helper, found.size() == 1 && dropped.isEmpty(), name + " made " + found + ", dropped " + dropped);
    check(helper, left.isEmpty(), name + " was not used");
    found.forEach(Entity::discard);
  }

  @GameTest
  public void projectiles(GameTestHelper helper) {
    shoot(helper, new ItemStack(TinkerGadgets.glowBall.get()), TinkerGadgets.glowBallEntity.get());
    shoot(helper, new ItemStack(TinkerGadgets.efln.get()), TinkerGadgets.eflnEntity.get());
    shoot(helper, new ItemStack(TinkerGadgets.flintShuriken.get()), TinkerGadgets.flintShurikenEntity.get());
    shoot(helper, new ItemStack(TinkerGadgets.quartzShuriken.get()), TinkerGadgets.quartzShurikenEntity.get());
    shoot(helper, new ItemStack(TinkerTools.arrow.get()), TinkerTools.materialArrow.get());
    shoot(helper, new ItemStack(TinkerTools.shuriken.get()), TinkerTools.thrownShuriken.get());
    shoot(helper, new ItemStack(TinkerTools.throwingAxe.get()), TinkerTools.thrownShuriken.get());
    TinkerGadgets.armorStand.forEach((type, item) -> {
      shoot(helper, new ItemStack(item), TinkerGadgets.armorStandEntity.get());
    });
    helper.succeed();
  }

  @GameTest
  public void eggs(GameTestHelper helper) {
    int count = 0;
    for (Item item : BuiltInRegistries.ITEM) {
      if (item instanceof SpawnEggItem && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("tconstruct")) {
        AABB area = new AABB(helper.absolutePos(POS)).inflate(3);
        dispense(helper, new ItemStack(item));
        List<LivingEntity> found = helper.getLevel().getEntitiesOfClass(LivingEntity.class, area);
        check(helper, found.size() == 1, item + " spawned " + found);
        found.forEach(Entity::discard);
        count++;
      }
    }
    check(helper, count > 0, "No spawn eggs");
    helper.succeed();
  }

  /** These three never had a dispenser behavior, so they drop */
  private static final java.util.Set<String> DROPPED = java.util.Set.of("ichor_bucket", "molten_cinderslime_bucket", "molten_knightmetal_bucket");

  @GameTest
  public void buckets(GameTestHelper helper) {
    int count = 0;
    for (Item item : BuiltInRegistries.ITEM) {
      if (item instanceof BucketItem bucket && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("tconstruct") && bucket.getContent() instanceof FlowingFluid fluid && !DROPPED.contains(BuiltInRegistries.ITEM.getKey(item).getPath())) {
        ItemStack left = dispense(helper, new ItemStack(item));
        FluidState state = helper.getBlockState(POS.south()).getFluidState();
        check(helper, left.is(Items.BUCKET) && state.isSource() && state.is(fluid), item + " left " + left + " and placed " + helper.getBlockState(POS.south()));
        // the block is lost by the other method, so call the tick directly
        DispenserBlockEntity dispenser = helper.getBlockEntity(POS, DispenserBlockEntity.class);
        helper.getBlockState(POS).tick(helper.getLevel(), helper.absolutePos(POS), helper.getLevel().getRandom());
        check(helper, dispenser.getItem(0).is(item), item + " was picked up as " + dispenser.getItem(0));
        count++;
      }
    }
    check(helper, count > 40, "Only " + count + " buckets");
    helper.succeed();
  }

  @GameTest
  public void equipment(GameTestHelper helper) {
    Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, POS.south());
    // dispensers only equip mobs able to pick up items
    zombie.setCanPickUpLoot(true);
    for (EquipmentSlot slot : EquipmentSlot.values()) {
      zombie.setItemSlot(slot, ItemStack.EMPTY);
    }
    TinkerTools.plateArmor.forEach((type, item) -> {
      ItemStack stack = new ItemStack(item);
      ToolStack.ensureInitialized(stack);
      dispense(helper, stack);
      check(helper, zombie.getItemBySlot(type.getSlot()).is(item), item + " was not equipped");
    });
    zombie.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
    TinkerWorld.heads.forEach((type, head) -> {
      dispense(helper, new ItemStack(head));
      check(helper, zombie.getItemBySlot(EquipmentSlot.HEAD).is(head.asItem()), type + " head was not equipped");
      zombie.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
    });
    zombie.discard();
    helper.succeed();
  }

  @GameTest
  public void tank(GameTestHelper helper) {
    Block tank = TinkerSmeltery.searedTank.get(TankType.FUEL_TANK);
    ItemStack left = dispense(helper, new ItemStack(tank));
    check(helper, left.isEmpty(), "Tank was not used");
    helper.assertBlockPresent(tank, POS.south());
    helper.succeed();
  }

  /** Places a fluid on top of a pillar, it must spread to the sides and down, or up for ichor */
  @GameTest(maxTicks = 300)
  public void flow(GameTestHelper helper) {
    BlockPos slime = new BlockPos(2, 4, 2);
    BlockPos ichor = new BlockPos(5, 2, 5);
    helper.setBlock(slime.below(), Blocks.STONE);
    helper.setBlock(ichor.above(), Blocks.STONE);
    helper.setBlock(slime, TinkerFluids.earthSlime.getBlock());
    helper.setBlock(ichor, TinkerFluids.ichor.getBlock());
    helper.succeedWhen(() -> {
      FluidState side = helper.getBlockState(slime.north()).getFluidState();
      FluidState down = helper.getBlockState(slime.north().below()).getFluidState();
      check(helper, side.is(TinkerFluids.earthSlime.get()) && !side.isSource(), "Slime did not spread, found " + side);
      check(helper, down.is(TinkerFluids.earthSlime.get()) && down.isFalling(), "Slime did not fall, found " + down);
      FluidState ichorSide = helper.getBlockState(ichor.north()).getFluidState();
      FluidState up = helper.getBlockState(ichor.north().above()).getFluidState();
      check(helper, ichorSide.is(TinkerFluids.ichor.get()) && !ichorSide.isSource(), "Ichor did not spread, found " + ichorSide);
      check(helper, up.is(TinkerFluids.ichor.get()) && up.isFalling(), "Ichor did not rise, found " + up);
      check(helper, helper.getBlockState(ichor.north().below()).getFluidState().isEmpty(), "Ichor fell");
    });
  }
}
