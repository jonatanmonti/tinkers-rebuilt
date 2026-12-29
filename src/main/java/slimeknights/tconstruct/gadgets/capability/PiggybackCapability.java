package slimeknights.tconstruct.gadgets.capability;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.legacy.Capability;
import slimeknights.mantle.platform.legacy.CapabilityManager;
import slimeknights.mantle.platform.legacy.CapabilityToken;
import slimeknights.mantle.platform.legacy.AttachCapabilitiesEvent;
import slimeknights.mantle.platform.event.EventPriority;
import slimeknights.tconstruct.TConstruct;

/** Capability logic */
public class PiggybackCapability {
  private static final Identifier ID = TConstruct.getResource("piggyback");
  public static final Capability<PiggybackHandler> PIGGYBACK = CapabilityManager.get(new CapabilityToken<>() {});

  private PiggybackCapability() {}

  /** Registers this capability */
  public static void register() {
    Platform.EVENT_BUS.addGenericListener(Entity.class, PiggybackCapability::attachCapability);
  }

  /** Event listener to attach the capability */
  private static void attachCapability(AttachCapabilitiesEvent<Entity> event) {
    if (event.getObject() instanceof Player) {
      event.addCapability(ID, new PiggybackHandler((Player) event.getObject()));
    }
  }
}
