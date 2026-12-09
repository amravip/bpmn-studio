package com.bpmnstudio.core.properties;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.bpmnstudio.core.properties.PropertyField.Feedback;

/**
 * Checks a timer value while it is typed and explains it in plain words. Engine-neutral: the same ISO-8601 and
 * Quartz-style cron forms are used by Activiti, Flowable and jBPM.
 *
 * <p>Expressions ({@code ${...}}, {@code #{...}}) are only checked for balanced braces, because the engine evaluates
 * them at run time. Durations are parsed by a pattern instead of {@code java.time}, because {@code Period} cannot
 * read the week designator and {@code Duration} cannot read years, months or days together with the time part.
 */
public final class TimerExpressions {

    private static final String EMPTY = "A timer needs a value. The engine rejects a timer without one.";
    private static final String CRON_EXAMPLE = "0 0 2 * * ?";
    private static final String DATE_EXAMPLE = "2027-01-15T09:00:00";
    private static final String RUN_TIME_PREVIEW = "Evaluated by the engine at run time.";

    private static final Pattern DURATION = Pattern.compile(
            "P(?:(\\d+)Y)?(?:(\\d+)M)?(?:(\\d+)W)?(?:(\\d+)D)?"
                    + "(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+(?:\\.\\d+)?)S)?)?");
    private static final String[] DURATION_UNITS = {"year", "month", "week", "day", "hour", "minute", "second"};
    private static final Pattern REPEAT = Pattern.compile("R(\\d*)/(.*)");
    private static final Pattern DATE_START = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern CRON_FIELD = Pattern.compile("[0-9A-Za-z,\\-*/?#]+");
    private static final Pattern LETTERS = Pattern.compile("[A-Za-z]+");
    private static final Pattern STEP = Pattern.compile("(\\*|0)/(\\d{1,2})");
    private static final Pattern TWO_DIGITS = Pattern.compile("\\d{1,2}");
    private static final List<String> CRON_NAMES = List.of("second", "minute", "hour", "day of month", "month",
            "day of week", "year");
    private static final List<String> MONTHS = List.of("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP",
            "OCT", "NOV", "DEC");
    private static final Map<String, String> DAY_NAMES = Map.of("SUN", "Sunday", "MON", "Monday", "TUE", "Tuesday",
            "WED", "Wednesday", "THU", "Thursday", "FRI", "Friday", "SAT", "Saturday");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy 'at' HH:mm",
            Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FORMAT_SECONDS = DateTimeFormatter.ofPattern(
            "d MMM yyyy 'at' HH:mm:ss", Locale.ENGLISH);

    /** The kind of value a text holds, decided from its shape before its details are checked. */
    private enum Family {
        DATE("date", "Date", "a date such as " + DATE_EXAMPLE),
        DURATION("duration", "Duration", "a duration such as PT5M"),
        CYCLE("cycle", "Cycle", "a cycle such as R3/PT10H or " + CRON_EXAMPLE),
        UNKNOWN("", "", "");

        final String noun;
        final String typeLabel;
        final String example;

        Family(String noun, String typeLabel, String example) {
            this.noun = noun;
            this.typeLabel = typeLabel;
            this.example = example;
        }
    }

    /** A parsed date-time. {@code offset} is null when the text had no offset or zone. */
    private record DateValue(LocalDateTime local, ZoneOffset offset, Instant instant, boolean dateOnly) {
    }

    private TimerExpressions() {
    }

    /** Checks a timer value against the server clock. */
    public static Feedback check(String timerType, String value) {
        return check(timerType, value, Clock.systemDefaultZone());
    }

    /**
     * Checks a timer value. {@code timerType} is {@code timeDate}, {@code timeDuration} or {@code timeCycle}; any other
     * value checks the shape only. {@code clock} decides whether a date is in the past.
     */
    public static Feedback check(String timerType, String value, Clock clock) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return new Feedback(Feedback.Level.WARNING, EMPTY);
        }
        if (isExpression(v)) {
            return expressionFeedback(v, "Evaluated by the engine when the timer starts.");
        }
        Family expected = expectedFamily(timerType);
        Family family = familyOf(v);
        if (expected != null && family != Family.UNKNOWN && family != expected) {
            return error("This is a " + family.noun + ". Choose type '" + family.typeLabel + "', or enter "
                    + expected.example + ".");
        }
        if (family == Family.UNKNOWN) {
            return error(invalidMessage(expected != null ? expected : Family.UNKNOWN));
        }
        return switch (family) {
            case DATE -> checkDate(v, clock);
            case DURATION -> checkDuration(v);
            default -> v.startsWith("R") ? checkRepeat(v, clock) : checkCron(v);
        };
    }

    /**
     * A date field that may be left blank, such as a timer end date. Accepts a date or an expression; a blank value
     * returns null (no feedback).
     */
    public static Feedback checkOptionalDate(String value, Clock clock) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return null;
        }
        if (isExpression(v)) {
            return expressionFeedback(v, RUN_TIME_PREVIEW);
        }
        if (familyOf(v) == Family.DATE) {
            return checkDate(v, clock);
        }
        return error("This is not a date. Use a date such as " + DATE_EXAMPLE + " or an expression such as"
                + " ${endDate}.");
    }

    /**
     * A field that accepts a date or a duration, such as a task due date. A blank value returns null (no feedback).
     */
    public static Feedback checkOptionalDateOrDuration(String value, Clock clock) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return null;
        }
        if (isExpression(v)) {
            return expressionFeedback(v, RUN_TIME_PREVIEW);
        }
        return switch (familyOf(v)) {
            case DATE -> checkDate(v, clock);
            case DURATION -> checkDuration(v);
            default -> error("Use a date such as " + DATE_EXAMPLE + " or a duration such as PT30M.");
        };
    }

    /**
     * A failed job retry cycle such as {@code R5/PT7M}: the retry count, then the wait between retries. A blank value
     * returns null (no feedback).
     */
    public static Feedback checkRetryCycle(String value) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return null;
        }
        if (isExpression(v)) {
            return expressionFeedback(v, RUN_TIME_PREVIEW);
        }
        Matcher m = REPEAT.matcher(v);
        String every = m.matches() && !m.group(2).contains("/") ? durationText(m.group(2)) : null;
        if (every == null || m.group(1).isEmpty() || m.group(1).matches("0+")) {
            return error("Use a retry count and a wait, e.g. R5/PT7M (retry 5 times, 7 minutes apart).");
        }
        String n = m.group(1).replaceFirst("^0+(?=\\d)", "");
        return info("Retry " + (n.equals("1") ? "1 time" : n + " times") + ", " + every + " apart");
    }

    // ================================================================ shape and type

    private static boolean isExpression(String v) {
        return v.contains("${") || v.contains("#{");
    }

    private static Feedback expressionFeedback(String v, String preview) {
        Feedback braces = ExpressionFeedback.braces(v);
        return braces != null ? braces : info(preview);
    }

    private static Family expectedFamily(String timerType) {
        if (timerType == null) {
            return null;
        }
        return switch (timerType) {
            case "timeDate" -> Family.DATE;
            case "timeDuration" -> Family.DURATION;
            case "timeCycle" -> Family.CYCLE;
            default -> null;
        };
    }

    private static Family familyOf(String v) {
        if (v.startsWith("P")) {
            return Family.DURATION;
        }
        if (REPEAT.matcher(v).matches() || v.matches("\\S+(\\s+\\S+)+")) {
            return Family.CYCLE;
        }
        if (DATE_START.matcher(v).lookingAt()) {
            return Family.DATE;
        }
        return Family.UNKNOWN;
    }

    private static String invalidMessage(Family family) {
        return switch (family) {
            case DATE -> "This is not a valid date. Use a date such as " + DATE_EXAMPLE + ".";
            case DURATION -> "This is not a valid duration. Use a duration such as PT5M or P1DT2H.";
            case CYCLE -> "This is not a valid cycle. Use a repeating interval such as R3/PT10H or a cron schedule"
                    + " such as " + CRON_EXAMPLE + ".";
            default -> "This is not a date, duration or cycle. Examples: " + DATE_EXAMPLE + ", PT5M, R3/PT10H, "
                    + CRON_EXAMPLE + ".";
        };
    }

    // ================================================================ duration

    private static Feedback checkDuration(String v) {
        String text = durationText(v);
        return text == null ? error(invalidMessage(Family.DURATION)) : info("After " + text);
    }

    /** Plain words for an ISO-8601 duration such as {@code P1DT2H}, or null when it is not valid. */
    static String durationText(String iso) {
        Matcher m = DURATION.matcher(iso);
        if (!m.matches()) {
            return null;
        }
        boolean anyDate = m.group(1) != null || m.group(2) != null || m.group(3) != null || m.group(4) != null;
        boolean anyTime = m.group(5) != null || m.group(6) != null || m.group(7) != null;
        if (!anyDate && !anyTime) {
            return null;
        }
        if (iso.indexOf('T') >= 0 && !anyTime) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < DURATION_UNITS.length; i++) {
            String number = m.group(i + 1);
            if (number != null) {
                parts.add(number + " " + (number.equals("1") ? DURATION_UNITS[i] : DURATION_UNITS[i] + "s"));
            }
        }
        return String.join(" ", parts);
    }

    // ================================================================ date

    private static Feedback checkDate(String v, Clock clock) {
        DateValue d = parseDate(v, clock.getZone());
        if (d == null) {
            return error(invalidMessage(Family.DATE));
        }
        if (d.instant().isBefore(clock.instant())) {
            return new Feedback(Feedback.Level.WARNING,
                    "This date is in the past, so the timer fires immediately");
        }
        return info("On " + describeDate(d));
    }

    private static DateValue parseDate(String v, ZoneId zone) {
        try {
            OffsetDateTime o = OffsetDateTime.parse(v);
            return new DateValue(o.toLocalDateTime(), o.getOffset(), o.toInstant(), false);
        } catch (DateTimeParseException e) {
            // Not an offset date-time; try the next form.
        }
        try {
            LocalDateTime l = LocalDateTime.parse(v);
            return new DateValue(l, null, l.atZone(zone).toInstant(), false);
        } catch (DateTimeParseException e) {
            // Not a local date-time; try the next form.
        }
        try {
            LocalDateTime start = LocalDate.parse(v).atStartOfDay();
            return new DateValue(start, null, start.atZone(zone).toInstant(), true);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** "15 Jan 2027 at 09:00 (server time zone)", "... (UTC)" or "... (UTC+01:00)". */
    private static String describeDate(DateValue d) {
        DateTimeFormatter format = d.local().getSecond() == 0 && d.local().getNano() == 0
                ? DATE_FORMAT : DATE_FORMAT_SECONDS;
        String zone;
        if (d.offset() == null) {
            zone = "server time zone";
        } else if (d.offset().getTotalSeconds() == 0) {
            zone = "UTC";
        } else {
            zone = "UTC" + d.offset().getId();
        }
        return d.local().format(format) + " (" + zone + ")";
    }

    // ================================================================ repeating interval and cron

    private static Feedback checkRepeat(String v, Clock clock) {
        Matcher m = REPEAT.matcher(v);
        if (!m.matches()) {
            return error(invalidMessage(Family.CYCLE));
        }
        String count = m.group(1);
        if (!count.isEmpty() && count.matches("0+")) {
            return error("The repeat count must be at least 1, e.g. R3/PT10H.");
        }
        String[] parts = m.group(2).split("/", -1);
        String interval;
        DateValue start = null;
        DateValue end = null;
        if (parts.length == 1) {
            interval = parts[0];
        } else if (parts.length == 2 && parts[0].startsWith("P")) {
            interval = parts[0];
            end = parseDate(parts[1], clock.getZone());
            if (end == null) {
                return error(invalidMessage(Family.CYCLE));
            }
        } else if (parts.length == 2) {
            start = parseDate(parts[0], clock.getZone());
            interval = parts[1];
            if (start == null) {
                return error(invalidMessage(Family.CYCLE));
            }
        } else {
            return error(invalidMessage(Family.CYCLE));
        }
        String every = durationText(interval);
        if (every == null) {
            return error(invalidMessage(Family.CYCLE));
        }
        String text;
        if (count.isEmpty()) {
            text = "Every " + every + ", with no limit";
        } else {
            String n = count.replaceFirst("^0+(?=\\d)", "");
            text = (n.equals("1") ? "1 time" : n + " times") + ", every " + every;
        }
        StringBuilder sb = new StringBuilder(text);
        if (start != null) {
            sb.append(", starting on ").append(describeDate(start));
        }
        if (end != null) {
            sb.append(", until ").append(describeDate(end));
        }
        return info(sb.toString());
    }

    private static Feedback checkCron(String v) {
        String[] f = v.split("\\s+");
        if (f.length != 6 && f.length != 7) {
            return error("A cron schedule needs 6 or 7 fields: second, minute, hour, day of month, month,"
                    + " day of week and an optional year. Example: " + CRON_EXAMPLE + ".");
        }
        for (int i = 0; i < f.length; i++) {
            String name = CRON_NAMES.get(i);
            if (!CRON_FIELD.matcher(f[i]).matches()) {
                return error("The " + name + " field '" + f[i] + "' has a character cron does not use. Use digits,"
                        + " , - * / ? L W # and month or day names.");
            }
            Matcher letters = LETTERS.matcher(f[i]);
            while (letters.find()) {
                String token = letters.group().toUpperCase(Locale.ROOT);
                boolean flag = (i == 3 || i == 5) && (token.equals("L") || token.equals("W"));
                boolean ok = flag || (i == 4 && MONTHS.contains(token)) || (i == 5 && DAY_NAMES.containsKey(token));
                if (!ok) {
                    return error("'" + letters.group() + "' is not a valid value in the " + name + " field.");
                }
            }
        }
        String dom = f[3];
        String dow = f[5];
        if (dom.equals("?") && dow.equals("?")) {
            return new Feedback(Feedback.Level.WARNING, "Set either day of month or day of week, and use '?' for"
                    + " the other. Example: " + CRON_EXAMPLE + ".");
        }
        if (!dom.equals("?") && !dow.equals("?")) {
            return new Feedback(Feedback.Level.WARNING, "Day of month and day of week cannot both be set. Use '?'"
                    + " for one of them, e.g. " + CRON_EXAMPLE + ".");
        }
        return info(describeCron(f));
    }

    /** Plain words for common cron shapes, otherwise the fields one by one. */
    private static String describeCron(String[] f) {
        String sec = f[0];
        String min = f[1];
        String hour = f[2];
        String dom = f[3];
        String month = f[4];
        String dow = f[5];
        String year = f.length == 7 ? f[6] : "*";
        boolean anyDay = (dom.equals("*") || dom.equals("?")) && month.equals("*") && year.equals("*");
        boolean anyWeekday = (dow.equals("*") || dow.equals("?")) && anyDay;
        if (anyWeekday && isNumber(sec, 59) && isNumber(min, 59) && isNumber(hour, 23)) {
            return "Every day at " + clock(hour, min, sec);
        }
        if (anyDay && dom.equals("?") && month.equals("*") && year.equals("*") && DAY_NAMES.containsKey(dow)
                && isNumber(sec, 59) && isNumber(min, 59) && isNumber(hour, 23)) {
            return "Every " + DAY_NAMES.get(dow) + " at " + clock(hour, min, sec);
        }
        boolean anyHourDay = (dom.equals("*") || dom.equals("?")) && month.equals("*") && year.equals("*")
                && (dow.equals("*") || dow.equals("?"));
        if (anyHourDay && sec.equals("0") && hour.equals("*")) {
            if (min.equals("*")) {
                return "Every minute";
            }
            Matcher step = STEP.matcher(min);
            if (step.matches()) {
                return stepText(step.group(2), "minute");
            }
        }
        if (anyHourDay && min.equals("*") && hour.equals("*")) {
            Matcher step = STEP.matcher(sec);
            if (step.matches()) {
                return stepText(step.group(2), "second");
            }
        }
        if (anyHourDay && sec.equals("0") && min.equals("0")) {
            Matcher step = STEP.matcher(hour);
            if (step.matches()) {
                return stepText(step.group(2), "hour");
            }
        }
        StringBuilder sb = new StringBuilder("Cron schedule: second ").append(sec).append(", minute ").append(min)
                .append(", hour ").append(hour).append(", day of month ").append(dom).append(", month ")
                .append(month).append(", day of week ").append(dow);
        if (f.length == 7) {
            sb.append(", year ").append(year);
        }
        return sb.append('.').toString();
    }

    private static String stepText(String n, String unit) {
        return n.equals("1") ? "Every " + unit : "Every " + n + " " + unit + "s";
    }

    private static boolean isNumber(String s, int max) {
        return TWO_DIGITS.matcher(s).matches() && Integer.parseInt(s) <= max;
    }

    private static String clock(String hour, String min, String sec) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d", Integer.parseInt(hour), Integer.parseInt(min),
                Integer.parseInt(sec));
    }

    // ================================================================ feedback helpers

    private static Feedback info(String message) {
        return new Feedback(Feedback.Level.INFO, message);
    }

    private static Feedback error(String message) {
        return new Feedback(Feedback.Level.ERROR, message);
    }
}
