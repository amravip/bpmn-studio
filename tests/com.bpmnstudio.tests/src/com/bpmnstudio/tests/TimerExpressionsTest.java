package com.bpmnstudio.tests;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.properties.ExpressionFeedback;
import com.bpmnstudio.core.properties.TimerExpressions;
import com.bpmnstudio.core.properties.PropertyField.Feedback;
import com.bpmnstudio.core.properties.PropertyField.Feedback.Level;
import com.bpmnstudio.core.validation.CoreBpmnValidator;
import com.bpmnstudio.core.validation.ValidationIssue;

public class TimerExpressionsTest {

    /** 2026-12-09 10:00 UTC: the date of the tests, so 2027 dates are in the future and 2026 dates in the past. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
    private static final String EMPTY = "A timer needs a value. The engine rejects a timer without one.";

    private static Feedback date(String value) {
        return TimerExpressions.check("timeDate", value, CLOCK);
    }

    private static Feedback duration(String value) {
        return TimerExpressions.check("timeDuration", value, CLOCK);
    }

    private static Feedback cycle(String value) {
        return TimerExpressions.check("timeCycle", value, CLOCK);
    }

    private static void assertInfo(String expected, Feedback actual) {
        assertNotNull(actual, "feedback");
        assertEquals(Level.INFO, actual.level(), actual.message());
        assertEquals(expected, actual.message());
    }

    private static void assertLevel(Level level, Feedback actual) {
        assertNotNull(actual, "feedback");
        assertEquals(level, actual.level(), actual.message());
    }

    // ================================================================ expressions

    @Test
    void expressionsAreEvaluatedAtRunTimeAndOnlyCheckedForBraces() {
        assertInfo("Evaluated by the engine when the timer starts.", date("${dueDate}"));
        assertInfo("Evaluated by the engine when the timer starts.", duration("#{delay.value()}"));
        assertInfo("Evaluated by the engine when the timer starts.", cycle("${cycleExpr}"));
        assertLevel(Level.ERROR, date("${dueDate"));
        assertLevel(Level.ERROR, date("${dueDate}}"));
        assertLevel(Level.ERROR, cycle("#{ a { }"));
    }

    @Test
    void userRealWorldExpressionAccepted() {
        assertInfo("Evaluated by the engine when the timer starts.", date("${dueDate}"));
    }

    // ================================================================ durations

    @Test
    void durationsDescribeInPlainWords() {
        assertInfo("After 5 minutes", duration("PT5M"));
        assertInfo("After 1 hour 30 minutes", duration("PT1H30M"));
        assertInfo("After 1 day 2 hours", duration("P1DT2H"));
        assertInfo("After 1.5 seconds", duration("PT1.5S"));
        assertInfo("After 1 week", duration("P1W"));
        assertInfo("After 1 year 2 months", duration("P1Y2M"));
        assertInfo("After 2 months", duration("P2M"));
        assertInfo("After 1 minute", duration("PT1M"));
    }

    @Test
    void invalidDurationsAreRejected() {
        for (String bad : List.of("P", "PT", "P1DT", "PT5X", "5M", "P1", "PT-5M")) {
            Feedback f = duration(bad);
            assertLevel(Level.ERROR, f);
            assertTrue(f.message().startsWith("This is not a valid duration."), bad + ": " + f.message());
        }
    }

    @Test
    void userDurationValueAccepted() {
        assertInfo("After 5 minutes", duration("PT5M"));
    }

    // ================================================================ dates

    @Test
    void dateTimesDescribeTheirZone() {
        assertInfo("On 15 Jan 2027 at 09:00 (server time zone)", date("2027-01-15T09:00:00"));
        assertInfo("On 15 Jan 2027 at 09:00 (UTC)", date("2027-01-15T09:00:00Z"));
        assertInfo("On 15 Jan 2027 at 09:00 (UTC+01:00)", date("2027-01-15T09:00:00+01:00"));
        assertInfo("On 15 Jan 2027 at 09:00:30 (server time zone)", date("2027-01-15T09:00:30"));
    }

    @Test
    void dateOnlyMeansStartOfDay() {
        assertInfo("On 15 Jan 2027 at 00:00 (server time zone)", date("2027-01-15"));
    }

    @Test
    void pastDateWarns() {
        Feedback f = date("2026-01-01T00:00:00");
        assertEquals(Level.WARNING, f.level());
        assertEquals("This date is in the past, so the timer fires immediately", f.message());
    }

    @Test
    void invalidDateIsAnError() {
        Feedback f = date("2027-02-30T09:00:00");
        assertLevel(Level.ERROR, f);
        assertEquals("This is not a valid date. Use a date such as 2027-01-15T09:00:00.", f.message());
    }

    @Test
    void userDateValueAccepted() {
        assertInfo("On 15 Jan 2027 at 09:00 (server time zone)", date("2027-01-15T09:00:00"));
    }

    // ================================================================ cycles

    @Test
    void repeatingIntervalsDescribeCountAndPeriod() {
        assertInfo("3 times, every 10 hours", cycle("R3/PT10H"));
        assertInfo("1 time, every 1 hour", cycle("R1/PT1H"));
        assertInfo("Every 1 hour, with no limit", cycle("R/PT1H"));
    }

    @Test
    void repeatingIntervalsWithStartOrEnd() {
        assertInfo("3 times, every 10 hours, starting on 15 Jan 2027 at 09:00 (server time zone)",
                cycle("R3/2027-01-15T09:00:00/PT10H"));
        assertInfo("3 times, every 10 hours, until 15 Jan 2027 at 09:00 (server time zone)",
                cycle("R3/PT10H/2027-01-15T09:00:00"));
    }

    @Test
    void zeroRepeatCountIsAnError() {
        assertLevel(Level.ERROR, cycle("R0/PT1H"));
    }

    @Test
    void cronCommonShapesInPlainWords() {
        assertInfo("Every day at 02:00:00", cycle("0 0 2 * * ?"));
        assertInfo("Every 5 minutes", cycle("0 0/5 * * * ?"));
        assertInfo("Every minute", cycle("0 * * * * ?"));
        assertInfo("Every 10 seconds", cycle("*/10 * * * * ?"));
        assertInfo("Every 2 hours", cycle("0 0 0/2 * * ?"));
        assertInfo("Every Monday at 09:00:00", cycle("0 0 9 ? * MON"));
    }

    @Test
    void cronOtherShapesListFieldByField() {
        assertInfo("Cron schedule: second 0, minute 0, hour 2, day of month 1, month *, day of week ?.",
                cycle("0 0 2 1 * ?"));
        assertInfo("Cron schedule: second 0, minute 0, hour 2, day of month ?, month *, day of week MON-FRI, year 2027.",
                cycle("0 0 2 ? * MON-FRI 2027"));
    }

    @Test
    void cronDayOfMonthAndDayOfWeekRules() {
        assertLevel(Level.WARNING, cycle("0 0 2 * * *"));
        assertLevel(Level.WARNING, cycle("0 0 2 ? * ?"));
        assertEquals("Day of month and day of week cannot both be set. Use '?' for one of them, e.g. 0 0 2 * * ?.",
                cycle("0 0 2 * * *").message());
    }

    @Test
    void cronFieldCountAndCharactersAreChecked() {
        Feedback count = cycle("0 0 2 * *");
        assertLevel(Level.ERROR, count);
        assertTrue(count.message().contains("6 or 7 fields"), count.message());
        assertLevel(Level.ERROR, cycle("0 0 2 * * !"));
        assertLevel(Level.ERROR, cycle("0 0 2 * * FOO"));
    }

    @Test
    void userCronValueAccepted() {
        assertInfo("Every day at 02:00:00", cycle("0 0 2 * * ?"));
    }

    // ================================================================ families and types

    @Test
    void wrongFamilyNamesTheRightType() {
        assertEquals("This is a duration. Choose type 'Duration', or enter a date such as 2027-01-15T09:00:00.",
                date("PT5M").message());
        assertEquals("This is a cycle. Choose type 'Cycle', or enter a duration such as PT5M.",
                duration("R3/PT10H").message());
        assertTrue(duration("2027-01-15T09:00:00").message().contains("Choose type 'Date'"));
        assertTrue(cycle("PT5M").message().contains("Choose type 'Duration'"));
        assertTrue(date("0 0 2 * * ?").message().contains("Choose type 'Cycle'"));
    }

    @Test
    void emptyValueWarns() {
        Feedback f = date("");
        assertEquals(Level.WARNING, f.level());
        assertEquals(EMPTY, f.message());
        assertEquals(EMPTY, TimerExpressions.check("timeCycle", null, CLOCK).message());
        assertEquals(EMPTY, duration("   ").message());
    }

    @Test
    void unknownShapeIsAnErrorWithExamples() {
        Feedback f = cycle("5");
        assertLevel(Level.ERROR, f);
        assertTrue(f.message().contains("R3/PT10H"), f.message());
        assertTrue(f.message().contains("0 0 2 * * ?"), f.message());
    }

    @Test
    void checkWithoutTypeAcceptsAnyFamily() {
        assertInfo("After 5 minutes", TimerExpressions.check(null, "PT5M", CLOCK));
        assertInfo("3 times, every 10 hours", TimerExpressions.check("", "R3/PT10H", CLOCK));
    }

    // ================================================================ optional fields in the engine sections

    @Test
    void optionalDateAcceptsDateOrExpressionOnly() {
        assertNull(TimerExpressions.checkOptionalDate("  ", CLOCK));
        assertInfo("On 15 Jan 2027 at 09:00 (server time zone)",
                TimerExpressions.checkOptionalDate("2027-01-15T09:00:00", CLOCK));
        assertInfo("Evaluated by the engine at run time.",
                TimerExpressions.checkOptionalDate("${endDate}", CLOCK));
        assertLevel(Level.ERROR, TimerExpressions.checkOptionalDate("PT5M", CLOCK));
    }

    @Test
    void optionalDateOrDurationAcceptsBothFamilies() {
        assertNull(TimerExpressions.checkOptionalDateOrDuration("", CLOCK));
        assertInfo("After 30 minutes", TimerExpressions.checkOptionalDateOrDuration("PT30M", CLOCK));
        assertInfo("On 15 Jan 2027 at 09:00 (server time zone)",
                TimerExpressions.checkOptionalDateOrDuration("2027-01-15T09:00:00", CLOCK));
        assertLevel(Level.ERROR, TimerExpressions.checkOptionalDateOrDuration("R3/PT10H", CLOCK));
    }

    @Test
    void retryCycleIsExplainedAsRetries() {
        assertNull(TimerExpressions.checkRetryCycle(""));
        assertInfo("Retry 5 times, 7 minutes apart", TimerExpressions.checkRetryCycle("R5/PT7M"));
        assertInfo("Retry 1 time, 1 hour apart", TimerExpressions.checkRetryCycle("R1/PT1H"));
        assertLevel(Level.ERROR, TimerExpressions.checkRetryCycle("PT7M"));
        assertLevel(Level.ERROR, TimerExpressions.checkRetryCycle("R/PT7M"));
        assertLevel(Level.ERROR, TimerExpressions.checkRetryCycle("R0/PT7M"));
    }

    // ================================================================ shared helpers

    @Test
    void bracesHelperOnlyLooksAtExpressions() {
        assertNull(ExpressionFeedback.braces("amount > 100"));
        assertNull(ExpressionFeedback.braces("${amount > 100}"));
        assertNull(ExpressionFeedback.braces(null));
        assertLevel(Level.ERROR, ExpressionFeedback.braces("${amount > 100"));
        assertLevel(Level.ERROR, ExpressionFeedback.braces("${amount}}"));
    }

    @Test
    void numberHelpers() {
        assertNull(ExpressionFeedback.wholeNumber(""));
        assertNull(ExpressionFeedback.wholeNumber("3"));
        assertNull(ExpressionFeedback.wholeNumber("-2"));
        assertLevel(Level.ERROR, ExpressionFeedback.wholeNumber("three"));
        assertLevel(Level.ERROR, ExpressionFeedback.wholeNumber("2.5"));
        assertNull(ExpressionFeedback.wholeNumberOrExpression("${items.size()}"));
        assertNull(ExpressionFeedback.wholeNumberOrExpression("7"));
        assertNull(ExpressionFeedback.wholeNumberOrExpression(" "));
        assertLevel(Level.ERROR, ExpressionFeedback.wholeNumberOrExpression("high"));
        assertLevel(Level.ERROR, ExpressionFeedback.wholeNumberOrExpression("${items"));
    }

    // ================================================================ core validator markers

    private static List<ValidationIssue> validate(String timerDefinition) throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" id="Def_T">
                  <bpmn2:process id="P1" isExecutable="true">
                    <bpmn2:intermediateCatchEvent id="Timer_1">
                      %s
                    </bpmn2:intermediateCatchEvent>
                  </bpmn2:process>
                </bpmn2:definitions>
                """.formatted(timerDefinition);
        BpmnDocument doc = BpmnDocument.fromString(xml);
        return new CoreBpmnValidator().validate(doc);
    }

    private static List<ValidationIssue> rule(List<ValidationIssue> issues, String ruleId) {
        return issues.stream().filter(i -> ruleId.equals(i.ruleId())).toList();
    }

    @Test
    void validatorFlagsEmptyTimerAsWarning() throws Exception {
        List<ValidationIssue> empty = rule(validate("<bpmn2:timerEventDefinition/>"), "core.timer.empty");
        assertEquals(1, empty.size());
        assertEquals("Timer_1", empty.get(0).elementId());
        assertEquals(com.bpmnstudio.core.validation.ValidationSeverity.WARNING, empty.get(0).severity());

        List<ValidationIssue> blank = rule(validate("<bpmn2:timerEventDefinition>"
                + "<bpmn2:timeDuration>  </bpmn2:timeDuration></bpmn2:timerEventDefinition>"), "core.timer.empty");
        assertEquals(1, blank.size());
    }

    @Test
    void validatorFlagsInvalidTimerValueAsError() throws Exception {
        List<ValidationIssue> invalid = rule(validate("<bpmn2:timerEventDefinition>"
                + "<bpmn2:timeDuration>PT5X</bpmn2:timeDuration></bpmn2:timerEventDefinition>"), "core.timer.invalid");
        assertEquals(1, invalid.size());
        assertEquals("Timer_1", invalid.get(0).elementId());
        assertEquals(com.bpmnstudio.core.validation.ValidationSeverity.ERROR, invalid.get(0).severity());
    }

    @Test
    void validatorAcceptsTheProductionTimerStyle() throws Exception {
        String[] styles = {
                "<bpmn2:timeCycle>0 0 2 * * ?</bpmn2:timeCycle>",
                "<bpmn2:timeDuration>PT5M</bpmn2:timeDuration>",
                "<bpmn2:timeCycle>R3/PT10H</bpmn2:timeCycle>",
                "<bpmn2:timeDuration>${dueDate}</bpmn2:timeDuration>",
                "<bpmn2:timeDate>2027-01-15T09:00:00</bpmn2:timeDate>",
        };
        for (String style : styles) {
            List<ValidationIssue> issues = validate("<bpmn2:timerEventDefinition>" + style
                    + "</bpmn2:timerEventDefinition>");
            assertTrue(rule(issues, "core.timer.empty").isEmpty(), style);
            assertTrue(rule(issues, "core.timer.invalid").isEmpty(), style);
        }
    }
}
