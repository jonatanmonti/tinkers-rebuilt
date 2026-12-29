package slimeknights.mantle.platform.inject;

/** Knockback set directly on the arrow, vanilla only supports it through the enchantment of the weapon. Implemented by a mixin */
public interface ArrowExtension {
  default int getKnockback() {
    throw new AssertionError("Implemented by mixin");
  }

  default void setKnockback(int knockback) {
    throw new AssertionError("Implemented by mixin");
  }
}
