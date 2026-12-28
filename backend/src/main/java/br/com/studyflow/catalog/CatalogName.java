package br.com.studyflow.catalog;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

record CatalogName(String display, String key) {
    private static final Pattern SPACES = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern UNSUPPORTED = Pattern.compile("[\\p{Cc}\\p{Cs}]");
    private static final Pattern LETTER_OR_NUMBER = Pattern.compile("[\\p{L}\\p{N}]");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    static CatalogName from(String input) {
        String spaced = input == null ? "" : SPACES.matcher(input).replaceAll(" ");
        String display = spaced.strip();
        int length = display.codePointCount(0, display.length());
        if (length < 2 || length > 100 || UNSUPPORTED.matcher(spaced).find()
                || !LETTER_OR_NUMBER.matcher(display).find()) {
            throw new CatalogError(BAD_REQUEST, "invalid_name");
        }
        String decomposed = Normalizer.normalize(display.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return new CatalogName(display, MARKS.matcher(decomposed).replaceAll(""));
    }
}
