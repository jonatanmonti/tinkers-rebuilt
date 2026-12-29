package slimeknights.mantle.platform.legacy;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/** Attribute modifiers are now identified by a name instead of an UUID */
public class AttributeHelper {
  private AttributeHelper() {}

  /** Gets the ID for a modifier from its UUID */
  public static Identifier id(UUID uuid) {
    return Identifier.fromNamespaceAndPath("tconstruct", uuid.toString());
  }

  public static AttributeModifier modifier(UUID uuid, String name, double amount, Operation operation) {
    return new AttributeModifier(id(uuid), amount, operation);
  }

  public static AttributeModifier modifier(String name, double amount, Operation operation) {
    return new AttributeModifier(Identifier.fromNamespaceAndPath("tconstruct", clean(name)), amount, operation);
  }

  private static String clean(String name) {
    return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
  }
}
