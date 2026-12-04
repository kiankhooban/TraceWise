package tracewise.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import tracewise.agent.AssistantAnswer;
import tracewise.agent.AssistantContext;
import tracewise.agent.TraceStep;
import tracewise.app.TraceWiseFacade;
import tracewise.verification.ClaimCheck;
import tracewise.verification.VerificationReport;

/**
 * One KUMA Case: every Input goes to the same TraceWise session, so the analyst assistant (F10) keeps the
 * conversation and the case data across Inputs. Reads one JSON line per Input until EOF and writes one JSON line per
 * answer with the same id; diagnostics go to err only.
 */
final class EvalSession {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final TraceWiseFacade facade;
    private final TracingLLMClient model;
    private final PrintWriter err;

    EvalSession(TraceWiseFacade facade, TracingLLMClient model, PrintWriter err) {
        this.facade = facade;
        this.model = model;
        this.err = err;
    }

    /** 0 after EOF; 1 when a line cannot be read or the agent cannot run (no made-up answer is sent then). */
    int run(BufferedReader in, PrintWriter out) throws IOException {
        String line;
        while ((line = in.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            JsonNode request;
            try {
                request = JSON.readTree(line);
            } catch (IOException e) {
                err.println("Input is not one JSON object per line: " + e.getMessage());
                return 1;
            }
            String id = request.path("id").asText(null);
            if (id == null || !request.path("input").isTextual()) {
                err.println("Input JSON needs a string id and a string input");
                return 1;
            }
            String output;
            boolean exported;
            try (EvalTrace trace = EvalTrace.fromSettings(settings(request.path("otlp")))) {
                output = answer(request.path("input").asText(), trace);
                exported = trace.delivered();
                if (!exported && trace != EvalTrace.NONE) {
                    err.println("Trace export not confirmed for input " + id + "; returning the actual answer.");
                }
            } catch (AgentFailure e) {
                err.println("The agent could not run: " + e.getMessage());
                return 1;
            }
            out.println(JSON.createObjectNode().put("id", id).put("output", output)
                    .put("telemetry_export_ok", exported));
            if (out.checkError()) {
                err.println("The response pipe is closed");
                return 1;
            }
        }
        return 0;
    }

    /** The assistant's answer as the analyst would read it, with the claim check; the run is traced to trace. */
    String answer(String input, EvalTrace trace) {
        Tracer tracer = trace.tracer();
        Span agent = tracer == null ? Span.getInvalid()
                : tracer.spanBuilder("invoke_agent tracewise-assistant").startSpan();
        agent.setAttribute("gen_ai.operation.name", "invoke_agent");
        model.use(tracer);
        try (Scope ignored = agent.makeCurrent()) {
            AssistantAnswer answer = facade.ask(input, AssistantContext.NONE);
            if (tracer != null) {
                for (TraceStep step : answer.trace().steps()) {
                    toolSpan(tracer, step);
                }
            }
            agent.setStatus(StatusCode.OK);
            return text(answer);
        } catch (IllegalArgumentException e) {
            agent.setStatus(StatusCode.ERROR, e.getMessage());
            return "The assistant could not answer: " + e.getMessage(); // for example an empty question
        } catch (IllegalStateException e) {
            agent.setStatus(StatusCode.ERROR, String.valueOf(e.getMessage()));
            if (model.failure() != null) {
                throw new AgentFailure(model.failure().getMessage(), e);
            }
            return "The assistant could not answer: " + e.getMessage();
        } finally {
            model.use(null); // the Input's provider closes next; no later call may use it
            agent.end();
        }
    }

    /** An executed tool call, from the agent's own record of its arguments and result. */
    private static void toolSpan(Tracer tracer, TraceStep step) {
        // shortcut: the step records its duration, not its start, so it is placed to end now; both ends come from
        // one clock reading (the SDK's own end clock drifted from it in Docker and ended spans before they started)
        Instant end = Instant.now();
        Span tool = tracer.spanBuilder("execute_tool " + step.toolName())
                .setStartTimestamp(end.minusMillis(step.durationMs()))
                .startSpan();
        tool.setAttribute("gen_ai.operation.name", "execute_tool");
        tool.setAttribute("gen_ai.tool.name", step.toolName());
        tool.setAttribute("gen_ai.tool.call.arguments", step.arguments() == null ? "{}" : step.arguments());
        tool.setAttribute("gen_ai.tool.call.result", step.result() == null ? "" : step.result());
        tool.setStatus(step.error() ? StatusCode.ERROR : StatusCode.OK);
        tool.end(end);
    }

    static String text(AssistantAnswer answer) {
        var text = new StringBuilder(answer.text().strip());
        VerificationReport v = answer.verification();
        if (answer.kind() == AssistantAnswer.Kind.ANSWER && v != null && !v.checks().isEmpty()) {
            text.append("\n\nChecked against the data: ").append(v.summary()).append('.');
            for (ClaimCheck c : v.rejected()) {
                text.append("\nNot confirmed: ").append(c.claim()).append(" (").append(c.reason()).append(')');
            }
        }
        return text.toString();
    }

    private static Map<String, String> settings(JsonNode otlp) {
        var map = new LinkedHashMap<String, String>();
        otlp.fields().forEachRemaining(f -> map.put(f.getKey(), f.getValue().asText()));
        return map;
    }

    /** The agent itself could not run (the model call failed): the session must stop, not invent an answer. */
    static final class AgentFailure extends RuntimeException {
        AgentFailure(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
