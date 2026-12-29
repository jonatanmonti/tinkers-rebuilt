package slimeknights.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import slimeknights.mantle.registration.MantleAttributes;

/** Checks that the pieces in Mantle work ingame */
public class MantleTests {
  @GameTest
  public void playerHasAttributes(GameTestHelper helper) {
    double value = helper.makeMockPlayer(GameType.SURVIVAL).getAttributeValue(MantleAttributes.EXPERIENCE_MULTIPLIER.holder());
    helper.assertTrue(value == 1, "Unexpected experience multiplier " + value);
    helper.succeed();
  }

  @GameTest
  public void zombieKeepsVanillaAttributes(GameTestHelper helper) {
    double health = helper.spawn(EntityTypes.ZOMBIE, 1, 1, 1).getMaxHealth();
    helper.assertTrue(health == 20, "Unexpected zombie health " + health);
    helper.succeed();
  }
}
