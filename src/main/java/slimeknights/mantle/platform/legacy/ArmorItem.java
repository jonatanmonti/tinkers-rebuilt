package slimeknights.mantle.platform.legacy;

import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

/** Item worn in an armor slot */
public class ArmorItem extends Item {
  /** Armor types worn by humanoids, vanilla also has one for animals */
  public static final ArmorType[] TYPES = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};

  /** Base of the attribute modifier IDs for each type */
  public static final java.util.Map<ArmorType,java.util.UUID> ARMOR_MODIFIER_UUID_PER_TYPE = java.util.Map.of(
    ArmorType.BOOTS, java.util.UUID.fromString("845DB27C-C624-495F-8C9F-6020A9A58B6B"),
    ArmorType.LEGGINGS, java.util.UUID.fromString("D8499B04-0E66-4726-AB29-64469D734E0D"),
    ArmorType.CHESTPLATE, java.util.UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E"),
    ArmorType.HELMET, java.util.UUID.fromString("2AD3F246-FEE1-4E67-B886-69FD380BB150"));

  @Getter
  protected final ArmorMaterial material;
  @Getter
  protected final ArmorType type;

  public ArmorItem(ArmorMaterial material, ArmorType type, Properties properties) {
    super(properties.component(net.minecraft.core.component.DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot()).setAsset(net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, net.minecraft.resources.Identifier.parse(material.getName()))).setEquipSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(material.getEquipSound())).setDamageOnHurt(true).build()));
    this.material = material;
    this.type = type;
  }

  public EquipmentSlot getEquipmentSlot() {
    return type.getSlot();
  }

  /** Equips the stack on the entity in front of the dispenser */
  public static boolean dispenseArmor(BlockSource source, ItemStack stack) {
    return net.minecraft.core.dispenser.EquipmentDispenseItemBehavior.dispenseEquipment(source, stack);
  }
}
