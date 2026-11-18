package ru.cwcode.tkach.config.jackson.module;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import ru.cwcode.tkach.config.data.time.TimeSpan;

import java.io.IOException;

/** {@code 1h 30m} or a bare number of seconds; a bad value is a load error with the expected forms. */
public class TimeSpanDeserializer extends JsonDeserializer<TimeSpan> {
  @Override
  public TimeSpan deserialize(JsonParser parser, DeserializationContext ctxt) throws IOException {
    JsonToken token = parser.currentToken();
    if (token != JsonToken.VALUE_STRING && token != JsonToken.VALUE_NUMBER_INT) {
      return (TimeSpan) ctxt.handleUnexpectedToken(TimeSpan.class, parser);
    }

    String text = parser.getText();
    try {
      return TimeSpan.parse(text);
    } catch (IllegalArgumentException | ArithmeticException e) {
      throw ctxt.weirdStringException(text, TimeSpan.class, e.getMessage());
    }
  }
}
