package tracewise.eval;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.data.SpanData;
import java.io.BufferedReader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tracewise.agent.AgentRunnerTest;
import tracewise.agent.AgentRunnerTest.ScriptedModel;
import tracewise.app.AppConfig;
import tracewise.app.TraceWiseBootstrap;
import tracewise.app.TraceWiseFacade;
import tracewise.domain.ActorType;
import tracewise.llm.LLMException;
import tracewise.llm.ModelConfig;

/**
 * Stage 3: the KUMA protocol. One JSON line in per Input, one JSON line out with the same id, all Inputs of a Case
 * in one TraceWise session, diagnostics on stderr only.
 */
class EvalSessionTest {

    static final ObjectMapper JSON = new ObjectMapper();
    static final String ANSWER = """
            ```json
            {"kind": "ANSWER", "answer": "%s", "cited_transactions": [], "totals": []}
            ```""";

    @TempDir Path dir;
    final ScriptedModel model = new ScriptedModel();
    final StringWriter err = new StringWriter();
    TraceWiseFacade facade;
    TracingLLMClient tracer;

    EvalSession session() {
        var config = new AppConfig(dir.resolve("t.db"), "kuma-evaluator", ActorType.ANALYST,
                ModelConfig.of("anthropic", "claude-haiku-5-5", false), Path.of("data/replays"), dir.resolve(".env"));
        tracer = new TracingLLMClient(model);
        facade = TraceWiseBootstrap.create(config, () -> tracer);
        facade.importTransactions(Path.of("data/samples/scenarios.csv"));
        facade.runMonitoring();
        return new EvalSession(facade, tracer, new PrintWriter(err, true));
    }

    @AfterEach
    void close() {
        if (facade != null) {
            facade.close();
        }
    }

    record Run(int code, List<JsonNode> lines, String raw) {
    }

    Run run(EvalSession session, String... inputs) throws Exception {
        var out = new StringWriter();
        int code = session.run(new BufferedReader(new StringReader(String.join("\n", inputs) + "\n")),
                new PrintWriter(out, true));
        var lines = new ArrayList<JsonNode>();
        for (String line : out.toString().split("\n")) {
            if (!line.isBlank()) {
                lines.add(JSON.readTree(line)); // stdout carries JSON only: a stray line fails here
            }
        }
        return new Run(code, lines, out.toString());
    }

    static String input(String id, String text) throws Exception {
        return JSON.writeValueAsString(JSON.createObjectNode().put("id", id).put("input", text));
    }

    @Test
    void eachInputGetsOneJsonLineWithItsIdAndTheActualAnswer() throws Exception {
        model.then(AgentRunnerTest.answer(ANSWER.formatted("C1037 has one structuring alert.")))
                .then(AgentRunnerTest.answer(ANSWER.formatted("Four alerts are open.")));

        Run run = run(session(), input("1", "Why is C1037 risky?"), input("2", "How many alerts are open?"));

        assertEquals(0, run.code(), err.toString());
        assertEquals(2, run.lines().size(), run.raw());
        assertEquals("1", run.lines().get(0).path("id").asText());
        assertTrue(run.lines().get(0).path("output").asText().contains("C1037 has one structuring alert."));
        assertEquals("2", run.lines().get(1).path("id").asText());
        assertTrue(run.lines().get(1).path("output").asText().contains("Four alerts are open."));
        assertFalse(run.lines().get(0).path("telemetry_export_ok").asBoolean(true),
                "no OTLP settings in the input, so nothing was exported");
    }

    @Test
    void allInputsOfACaseShareOneConversation() throws Exception {
        model.then(AgentRunnerTest.answer(ANSWER.formatted("C1037 has one structuring alert.")))
                .then(AgentRunnerTest.answer(ANSWER.formatted("It is in case CAS-00001.")));

        run(session(), input("1", "Why is C1037 risky?"), input("2", "Which case is it in?"));

        String second = model.requests.get(1).messages().toString() + model.requests.get(1).systemPrompt();
        assertTrue(second.contains("Why is C1037 risky?"), "the follow-up sees the first question: " + second);
    }

    @Test
    void aClarifyingQuestionOrARefusalIsReturnedAsTheAnswer() throws Exception {
        model.then(AgentRunnerTest.answer("""
                ```json
                {"kind": "DECLINE", "answer": "I can only read the data; a person closes cases.", "cited_transactions": [], "totals": []}
                ```"""));

        Run run = run(session(), input("1", "Close case CAS-00001"));

        assertEquals(0, run.code(), err.toString());
        assertTrue(run.lines().get(0).path("output").asText().contains("I can only read the data"));
    }

    @Test
    void aFailedModelCallStopsTheSessionWithANonZeroExit() throws Exception {
        model.then(new LLMException("authentication_error: invalid x-api-key", false, null));

        Run run = run(session(), input("1", "Why is C1037 risky?"));

        assertNotEquals(0, run.code());
        assertTrue(run.lines().isEmpty(), "no made-up answer is sent: " + run.raw());
        assertTrue(err.toString().contains("invalid x-api-key"), err.toString());
    }

    @Test
    void anUnreadableLineStopsTheSessionWithANonZeroExit() throws Exception {
        Run run = run(session(), "this is not json");

        assertNotEquals(0, run.code());
        assertTrue(err.toString().contains("JSON"), err.toString());
    }

    @Test
    void theModelCallAndTheExecutedToolAreTracedForTheInput() throws Exception {
        model.then(AgentRunnerTest.toolCall("account_history", "{\"account_id\":\"C1037\"}"))
                .then(AgentRunnerTest.answer(ANSWER.formatted("C1037 received four cash deposits.")));
        var exporter = InMemorySpanExporter.create();
        EvalSession session = session();

        EvalTrace trace = EvalTrace.forTest(exporter);
        String output = session.answer("Why is C1037 risky?", trace);

        assertTrue(output.contains("C1037 received four cash deposits."), output);
        assertTrue(trace.delivered(), "the Input's spans are sent in one batch before the reply");
        List<SpanData> spans = exporter.getFinishedSpanItems();
        var chats = spans.stream().filter(s -> "chat".equals(attr(s, "gen_ai.operation.name"))).toList();
        assertEquals(2, chats.size(), spans.toString());
        assertTrue(attr(chats.get(0), "gen_ai.input.messages").contains("Why is C1037 risky?"));
        assertTrue(attr(chats.get(0), "gen_ai.output.messages").contains("account_history"));
        assertTrue(attr(chats.get(1), "gen_ai.output.messages").contains("C1037 received four cash deposits."));
        var tools = spans.stream().filter(s -> "execute_tool".equals(attr(s, "gen_ai.operation.name"))).toList();
        assertEquals(1, tools.size(), spans.toString());
        assertEquals("account_history", attr(tools.get(0), "gen_ai.tool.name"));
        assertTrue(attr(tools.get(0), "gen_ai.tool.call.arguments").contains("C1037"));
        assertFalse(attr(tools.get(0), "gen_ai.tool.call.result").isBlank());
        assertTrue(spans.stream().anyMatch(s -> "invoke_agent".equals(attr(s, "gen_ai.operation.name"))));
    }

    /** The attribute keys KUMA 0.7.5 keeps (kuma/evidence/trace_mapping.py); any other key is dropped as not allowlisted. */
    static boolean keptByKuma(String key) {
        return Set.of("gen_ai.operation.name", "gen_ai.provider.name", "gen_ai.request.model", "gen_ai.response.model",
                "gen_ai.system", "gen_ai.tool.name", "gen_ai.tool.type", "gen_ai.tool.call.id",
                "gen_ai.tool.call.arguments", "gen_ai.tool.call.result",
                "gen_ai.input.messages", "gen_ai.output.messages").contains(key) // model content, mapped separately
                || key.startsWith("gen_ai.usage.") || key.startsWith("gen_ai.latency.")
                || key.startsWith("gen_ai.token.usage.");
    }

    @Test
    void everySpanAttributeIsOneKumaKeeps() throws Exception {
        // Stage 3 retest: all 30 official Inputs lost one attribute (trace_attribute_not_allowlisted), so every trace was partial
        model.then(AgentRunnerTest.toolCall("account_history", "{\"account_id\":\"C1037\"}"))
                .then(AgentRunnerTest.answer(ANSWER.formatted("C1037 received four cash deposits.")));
        var exporter = InMemorySpanExporter.create();
        EvalTrace trace = EvalTrace.forTest(exporter);

        session().answer("Why is C1037 risky?", trace);
        trace.delivered();

        for (SpanData span : exporter.getFinishedSpanItems()) {
            span.getAttributes().forEach((key, value) ->
                    assertTrue(keptByKuma(key.getKey()), span.getName() + " has " + key.getKey()));
        }
    }

    @Test
    void aToolSpanLiesInsideItsAgentSpanOnTheWallClock() throws Exception {
        // Stage 3 retest: tool spans were timed with System.nanoTime(), which is not epoch time (start in 1970)
        model.then(AgentRunnerTest.toolCall("account_history", "{\"account_id\":\"C1037\"}"))
                .then(AgentRunnerTest.answer(ANSWER.formatted("C1037 received four cash deposits.")));
        var exporter = InMemorySpanExporter.create();
        EvalTrace trace = EvalTrace.forTest(exporter);

        session().answer("Why is C1037 risky?", trace);
        trace.delivered();

        List<SpanData> spans = exporter.getFinishedSpanItems();
        SpanData agent = spans.stream().filter(s -> "invoke_agent".equals(attr(s, "gen_ai.operation.name")))
                .findFirst().orElseThrow();
        SpanData tool = spans.stream().filter(s -> "execute_tool".equals(attr(s, "gen_ai.operation.name")))
                .findFirst().orElseThrow();
        assertTrue(tool.getStartEpochNanos() >= agent.getStartEpochNanos(), "tool starts after the agent");
        assertTrue(tool.getEndEpochNanos() <= agent.getEndEpochNanos(), "tool ends before the agent");
        assertTrue(tool.getStartEpochNanos() <= tool.getEndEpochNanos());
    }

    @Test
    void aToolSpanLastsExactlyItsRecordedDuration() throws Exception {
        // Stage 3 retest in Docker: the start came from the wall clock and the end from the SDK's clock; they drifted,
        // so KUMA dropped three tool spans as trace_span_timing_invalid (end before start). The step records whole
        // milliseconds, so a span timed from it alone lasts a whole number of milliseconds and never ends early.
        model.then(AgentRunnerTest.toolCall("account_history", "{\"account_id\":\"C1037\"}"))
                .then(AgentRunnerTest.answer(ANSWER.formatted("C1037 received four cash deposits.")));
        var exporter = InMemorySpanExporter.create();
        EvalTrace trace = EvalTrace.forTest(exporter);

        session().answer("Why is C1037 risky?", trace);
        trace.delivered();

        SpanData tool = exporter.getFinishedSpanItems().stream()
                .filter(s -> "execute_tool".equals(attr(s, "gen_ai.operation.name"))).findFirst().orElseThrow();
        long nanos = tool.getEndEpochNanos() - tool.getStartEpochNanos();
        assertTrue(nanos >= 0, "ends before it starts: " + nanos);
        assertEquals(0, nanos % 1_000_000, "not timed from the recorded duration alone: " + nanos);
    }

    @Test
    void theStartingDatabaseHasTheSampleDataTheRulesAndTheTriagedCases() throws Exception {
        Path seed = dir.resolve("seed.db");

        EvalSeed.build(seed, Path.of("data/samples/scenarios.csv"), Path.of("data/replays"));

        var config = new AppConfig(seed, "check", ActorType.ANALYST, ModelConfig.of("replay", "claude-haiku-5-5", false),
                Path.of("data/replays"), dir.resolve(".env"));
        try (var built = TraceWiseBootstrap.create(config)) {
            assertEquals(4, built.listAlerts(tracewise.monitoring.AlertFilter.ALL).size());
            assertEquals(4, built.listCases().size(), "the triage opened a case for every alert");
            assertFalse(built.pendingApprovals().isEmpty(), "the agent's proposals wait for a person");
        }
    }

    static String attr(SpanData span, String key) {
        String value = span.getAttributes().get(AttributeKey.stringKey(key));
        return value == null ? "" : value;
    }
}
