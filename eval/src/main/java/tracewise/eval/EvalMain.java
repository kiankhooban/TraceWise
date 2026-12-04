package tracewise.eval;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import tracewise.app.AppConfig;
import tracewise.app.TraceWiseBootstrap;
import tracewise.domain.ActorType;
import tracewise.llm.ModelConfig;

/**
 * Stage 3 entry point for KUMA: java -jar tracewise-eval.jar --eval-session runs one Case (one TraceWise session) over
 * stdin and stdout; --build-seed FILE builds the database every Case starts from. Settings come from the environment:
 * TRACEWISE_LLM and TRACEWISE_MODEL as for the CLI, ANTHROPIC_API_KEY, TRACEWISE_HOME (default: the current folder),
 * and TRACEWISE_EVAL_SEED (default: eval-seed.db in TRACEWISE_HOME).
 */
public final class EvalMain {

    private EvalMain() {
    }

    public static void main(String[] args) {
        // stdout belongs to the protocol: anything a library prints goes to stderr instead
        PrintWriter protocol = new PrintWriter(new OutputStreamWriter(new FileOutputStream(FileDescriptor.out),
                StandardCharsets.UTF_8), true);
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
        PrintWriter err = new PrintWriter(new OutputStreamWriter(System.err, StandardCharsets.UTF_8), true);
        Path home = Path.of(System.getenv().getOrDefault("TRACEWISE_HOME", "."));
        if (args.length == 2 && args[0].equals("--build-seed")) {
            EvalSeed.build(Path.of(args[1]), home.resolve("data/samples/scenarios.csv"), home.resolve("data/replays"));
            err.println("Built " + args[1]);
            return;
        }
        if (args.length != 1 || !args[0].equals("--eval-session")) {
            err.println("Usage: java -jar tracewise-eval.jar --eval-session | --build-seed FILE");
            System.exit(2);
        }
        System.exit(session(home, protocol, err));
    }

    static int session(Path home, PrintWriter out, PrintWriter err) {
        Path db = null;
        try {
            Path seed = Path.of(System.getenv().getOrDefault("TRACEWISE_EVAL_SEED", home.resolve("eval-seed.db").toString()));
            db = Files.createTempFile("tracewise-case-", ".db");
            if (Files.exists(seed)) {
                Files.copy(seed, db, StandardCopyOption.REPLACE_EXISTING); // every Case starts from the same data
            } else {
                err.println("No " + seed + "; building the starting database from the recordings");
                EvalSeed.build(db, home.resolve("data/samples/scenarios.csv"), home.resolve("data/replays"));
            }
            var config = new AppConfig(db, "kuma-evaluator", ActorType.ANALYST,
                    ModelConfig.of(System.getenv().getOrDefault("TRACEWISE_LLM", AppConfig.DEFAULT_PROVIDER),
                            System.getenv().getOrDefault("TRACEWISE_MODEL", AppConfig.DEFAULT_MODEL), false),
                    home.resolve("data/replays"), home.resolve(".env"));
            var model = new TracingLLMClient(TraceWiseBootstrap.model(config)); // a missing key fails here, at once
            try (var facade = TraceWiseBootstrap.create(config, () -> model)) {
                return new EvalSession(facade, model, err)
                        .run(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)), out);
            }
        } catch (Exception e) {
            err.println("Evaluation session failed: " + e);
            return 1;
        } finally {
            if (db != null) {
                try {
                    Files.deleteIfExists(db);
                } catch (java.io.IOException ignored) {
                    // a temporary file; the system removes it later
                }
            }
        }
    }
}
