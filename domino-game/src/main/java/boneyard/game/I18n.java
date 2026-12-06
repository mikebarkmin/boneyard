package boneyard.game;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Translations. All visible text lives in {@code i18n/messages_<lang>.properties}; code only uses
 * keys. Placeholders are written {0}, {1}, ... and replaced in order.
 */
public final class I18n {

  public static final String[] LANGUAGES = {"en", "de"};

  private static ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", Locale.ENGLISH);
  private static String language = "en";

  private I18n() {}

  public static void setLanguage(String lang) {
    language = lang;
    bundle = ResourceBundle.getBundle("i18n.messages", Locale.forLanguageTag(lang));
  }

  public static String language() {
    return language;
  }

  /** @return the text for a key, with {0}, {1}, ... replaced, or the key itself if it is missing */
  public static String t(String key, Object... args) {
    String text;
    try {
      text = bundle.getString(key);
    } catch (MissingResourceException e) {
      return key;
    }
    for (int i = 0; i < args.length; i++) {
      text = text.replace("{" + i + "}", String.valueOf(args[i]));
    }
    return text;
  }

  public static boolean has(String key) {
    return bundle.containsKey(key);
  }
}
