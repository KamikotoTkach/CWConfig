package ru.cwcode.tkach.config.jackson.yaml.comment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import ru.cwcode.tkach.config.annotation.Description;
import ru.cwcode.tkach.config.jackson.ConfigMappers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class DescriptionCommentsTest {
  private final ObjectMapper mapper = ConfigMappers.yaml();

  @Test
  public void commentsTopLevelAndNestedFieldsAtTheirIndent() throws Exception {
    String yaml = mapper.writeValueAsString(new Root());

    assertEquals("""
                   ---
                   #Имя профиля
                   name: main
                   nameFormat: x
                   reward:
                     #Сколько выдать
                     #за один раз
                     amount: 5
                     item: stone
                   rewards:
                   - #Сколько выдать
                     #за один раз
                     amount: 5
                     item: stone
                   - amount: 5
                     item: stone
                   byKey:
                     a:
                       #Сколько выдать
                       #за один раз
                       amount: 5
                       item: stone
                     b:
                       amount: 5
                       item: stone
                   """, yaml);
  }

  @Test
  public void commentedYamlReadsBack() throws Exception {
    Root root = mapper.readValue(mapper.writeValueAsString(new Root()), Root.class);

    assertEquals("main", root.name);
    assertEquals(2, root.rewards.size());
    assertEquals(5, root.byKey.get("b").amount);
  }

  @Test
  public void nullFieldStillCarriesItsComment() throws Exception {
    Root root = new Root();
    root.name = null;

    String yaml = mapper.writeValueAsString(root);

    assertEquals("#Имя профиля\nname: null", yaml.lines().skip(1).limit(2).reduce((a, b) -> a + "\n" + b).orElseThrow());
    assertNull(mapper.readValue(yaml, Root.class).name);
  }

  static class Root {
    @Description("Имя профиля")
    String name = "main";
    String nameFormat = "x";
    Reward reward = new Reward();
    List<Reward> rewards = List.of(new Reward(), new Reward());
    Map<String, Reward> byKey = new LinkedHashMap<>(Map.of("a", new Reward()));

    {
      byKey.put("b", new Reward());
    }
  }

  static class Reward {
    @Description({"Сколько выдать", "за один раз"})
    int amount = 5;
    String item = "stone";
  }
}
