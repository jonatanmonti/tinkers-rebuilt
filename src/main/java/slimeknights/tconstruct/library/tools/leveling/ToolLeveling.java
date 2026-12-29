package slimeknights.tconstruct.library.tools.leveling;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.LongTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.nbt.IModDataView;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tools.entity.ThrownTool;

import javax.annotation.Nullable;

/**
 * Tools gain experience when used for their purpose. Each level gives an upgrade slot, and costs twice as much as the previous.
 * The level and experience are kept in the persistent data, so they survive repairing and changing parts.
 */
public class ToolLeveling {
  /** Experience needed for the first level */
  public static final int BASE_EXPERIENCE = 500;
  /** Every this many levels, the tool also gets an ability slot */
  public static final int ABILITY_INTERVAL = 5;
  /** Experience for catching something with a fishing rod, as it takes a lot longer than breaking a block */
  public static final int FISHING_EXPERIENCE = 10;
  /** Keeps the needed experience inside a long, no one is reaching this by playing */
  private static final int MAX_DOUBLINGS = 50;

  public static final Identifier LEVEL = TConstruct.getResource("tool_level");
  public static final Identifier EXPERIENCE = TConstruct.getResource("tool_experience");

  private ToolLeveling() {}

  /** Gets the level from the persistent data */
  public static int getLevel(IModDataView persistentData) {
    return Math.max(0, persistentData.getInt(LEVEL));
  }

  /** Gets the experience since the last level */
  public static long getExperience(IModDataView persistentData) {
    return persistentData.get(EXPERIENCE, (tag, name) -> tag.getLongOr(name, 0));
  }

  /** Gets the experience needed to go from this level to the next */
  public static long getNeeded(int level) {
    return (long)BASE_EXPERIENCE << Math.min(level, MAX_DOUBLINGS);
  }

  /** Checks if the tool can level, same condition as the other sources of extra slots */
  public static boolean canLevel(IToolStackView tool) {
    return tool.hasTag(TinkerTags.Items.BONUS_SLOTS);
  }

  /** Adds the slots from the level, called when building the tool */
  public static void addSlots(IModDataView persistentData, ToolDataNBT volatileData) {
    int level = getLevel(persistentData);
    if (level > 0) {
      volatileData.addSlots(SlotType.UPGRADE, level);
      if (level >= ABILITY_INTERVAL) {
        volatileData.addSlots(SlotType.ABILITY, level / ABILITY_INTERVAL);
      }
    }
  }

  /**
   * Adds experience to a tool used by the entity, leveling up if its enough
   * @param tool    Tool, must be the one held or worn and not a copy
   * @param holder  Entity using it, only players make tools level
   * @param amount  Experience to add
   */
  public static void addExperience(IToolStackView tool, @Nullable Entity holder, int amount) {
    if (amount <= 0 || !(holder instanceof ServerPlayer player) || player.isCreative() || tool.isBroken() || !(tool instanceof ToolStack stack) || !canLevel(tool)) {
      return;
    }
    ToolDataNBT data = stack.getPersistentData();
    int oldLevel = getLevel(data);
    int level = oldLevel;
    long experience = getExperience(data) + amount;
    while (experience >= getNeeded(level)) {
      experience -= getNeeded(level);
      level++;
    }
    data.put(EXPERIENCE, LongTag.valueOf(experience));
    if (level > oldLevel) {
      data.putInt(LEVEL, level);
      stack.rebuildStats();
      boolean ability = level / ABILITY_INTERVAL > oldLevel / ABILITY_INTERVAL;
      Component name = stack.createStack().getHoverName();
      player.sendSystemMessage(Component.translatable(ability ? "tool_level.tconstruct.level_up.ability" : "tool_level.tconstruct.level_up", name, level).withStyle(ChatFormatting.GOLD));
      player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75f, 1);
    }
  }

  /** Adds experience based on the damage caused to a target */
  public static void onDamageDealt(IToolStackView tool, @Nullable Entity attacker, @Nullable LivingEntity target, float damage) {
    // armor stands do not count, as they are free to hit
    if (target != null && target != attacker && damage > 0 && !(target instanceof ArmorStand)) {
      addExperience(tool, attacker, Math.max(1, Math.round(damage)));
    }
  }

  /** If the damage comes from a projectile, adds experience to the launcher that shot it */
  public static void onProjectileDamage(DamageSource source, LivingEntity target, float damage) {
    // thrown tools handle their own damage
    if (source.getDirectEntity() instanceof Projectile projectile && !(projectile instanceof ThrownTool) && source.getEntity() instanceof ServerPlayer player) {
      for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
        if (stack.is(TinkerTags.Items.LAUNCHERS) || stack.is(TinkerTags.Items.STAFFS) || stack.is(TinkerTags.Items.FISHING_RODS)) {
          onDamageDealt(ToolStack.from(stack), player, target, damage);
          return;
        }
      }
    }
  }

  /** Gets the text with the level and experience */
  public static Component getTooltip(IToolStackView tool) {
    IModDataView data = tool.getPersistentData();
    int level = getLevel(data);
    MutableComponent experience = Component.literal(getExperience(data) + " / " + getNeeded(level)).withStyle(ChatFormatting.GOLD);
    return Component.translatable("tool_level.tconstruct.tooltip", Component.literal(Integer.toString(level)).withStyle(ChatFormatting.GOLD), experience);
  }
}
