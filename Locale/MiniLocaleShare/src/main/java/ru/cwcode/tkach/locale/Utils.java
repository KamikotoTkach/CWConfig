package ru.cwcode.tkach.locale;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;
import ru.cwcode.tkach.locale.placeholders.CustomPlaceholderType;
import ru.cwcode.tkach.locale.placeholders.PlaceholderType;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Utils {
  /** {@code <if:locked>} / {@code <if:!locked>}: the line stays only when the condition holds. */
  public static final Pattern CONDITION = Pattern.compile("<if:(!?)['\"]?([\\w.\\-]+)['\"]?>", Pattern.CASE_INSENSITIVE);

  /** Separates a collection key from an element index in the generated per-element tag names. */
  public static final String ELEMENT_SEPARATOR = "--";

  /**
   * Prepares multiline text: drops lines whose {@code <if:…>} condition fails, then expands every
   * {@code <collection>} into one line per element. Elements are added to {@code placeholders} as
   * {@code <collection--N>} and converted by the type registry, so element tag arguments work
   * ({@code <heroes:level>}). A tag whose first argument is not a declared element argument is a
   * separator ({@code <players:', '>}) and is left for the platform to join into one line.
   * Pass a copy: {@code placeholders} gains the element entries.
   */
  public static List<String> replaceMultilinePlaceholders(List<String> original, Placeholders placeholders) {
    List<String> result = applyConditions(original, placeholders.getRaw());

    for (Map.Entry<String, Object> entry : new ArrayList<>(placeholders.getRaw().entrySet())) {
      if (entry.getValue() instanceof Collection<?>) {
        result = expandCollection(result, entry.getKey(), (Collection<?>) entry.getValue(), placeholders);
      }
    }

    return result;
  }

  public static List<String> applyConditions(List<String> lines, Map<String, Object> rawPlaceholders) {
    List<String> result = new ArrayList<>(lines.size());

    for (String line : lines) {
      Matcher matcher = CONDITION.matcher(line);
      boolean keep = true;
      boolean found = false;

      while (matcher.find()) {
        found = true;
        boolean negated = !matcher.group(1).isEmpty();
        boolean holds = isTruthy(rawPlaceholders.get(matcher.group(2).toLowerCase(Locale.ROOT)));
        if (holds == negated) keep = false;
      }

      if (!found) {
        result.add(line);
      } else if (keep) {
        result.add(CONDITION.matcher(line).replaceAll(""));
      }
    }

    return result;
  }

  /**
   * {@code false}, {@code null}, an empty string, collection, optional or component are false; so is the
   * string {@code "false"} — Velocity stores boolean placeholders as text.
   */
  public static boolean isTruthy(@Nullable Object value) {
    if (value == null) return false;
    if (value instanceof Boolean) return (Boolean) value;
    if (value instanceof CharSequence) return ((CharSequence) value).length() > 0 && !"false".equalsIgnoreCase(value.toString());
    if (value instanceof Collection<?>) return !((Collection<?>) value).isEmpty();
    if (value instanceof Optional<?>) return ((Optional<?>) value).isPresent();
    if (value instanceof Component) return !Component.empty().equals(value);
    return true;
  }

  /** The custom type of the collection's elements, when they have one. */
  public static @Nullable CustomPlaceholderType<?> elementType(Collection<?> elements) {
    MiniLocale locale = MiniLocale.getInstance();
    if (locale == null) return null;

    for (Object element : elements) {
      if (element == null) continue;
      PlaceholderType<?> type = locale.placeholderTypesRegistry().findMatchingType(element);
      return type instanceof CustomPlaceholderType<?> ? (CustomPlaceholderType<?>) type : null;
    }
    return null;
  }

  /** Strings keep the legacy {@code &} codes they could always contain. */
  public static Object elementValue(Object element) {
    return element instanceof String ? LegacyToMiniMessageReplacer.replace((String) element) : element;
  }

  private static List<String> expandCollection(List<String> lines, String key, Collection<?> values, Placeholders placeholders) {
    List<Object> elements = new ArrayList<>(values);
    CustomPlaceholderType<?> elementType = elementType(elements);
    List<String> result = new ArrayList<>(lines.size());
    boolean elementsAdded = false;

    for (String line : lines) {
      List<Integer> nameEnds = expansionPoints(line, key, elementType);
      if (nameEnds.isEmpty()) {
        result.add(line);
        continue;
      }

      if (!elementsAdded) {
        for (int i = 0; i < elements.size(); i++) {
          placeholders.add(key + ELEMENT_SEPARATOR + i, elementValue(elements.get(i)));
        }
        elementsAdded = true;
      }

      for (int i = 0; i < elements.size(); i++) {
        StringBuilder expanded = new StringBuilder(line);
        for (int n = nameEnds.size() - 1; n >= 0; n--) {
          expanded.insert(nameEnds.get(n), ELEMENT_SEPARATOR + i);
        }
        result.add(expanded.toString());
      }
    }

    return result;
  }

  /** Positions right after {@code <key} of the tags that expand into lines. */
  private static List<Integer> expansionPoints(String line, String key, @Nullable CustomPlaceholderType<?> elementType) {
    List<Integer> points = new ArrayList<>();
    String opening = "<" + key;
    int from = 0;

    while (true) {
      int start = line.indexOf(opening, from);
      if (start == -1) return points;

      int nameEnd = start + opening.length();
      from = nameEnd;
      if (nameEnd >= line.length()) return points;

      char next = line.charAt(nameEnd);
      if (next == '>') {
        points.add(nameEnd);
      } else if (next == ':') {
        String firstArgument = firstArgument(line, nameEnd + 1);
        if (elementType != null && elementType.hasArgument(firstArgument)) {
          points.add(nameEnd);
        }
      }
    }
  }

  private static String firstArgument(String line, int start) {
    if (start >= line.length()) return "";

    char quote = line.charAt(start);
    if (quote == '\'' || quote == '"') {
      int end = line.indexOf(quote, start + 1);
      return end == -1 ? line.substring(start + 1) : line.substring(start + 1, end);
    }

    int end = start;
    while (end < line.length() && line.charAt(end) != ':' && line.charAt(end) != '>') end++;
    return line.substring(start, end);
  }
}
