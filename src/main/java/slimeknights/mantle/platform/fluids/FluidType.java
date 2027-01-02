package slimeknights.mantle.platform.fluids;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import lombok.Getter;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.platform.common.SoundAction;
import slimeknights.mantle.platform.common.SoundActions;
import slimeknights.mantle.platform.registries.PlatformRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Shared properties of the still and flowing form of a fluid */
@Getter
public class FluidType {
  /** Checks if the entity reaches the surface of the fluid at the given position */
  public static boolean isTouching(Entity entity, Level level, BlockPos pos) {
    FluidState state = level.getFluidState(pos);
    return !state.isEmpty() && entity.getBoundingBox().minY < pos.getY() + state.getHeight(level, pos) && entity.getBoundingBox().maxY > pos.getY();
  }

  /** Amount of fluid in a bucket, in millibuckets */
  public static final int BUCKET_VOLUME = 1000;

  public static final FluidType EMPTY = new FluidType(Properties.create().descriptionId("block.minecraft.air").density(0).temperature(0).viscosity(0));
  public static final FluidType WATER = new FluidType(Properties.create().descriptionId("block.minecraft.water")
    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY).sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH));
  public static final FluidType LAVA = new FluidType(Properties.create().descriptionId("block.minecraft.lava").lightLevel(15).density(3000).viscosity(6000).temperature(1300)
    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA));

  @Nullable
  private String descriptionId;
  private final int lightLevel, density, temperature, viscosity;
  private final Rarity rarity;
  private final Map<SoundAction,SoundEvent> sounds;
  /** Strength of the current */
  private final double motionScale;
  /** If true, puts out entities on fire */
  private final boolean canExtinguish;
  /** If true, players can swim inside and mobs float */
  private final boolean canSwim;
  /** If true, entities run out of air inside */
  private final boolean canDrown;

  public FluidType(Properties properties) {
    this.descriptionId = properties.descriptionId;
    this.lightLevel = properties.lightLevel;
    this.density = properties.density;
    this.temperature = properties.temperature;
    this.viscosity = properties.viscosity;
    this.rarity = properties.rarity;
    this.sounds = Map.copyOf(properties.sounds);
    this.motionScale = properties.motionScale;
    this.canExtinguish = properties.canExtinguish;
    this.canSwim = properties.canSwim;
    this.canDrown = properties.canDrown;
  }

  /** Checks if the entity runs out of air inside this fluid */
  public boolean canDrownIn(LivingEntity entity) {
    return canDrown;
  }

  /** Gets the type for any fluid, including those from vanilla and other mods */
  public static FluidType of(Fluid fluid) {
    if (fluid instanceof ITypedFluid typed) {
      return typed.getFluidType();
    }
    if (fluid == Fluids.EMPTY) return EMPTY;
    if (fluid == Fluids.LAVA) return LAVA;
    if (fluid == Fluids.WATER) return WATER;
    return ForeignFluidTypes.get(fluid);
  }

  public String getDescriptionId() {
    if (descriptionId == null) {
      descriptionId = Util.makeDescriptionId("fluid_type", PlatformRegistries.FLUID_TYPES.getKey(this));
    }
    return descriptionId;
  }

  public Component getDescription() {
    return Component.translatable(getDescriptionId());
  }

  public Component getDescription(FluidStack stack) {
    return getDescription();
  }

  public String getDescriptionId(FluidStack stack) {
    return getDescriptionId();
  }

  public boolean isLighterThanAir() {
    return density <= 0;
  }

  public int getLightLevel(FluidStack stack) { return lightLevel; }
  public int getDensity(FluidStack stack) { return density; }
  public int getTemperature(FluidStack stack) { return temperature; }
  public int getViscosity(FluidStack stack) { return viscosity; }
  public Rarity getRarity(FluidStack stack) { return rarity; }

  @Nullable
  public SoundEvent getSound(SoundAction action) {
    return sounds.get(action);
  }

  @Nullable
  public SoundEvent getSound(FluidStack stack, SoundAction action) {
    return getSound(action);
  }

  /** Gets the bucket item for a fluid, air if it has none */
  public static Item getBucketItem(Fluid fluid) {
    return BuiltInRegistries.ITEM.getValue(fluid.getBucket());
  }

  /** Gets the filled bucket for the given stack */
  public ItemStack getBucket(FluidStack stack) {
    Item bucket = getBucketItem(stack.getFluid());
    ItemStack result = new ItemStack(bucket);
    result.applyComponents(stack.getComponentsPatch());
    return result;
  }

  @Override
  public String toString() {
    return Objects.toString(PlatformRegistries.FLUID_TYPES.getKey(this), "unregistered fluid type");
  }

  /** Builder for the fluid type */
  public static class Properties {
    @Nullable
    private String descriptionId;
    private int lightLevel = 0, density = 1000, temperature = 300, viscosity = 1000;
    private Rarity rarity = Rarity.COMMON;
    private final Map<SoundAction,SoundEvent> sounds = new HashMap<>();

    double motionScale = 0.014;
    boolean canExtinguish = false;
    boolean canSwim = true;
    boolean canDrown = true;
    private Properties() {}

    public static Properties create() {
      return new Properties();
    }

    public Properties descriptionId(String value) { this.descriptionId = value; return this; }
    public Properties lightLevel(int value) { this.lightLevel = value; return this; }
    public Properties density(int value) { this.density = value; return this; }
    public Properties temperature(int value) { this.temperature = value; return this; }
    public Properties viscosity(int value) { this.viscosity = value; return this; }
    public Properties motionScale(double value) { this.motionScale = value; return this; }
    public Properties canSwim(boolean value) { this.canSwim = value; return this; }
    public Properties canDrown(boolean value) { this.canDrown = value; return this; }
    public Properties canExtinguish(boolean value) { this.canExtinguish = value; return this; }
    public Properties rarity(Rarity value) { this.rarity = value; return this; }
    public Properties sound(SoundAction action, SoundEvent sound) { this.sounds.put(action, sound); return this; }
  }
}
