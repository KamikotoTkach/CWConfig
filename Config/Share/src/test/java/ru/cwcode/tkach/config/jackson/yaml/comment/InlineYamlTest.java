package ru.cwcode.tkach.config.jackson.yaml.comment;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.junit.Test;
import ru.cwcode.tkach.config.annotation.Description;
import ru.cwcode.tkach.config.jackson.ConfigMappers;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class InlineYamlTest {
  private final ObjectMapper mapper = ConfigMappers.yaml();

  @Test
  public void inlineValueStaysInOneLineAndReadsBack() throws Exception {
    String yaml = mapper.writeValueAsString(new Root());

    assertEquals("""
                   ---
                   inline: {text: "a, b", axes: [0, 0.5, 1], note: {amount: 1}}
                   block:
                   - 1
                   - 2
                   """, yaml);
    assertEquals(Map.of("inline", Map.of("text", "a, b", "axes", List.of(0, 0.5, 1), "note", Map.of("amount", 1)),
                        "block", List.of(1, 2)), mapper.readValue(yaml, Map.class));
  }

  static class Root {
    @JsonSerialize(using = InlineSerializer.class)
    Object inline = "";
    List<Integer> block = List.of(1, 2);
  }

  static class Note {
    @Description("Skipped inside an inline value")
    int amount = 1;
  }

  static class InlineSerializer extends JsonSerializer<Object> {
    @Override
    public void serialize(Object value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
      CommentingYamlGenerator yaml = (CommentingYamlGenerator) gen;
      boolean previous = yaml.setInline(true);
      gen.writeStartObject();
      gen.writeStringField("text", "a, b");
      gen.writeObjectField("axes", List.of(0, 0.5, 1));
      gen.writeObjectField("note", new Note());
      gen.writeEndObject();
      yaml.setInline(previous);
    }
  }
}
