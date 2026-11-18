package ru.cwcode.tkach.config.paper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.bukkit.*;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.banner.Pattern;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BlockVector;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import ru.cwcode.tkach.config.jackson.ConfigMappers;
import ru.cwcode.tkach.config.paper.jackson.modules.*;
import ru.cwcode.tkach.config.paper.jackson.modules.configurationSerializable.ConfigurationSerializableDeserializer;
import ru.cwcode.tkach.config.paper.jackson.modules.configurationSerializable.ConfigurationSerializableSerializer;
import ru.cwcode.tkach.config.paper.jackson.modules.configurationSerializable.PotionEffectDeserializer;
import ru.cwcode.tkach.config.paper.jackson.modules.configurationSerializable.PotionEffectSerializer;

import java.util.List;

/**
 * Paper (de)serializers of the library, apart from {@link ConfigMappers} so a test without Bukkit on
 * the classpath can skip them.
 */
public final class PaperConfigMappers {
  public static final String PAPER_MODULE = "cwconfig-paper";

  private PaperConfigMappers() {
  }

  /** {@link ConfigMappers#defaults} plus the Paper module. */
  public static ObjectMapper defaults(ObjectMapper mapper) {
    ConfigMappers.defaults(mapper);
    mapper.registerModule(module());
    return mapper;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public static SimpleModule module() {
    SimpleModule paperModule = new SimpleModule(PAPER_MODULE);

    paperModule.addSerializer(ItemStack.class, new ItemStackSerializer());
    paperModule.addSerializer(PotionEffectType.class, new PotionEffectTypeSerializer(false));
    paperModule.addSerializer(Enchantment.class, new EnchantmentSerializer(false));
    paperModule.addSerializer(OfflinePlayer.class, new OfflinePlayerSerializer(false));
    paperModule.addSerializer(Location.class, new LocationSerializer(false));
    paperModule.addSerializer(Vector.class, new VectorSerializer(false));
    paperModule.addSerializer(BlockVector.class, new BlockVectorSerializer(false));
    paperModule.addSerializer(NamespacedKey.class, new NamespacedKeySerializer(false));
    paperModule.addSerializer(PotionEffect.class, new PotionEffectSerializer());

    paperModule.addKeySerializer(PotionEffectType.class, new PotionEffectTypeSerializer(true));
    paperModule.addKeySerializer(Enchantment.class, new EnchantmentSerializer(true));
    paperModule.addKeySerializer(OfflinePlayer.class, new OfflinePlayerSerializer(true));
    paperModule.addKeySerializer(Location.class, new LocationSerializer(true));
    paperModule.addKeySerializer(Vector.class, new VectorSerializer(true));
    paperModule.addKeySerializer(BlockVector.class, new BlockVectorSerializer(true));
    paperModule.addKeySerializer(NamespacedKey.class, new NamespacedKeySerializer(true));

    paperModule.addDeserializer(ItemStack.class, new ItemStackDeserializer());
    paperModule.addDeserializer(PotionEffectType.class, new PotionEffectTypeDeserializer());
    paperModule.addDeserializer(Enchantment.class, new EnchantmentDeserializer());
    paperModule.addDeserializer(OfflinePlayer.class, new OfflinePlayerDeserializer());
    paperModule.addDeserializer(Location.class, new LocationDeserializer());
    paperModule.addDeserializer(Vector.class, new VectorDeserializer());
    paperModule.addDeserializer(BlockVector.class, new BlockVectorDeserializer());
    paperModule.addDeserializer(PotionEffect.class, new PotionEffectDeserializer());
    paperModule.addDeserializer(NamespacedKey.class, new NamespacedKeyDeserializer());

    paperModule.addKeyDeserializer(PotionEffectType.class, new PotionEffectTypeKeyDeserializer());
    paperModule.addKeyDeserializer(Enchantment.class, new EnchantmentKeyDeserializer());
    paperModule.addKeyDeserializer(OfflinePlayer.class, new OfflinePlayerKeyDeserializer());
    paperModule.addKeyDeserializer(Location.class, new LocationKeyDeserializer());
    paperModule.addKeyDeserializer(Vector.class, new VectorKeyDeserializer());
    paperModule.addKeyDeserializer(BlockVector.class, new BlockVectorKeyDeserializer());
    paperModule.addKeyDeserializer(NamespacedKey.class, new NamespacedKeyKeyDeserializer());

    List.of(Color.class,
            FireworkEffect.class,
            Pattern.class,
            AttributeModifier.class,
            BoundingBox.class)
        .forEach(clazz -> {
          paperModule.addSerializer(clazz, new ConfigurationSerializableSerializer<>());
          paperModule.addDeserializer(clazz, new ConfigurationSerializableDeserializer<>((Class) clazz));
        });

    return paperModule;
  }
}
