package tracewise.eval;

import java.nio.file.Files;
import java.nio.file.Path;
import tracewise.app.AppConfig;
import tracewise.app.TraceWiseBootstrap;
import tracewise.app.TriageLimits;
import tracewise.domain.ActorType;
import tracewise.llm.ModelConfig;

/**
 * The database every KUMA Case starts from: the sample transactions, the six rules run, and the four alerts triaged
 * by the agent from the committed recordings (data/replays). Built once, offline and without a key, so every Case
 * starts from the same cases, findings and waiting proposals.
 */
final class EvalSeed {

    private EvalSeed() {
    }

    static void build(Path seed, Path transactions, Path replays) {
        try {
            Files.deleteIfExists(seed);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot replace " + seed, e);
        }
        var config = new AppConfig(seed, "tracewise-seed", ActorType.ANALYST,
                ModelConfig.of("replay", "claude-haiku-5-5", false), replays, seed.resolveSibling(".env-unused"));
        try (var facade = TraceWiseBootstrap.create(config)) {
            facade.importTransactions(transactions);
            facade.runMonitoring();
            var report = facade.triage(TriageLimits.DEFAULT, null);
            if (report.failed() > 0) {
                throw new IllegalStateException("The recorded triage did not replay: " + report.failures());
            }
        }
    }
}
