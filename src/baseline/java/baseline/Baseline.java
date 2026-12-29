package baseline;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Only opens a world, to compare the game with and without the mod */
public class Baseline implements FabricClientGameTest {
  @Override
  public void runTest(ClientGameTestContext context) {
    try (var game = context.worldBuilder().create()) {
      context.waitTicks(100);
    }
  }
}
