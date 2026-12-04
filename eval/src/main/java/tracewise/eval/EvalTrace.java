package tracewise.eval;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * The trace exporter for one KUMA Input, after the course template's EvalTrace: the runner sends fresh OTLP settings
 * with every Input, so each Input gets its own provider, and delivered() reports whether the spans really arrived.
 */
final class EvalTrace implements AutoCloseable {

    /** Used when an Input carries no OTLP settings (a local test): spans go nowhere and nothing is claimed. */
    static final EvalTrace NONE = new EvalTrace(null);

    private final CheckedExporter exporter;
    private final SdkTracerProvider provider;

    private EvalTrace(SpanExporter delegate) {
        this.exporter = delegate == null ? null : new CheckedExporter(delegate);
        this.provider = exporter == null ? null
                // one batch per Input, sent by delivered(): a span per request overran the exporter's thread pool
                : SdkTracerProvider.builder().addSpanProcessor(BatchSpanProcessor.builder(exporter)
                        .setScheduleDelay(Duration.ofMinutes(10)).setMaxExportBatchSize(512).build()).build();
    }

    /** The runner's settings: endpoint, http/protobuf, and an "Authorization=Bearer ..." header for the exporter only. */
    static EvalTrace fromSettings(Map<String, String> settings) {
        if (settings == null || settings.isEmpty()) {
            return NONE;
        }
        String endpoint = settings.get("OTEL_EXPORTER_OTLP_TRACES_ENDPOINT");
        String protocol = settings.get("OTEL_EXPORTER_OTLP_TRACES_PROTOCOL");
        String headers = settings.get("OTEL_EXPORTER_OTLP_TRACES_HEADERS");
        String prefix = "Authorization=";
        if (endpoint == null || !"http/protobuf".equals(protocol) || headers == null
                || !headers.startsWith(prefix + "Bearer ")) {
            throw new IllegalStateException("Expected the OTLP settings from the course runner");
        }
        return new EvalTrace(OtlpHttpSpanExporter.builder()
                .setEndpoint(endpoint)
                .addHeader("Authorization", headers.substring(prefix.length()))
                .setTimeout(Duration.ofSeconds(10))
                .build());
    }

    static EvalTrace forTest(SpanExporter exporter) {
        return new EvalTrace(exporter);
    }

    /** null when nothing is exported for this Input. */
    Tracer tracer() {
        return provider == null ? null : provider.get("tracewise.eval");
    }

    /** True only when spans were exported and every export succeeded. */
    boolean delivered() {
        if (provider == null) {
            return false;
        }
        boolean flushed = provider.forceFlush().join(12, TimeUnit.SECONDS).isSuccess();
        return flushed && !exporter.exports.isEmpty()
                && CompletableResultCode.ofAll(exporter.exports).join(12, TimeUnit.SECONDS).isSuccess();
    }

    @Override
    public void close() {
        if (provider != null) {
            provider.close();
        }
    }

    private static final class CheckedExporter implements SpanExporter {
        private final SpanExporter delegate;
        private final Collection<CompletableResultCode> exports = new ConcurrentLinkedQueue<>();

        CheckedExporter(SpanExporter delegate) {
            this.delegate = delegate;
        }

        @Override
        public CompletableResultCode export(Collection<SpanData> spans) {
            CompletableResultCode result = delegate.export(spans);
            exports.add(result);
            return result;
        }

        @Override
        public CompletableResultCode flush() {
            return delegate.flush();
        }

        @Override
        public CompletableResultCode shutdown() {
            return delegate.shutdown();
        }
    }
}
