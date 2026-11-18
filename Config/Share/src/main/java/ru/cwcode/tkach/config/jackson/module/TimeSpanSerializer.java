package ru.cwcode.tkach.config.jackson.module;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import ru.cwcode.tkach.config.data.time.TimeSpan;

import java.io.IOException;

/** Writes the text as it was read; a bare number stays a number. */
public class TimeSpanSerializer extends JsonSerializer<TimeSpan> {
  @Override
  public void serialize(TimeSpan value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
    String text = value.text();
    if (!text.isEmpty() && text.chars().allMatch(Character::isDigit)) {
      gen.writeNumber(Long.parseLong(text));
    } else {
      gen.writeString(text);
    }
  }
}
