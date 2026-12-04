package tracewise.eval;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import java.util.List;
import tracewise.llm.LLMClient;
import tracewise.llm.LLMClientDecorator;
import tracewise.llm.LLMMessage;
import tracewise.llm.LLMRequest;
import tracewise.llm.LLMResponse;
import tracewise.llm.ToolCall;

/**
 * Decorator: records every model call as an OpenTelemetry "chat" span with the messages sent and received, in the
 * GenAI attribute names KUMA's trace receiver reads. TraceWise calls Claude through LangChain4j, which the course
 * template's automatic OpenAI instrumentation does not cover, so the span is written here around the real call.
 */
final class TracingLLMClient extends LLMClientDecorator {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** The current Input's tracer; null between Inputs and when nothing is exported. */
    private volatile Tracer tracer;

    TracingLLMClient(LLMClient inner) {
        super(inner);
    }

    /** The last model call that failed in this Input, or null: the agent loop turns it into a FAILED outcome. */
    private volatile RuntimeException failure;

    /** Starts an Input: its tracer (null when nothing is exported), and no failure yet. */
    void use(Tracer tracer) {
        this.tracer = tracer;
        this.failure = null;
    }

    RuntimeException failure() {
        return failure;
    }

    @Override
    public LLMResponse chat(LLMRequest request) {
        Tracer t = tracer;
        if (t == null) {
            try {
                return inner.chat(request);
            } catch (RuntimeException e) {
                failure = e;
                throw e;
            }
        }
        Span span = t.spanBuilder("chat " + modelId()).setSpanKind(SpanKind.CLIENT).startSpan();
        span.setAttribute("gen_ai.operation.name", "chat");
        span.setAttribute("gen_ai.system", "anthropic");
        span.setAttribute("gen_ai.request.model", modelId());
        span.setAttribute("gen_ai.input.messages", inputMessages(request));
        try (Scope ignored = span.makeCurrent()) {
            LLMResponse response = inner.chat(request);
            span.setAttribute("gen_ai.output.messages", outputMessages(response));
            if (response.usage() != null) {
                span.setAttribute("gen_ai.usage.input_tokens", response.usage().inputTokens());
                span.setAttribute("gen_ai.usage.output_tokens", response.usage().outputTokens());
            }
            span.setStatus(StatusCode.OK);
            return response;
        } catch (RuntimeException e) {
            failure = e;
            span.setStatus(StatusCode.ERROR, String.valueOf(e.getMessage()));
            throw e;
        } finally {
            span.end();
        }
    }

    static String inputMessages(LLMRequest request) {
        ArrayNode messages = JSON.createArrayNode();
        if (request.systemPrompt() != null) {
            messages.addObject().put("role", "system").put("content", request.systemPrompt());
        }
        for (LLMMessage m : request.messages()) {
            switch (m) {
                case LLMMessage.User u -> messages.addObject().put("role", "user").put("content", u.text());
                case LLMMessage.Assistant a -> assistant(messages.addObject(), a.text(), a.toolCalls());
                case LLMMessage.ToolResult r -> messages.addObject().put("role", "tool").put("id", r.callId())
                        .put("name", r.toolName()).put("content", r.content());
            }
        }
        return messages.toString();
    }

    static String outputMessages(LLMResponse response) {
        ArrayNode messages = JSON.createArrayNode();
        assistant(messages.addObject(), response.text(), response.toolCalls());
        return messages.toString();
    }

    private static void assistant(ObjectNode message, String text, List<ToolCall> calls) {
        message.put("role", "assistant").put("content", text == null ? "" : text);
        if (!calls.isEmpty()) {
            ArrayNode toolCalls = message.putArray("tool_calls");
            for (ToolCall c : calls) {
                ObjectNode call = toolCalls.addObject().put("id", c.id()).put("type", "function");
                call.putObject("function").put("name", c.name()).put("arguments", c.argumentsJson());
            }
        }
    }
}
