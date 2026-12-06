/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.privacy;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds e-mail addresses, phone numbers, card numbers and street addresses in free text. Pure text in, positions
 * out: nothing here logs, stores or sends the input. Look-alike digits and full-width characters are read as plain
 * ones, so "６１２ ５５５ ０１９９" is still a phone number.
 */
public final class PiiDetector {
    public enum Kind { EMAIL, PHONE, CARD, ADDRESS }

    /** What to look for; {@code minPhoneDigits} is clamped to 6..12. */
    public record Options(boolean email, boolean phone, boolean card, boolean address, int minPhoneDigits) {
        public static final Options ALL = new Options(true, true, true, true, 7);

        public Options {
            minPhoneDigits = Math.max(6, Math.min(12, minPhoneDigits));
        }
    }

    /** A hit as positions in the ORIGINAL text, {@code end} exclusive. */
    public record Span(Kind kind, int start, int end) {}

    public record Result(String text, List<Span> spans) {
        public boolean found() {
            return !spans.isEmpty();
        }

        public int count() {
            return spans.size();
        }

        public Set<Kind> kinds() {
            Set<Kind> kinds = EnumSet.noneOf(Kind.class);
            spans.forEach(s -> kinds.add(s.kind()));
            return kinds;
        }

        /** The text with every hit replaced by {@link #MASK}. */
        public String masked() {
            return mask(text, spans, 0);
        }
    }

    public static final String MASK = "***";

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    private static final Pattern EMAIL = Pattern.compile(
            "[\\w.+-]+\\s*(?:@|\\(at\\)|\\[at\\])\\s*[\\w-]+(?:\\s*(?:\\.|\\(dot\\)|\\[dot\\])\\s*[\\w-]+)+", FLAGS);
    private static final Pattern EMAIL_SPELLED = Pattern.compile(
            "[\\w.+-]+\\s+at\\s+(?!(?:the|a|an|my|your|this|that|our|his|her)\\s)[\\w-]+\\s+dot\\s+[\\w-]+(?:\\s+dot\\s+[\\w-]+)*", FLAGS);
    /** A space before a minus ends the number, so "120 64 -300" is never read as one phone number. */
    private static final Pattern PHONE = Pattern.compile("\\+?\\d(?:[\\d().\\-]|\\s(?!-)){4,}\\d");
    private static final Pattern CARD = Pattern.compile("(?<![\\d])\\d(?:[ -]?\\d){12,18}(?![\\d])");
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{1,2}-\\d{1,2}|\\d{1,2}[./-]\\d{1,2}[./-]\\d{2,4}");
    private static final Pattern ADDRESS_NUMBER_FIRST = Pattern.compile(
            "(?<![\\d])\\d{1,5}[a-z]?\\s+(?:[\\p{L}.']+\\s+){0,3}(?:street|avenue|road|boulevard|ave|blvd)\\b", FLAGS);
    private static final Pattern ADDRESS_NAME_FIRST = Pattern.compile(
            "\\b(?:calle|avenida|av|carrera|cra|paseo|camino|pasaje)\\.?\\s+(?:[\\p{L}.']+\\s+){0,3}?(?:n[º°o]?\\.?\\s*)?#?\\d{1,5}\\b", FLAGS);

    private PiiDetector() {}

    public static Result scan(String input, Options options) {
        String original = input == null ? "" : input;
        if (original.isEmpty()) {
            return new Result(original, List.of());
        }
        Folded folded = fold(original);
        String text = folded.text;
        List<Span> spans = new ArrayList<>();
        if (options.email()) {
            collect(EMAIL, text, folded, Kind.EMAIL, spans, null);
            collect(EMAIL_SPELLED, text, folded, Kind.EMAIL, spans, null);
        }
        if (options.card()) {
            collect(CARD, text, folded, Kind.CARD, spans, m -> luhn(m.group()));
        }
        if (options.phone()) {
            collect(PHONE, text, folded, Kind.PHONE, spans, m -> phoneLike(m.group(), options.minPhoneDigits()));
        }
        if (options.address()) {
            collect(ADDRESS_NUMBER_FIRST, text, folded, Kind.ADDRESS, spans, null);
            collect(ADDRESS_NAME_FIRST, text, folded, Kind.ADDRESS, spans, null);
        }
        return new Result(original, merge(spans));
    }

    /** Replaces the spans of {@code text} with the mask; {@code shift} is subtracted from every position. */
    public static String mask(String text, List<Span> spans, int shift) {
        StringBuilder out = new StringBuilder();
        int at = 0;
        for (Span span : spans) {
            int start = Math.max(0, span.start() - shift);
            int end = Math.min(text.length(), span.end() - shift);
            if (end <= start || start < at) {
                continue;
            }
            out.append(text, at, start).append(MASK);
            at = end;
        }
        return out.append(text, at, text.length()).toString();
    }

    private interface Check {
        boolean accept(Matcher matcher);
    }

    private static void collect(Pattern pattern, String text, Folded folded, Kind kind, List<Span> spans, Check check) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            if (check == null || check.accept(matcher)) {
                spans.add(new Span(kind, folded.start[matcher.start()], folded.end[matcher.end() - 1]));
            }
        }
    }

    private static boolean phoneLike(String match, int minDigits) {
        String trimmed = match.strip();
        long digits = trimmed.chars().filter(Character::isDigit).count();
        if (digits < minDigits || digits > 15 || DATE.matcher(trimmed).matches()) {
            return false;
        }
        boolean spaceOnly = trimmed.chars().noneMatch(c -> c == '-' || c == '.' || c == '(' || c == ')' || c == '+');
        if (spaceOnly) {
            // "120 64 300" or "100 200 300" are positions and amounts, not phone numbers.
            String[] groups = trimmed.split("\\s+");
            if (groups.length <= 3 && digits < 10) {
                return false;
            }
        }
        return true;
    }

    private static boolean luhn(String match) {
        int sum = 0;
        boolean second = false;
        int digits = 0;
        for (int i = match.length() - 1; i >= 0; i--) {
            char c = match.charAt(i);
            if (!Character.isDigit(c)) {
                continue;
            }
            int d = c - '0';
            if (second) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            second = !second;
            digits++;
        }
        return digits >= 13 && digits <= 19 && sum % 10 == 0;
    }

    private static List<Span> merge(List<Span> spans) {
        List<Span> sorted = new ArrayList<>(spans);
        sorted.sort(Comparator.comparingInt(Span::start).thenComparingInt(s -> -s.end()));
        List<Span> out = new ArrayList<>();
        for (Span span : sorted) {
            if (!out.isEmpty() && span.start() < out.get(out.size() - 1).end()) {
                Span last = out.get(out.size() - 1);
                if (span.end() > last.end()) {
                    out.set(out.size() - 1, new Span(last.kind(), last.start(), span.end()));
                }
            } else {
                out.add(span);
            }
        }
        return out;
    }

    /** The text with look-alike digits and full-width characters made plain, and where each char came from. */
    private record Folded(String text, int[] start, int[] end) {}

    private static Folded fold(String original) {
        StringBuilder out = new StringBuilder(original.length());
        int[] start = new int[original.length() * 20 + 4];
        int[] end = new int[start.length];
        int i = 0;
        while (i < original.length()) {
            int cp = original.codePointAt(i);
            int next = i + Character.charCount(cp);
            String replacement;
            if (Character.isDigit(cp) && cp > '9') {
                replacement = String.valueOf((char) ('0' + Character.digit(cp, 10)));
            } else if (cp < 128) {
                replacement = String.valueOf((char) cp);
            } else {
                replacement = Normalizer.normalize(new String(Character.toChars(cp)), Normalizer.Form.NFKC);
            }
            for (int k = 0; k < replacement.length(); k++) {
                start[out.length()] = i;
                end[out.length()] = next;
                out.append(replacement.charAt(k));
            }
            i = next;
        }
        return new Folded(out.toString(), start, end);
    }
}
