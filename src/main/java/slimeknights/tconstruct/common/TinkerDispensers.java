package slimeknights.tconstruct.common;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.entity.DispenseFancyArmorStand;
import slimeknights.tconstruct.gadgets.item.ShootProjectileDispenserBehavior;
import slimeknights.tconstruct.shared.block.PlaceBlockDispenserBehavior;
import slimeknights.tconstruct.tools.logic.ModifiableArrowDispenserBehavior;
import slimeknights.tconstruct.tools.logic.ModifiableShurikenDispenserBehavior;

import java.util.List;

/** Types of dispenser behavior used in our datapack */
public class TinkerDispensers {
  private TinkerDispensers() {}

  /** Gets the key of a behavior in our datapack */
  public static ResourceKey<List<DispenseBehavior>> key(String name) {
    return ResourceKey.create(Registries.DISPENSE_BEHAVIOR, TConstruct.getResource(name));
  }

  private static void register(String name, MapCodec<? extends DispenseBehavior> codec) {
    Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, TConstruct.getResource(name), codec);
  }

  /** Registers all types */
  public static void init() {
    register("shoot_throwable", ShootProjectileDispenserBehavior.CODEC);
    register("armor_stand", DispenseFancyArmorStand.CODEC);
    register("place_block", PlaceBlockDispenserBehavior.CODEC);
    register("shoot_arrow", ModifiableArrowDispenserBehavior.CODEC);
    register("shoot_shuriken", ModifiableShurikenDispenserBehavior.CODEC);
  }
}
