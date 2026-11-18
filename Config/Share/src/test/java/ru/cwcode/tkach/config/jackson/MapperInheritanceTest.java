package ru.cwcode.tkach.config.jackson;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.InjectableValues;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import ru.cwcode.tkach.config.base.ConfigPersistOptions;
import ru.cwcode.tkach.config.base.ConfigPlatform;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfig;
import ru.cwcode.tkach.config.jackson.yaml.YmlConfigManager;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

public class MapperInheritanceTest {
  private static final String EMPTY = "name: plain\n";
  private static final String WITH_CIRCLE = "shape:\n  type: circle\n  radius: 2\n";

  @Test
  public void subtypeRegisteredAfterFirstReadIsSeen() {
    YmlConfigManager manager = manager();
    assertNotNull(read(manager, EMPTY));
    assertNull(read(manager, WITH_CIRCLE));

    manager.registerSubtype(Circle.class, "circle");

    Holder holder = read(manager, WITH_CIRCLE);
    assertEquals(2, ((Circle) holder.shape).radius);
  }

  @Test
  public void childSeesParentSubtypeRegisteredLater() {
    YmlConfigManager parent = manager();
    YmlConfigManager child = manager();
    child.inherit(parent);
    assertNull(read(child, WITH_CIRCLE));

    parent.registerSubtype(Circle.class, "circle");

    assertNotNull(read(child, WITH_CIRCLE));
  }

  @Test
  public void grandchildSeesModulesRegisteredBeforeInherit() {
    YmlConfigManager root = manager();
    root.registerSubtype(Circle.class, "circle");
    YmlConfigManager middle = manager();
    YmlConfigManager leaf = manager();
    leaf.inherit(middle);

    middle.inherit(root);

    assertNotNull(read(leaf, WITH_CIRCLE));
  }

  @Test
  public void configureObjectMapperIncludesInheritedModules() throws Exception {
    YmlConfigManager parent = manager();
    YmlConfigManager child = manager();
    child.inherit(parent);
    parent.registerSubtype(Circle.class, "circle");

    ObjectMapper webEditorMapper = new ObjectMapper();
    child.jacksonMapper().configureObjectMapper(webEditorMapper);

    Holder holder = webEditorMapper.readValue("{\"shape\":{\"type\":\"circle\",\"radius\":3}}", Holder.class);
    assertEquals(3, ((Circle) holder.shape).radius);
  }

  @Test
  public void externalSettingsSurviveRegistration() {
    YmlConfigManager manager = manager();
    InjectableValues injectableValues = new InjectableValues.Std();
    manager.jacksonMapper().getMapper().setInjectableValues(injectableValues);

    manager.registerSubtype(Circle.class, "circle");

    assertSame(injectableValues, manager.jacksonMapper().getMapper().getInjectableValues());
  }

  @Test(expected = IllegalArgumentException.class)
  public void inheritanceCycleIsRejected() {
    YmlConfigManager parent = manager();
    YmlConfigManager child = manager();
    child.inherit(parent);

    parent.inherit(child);
  }

  @Test
  public void configMapperCopyKeepsType() {
    ObjectMapper copy = ConfigMappers.yaml().copy();

    assertTrue(copy instanceof ConfigObjectMapper);
  }

  @Test
  public void defaultsReadDigitCharacters() throws Exception {
    Symbol symbol = ConfigMappers.yaml().readValue("symbol: 1\n", Symbol.class);

    assertEquals('1', symbol.symbol);
  }

  private static Holder read(YmlConfigManager manager, String yaml) {
    return manager.mapper().map(yaml, Holder.class, new ConfigPersistOptions()).getConfig().orElse(null);
  }

  private static YmlConfigManager manager() {
    return new YmlConfigManager(new Platform("mapper-test-" + UUID.randomUUID()));
  }

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
  public interface Shape {
  }

  public static class Circle implements Shape {
    int radius;
  }

  public static class Holder extends YmlConfig {
    String name;
    Shape shape;
  }

  public static class Symbol {
    char symbol;
  }

  private record Platform(String name) implements ConfigPlatform {
    @Override
    public List<Module> additionalJacksonModules() {
      return List.of();
    }

    @Override
    public void info(String message) {
    }

    @Override
    public void warning(String message) {
    }

    @Override
    public void runAsync(Runnable runnable) {
      runnable.run();
    }

    @Override
    public void schedule(Runnable runnable, Duration frequency, boolean async) {
    }

    @Override
    public Path dataFolder() {
      return Path.of("build", name);
    }

    @Override
    public void disable() {
    }
  }
}
