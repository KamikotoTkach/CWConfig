package ru.cwcode.tkach.config.jackson.yaml.comment;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import ru.cwcode.tkach.config.annotation.Description;

import java.util.List;

/**
 * Turns {@link Description} on a field of any serialized class into a comment above its key.
 * Needs a {@link CommentingYamlGenerator}; with any other generator it writes nothing.
 */
public final class DescriptionComments {
  public static final String MODULE = "cwconfigDescriptionComments";

  private DescriptionComments() {
  }

  public static SimpleModule module() {
    SimpleModule module = new SimpleModule(MODULE);
    module.setSerializerModifier(new BeanSerializerModifier() {
      @Override
      public List<BeanPropertyWriter> changeProperties(SerializationConfig config, BeanDescription description,
                                                       List<BeanPropertyWriter> properties) {
        properties.replaceAll(property -> {
          Description annotation = property.getAnnotation(Description.class);
          return annotation == null ? property : new DescribedPropertyWriter(property, annotation.value());
        });
        return properties;
      }
    });
    return module;
  }

  private static final class DescribedPropertyWriter extends BeanPropertyWriter {
    private final String[] lines;

    private DescribedPropertyWriter(BeanPropertyWriter base, String[] lines) {
      super(base);
      this.lines = lines;
    }

    @Override
    public void serializeAsField(Object bean, JsonGenerator gen, SerializerProvider prov) throws Exception {
      boolean skipped = _suppressNulls && _nullSerializer == null && get(bean) == null;
      if (gen instanceof CommentingYamlGenerator commenting && !skipped) {
        commenting.writeKeyComment(lines);
      }
      super.serializeAsField(bean, gen, prov);
    }
  }
}
