package ru.cwcode.tkach.locale;

import java.util.List;

/**
 * Picks the word form for a number. The rule follows the number of forms: three are Russian
 * ({@code час, часа, часов}), two are English-like ({@code hour, hours}), one is used as is.
 */
public final class Plural {
  private Plural() {
  }

  public static String choose(long number, List<String> forms) {
    if (forms == null || forms.isEmpty()) return "";
    if (forms.size() == 1) return forms.get(0);

    long n = Math.abs(number);
    if (forms.size() == 2) return n == 1 ? forms.get(0) : forms.get(1);

    long lastTwo = n % 100;
    long last = n % 10;
    if (lastTwo >= 11 && lastTwo <= 14) return forms.get(2);
    if (last == 1) return forms.get(0);
    if (last >= 2 && last <= 4) return forms.get(1);
    return forms.get(2);
  }
}
