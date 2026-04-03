package com.example.healing;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

/**
 * Singleton report that collects all healing events across a test run.
 *
 * At end of suite, call printSummary() to log a breakdown of:
 *   - Total elements located
 *   - Primary success vs healed vs failed
 *   - Which elements needed healing and what worked
 *
 * Call exportHtml() to write a standalone HTML report.
 */
public class HealingReport {

    private static final Logger log = Logger.getLogger(HealingReport.class.getName());
    private static final HealingReport INSTANCE = new HealingReport();

    private final List<HealingResult> results = Collections.synchronizedList(new ArrayList<>());

    private HealingReport() {}

    public static HealingReport getInstance() { return INSTANCE; }

    public void record(HealingResult result) {
        results.add(result);
        if (result.wasHealed()) {
            log.warning(result.toString());
        }
    }

    public List<HealingResult> getResults() {
        return Collections.unmodifiableList(results);
    }

    public void printSummary() {
        long total   = results.size();
        long primary = results.stream().filter(r -> r.getStatus() == HealingResult.Status.PRIMARY_SUCCESS).count();
        long healed  = results.stream().filter(r -> r.getStatus() == HealingResult.Status.HEALED).count();
        long failed  = results.stream().filter(r -> r.getStatus() == HealingResult.Status.FAILED).count();

        System.out.println("\n╔══════════════════════════════════════╗");
        System.out.println("║       Self-Healing Locator Report     ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.printf("  Total lookups : %d%n", total);
        System.out.printf("  ✓ Primary OK  : %d%n", primary);
        System.out.printf("  ⚕ Healed      : %d%n", healed);
        System.out.printf("  ✗ Failed      : %d%n", failed);

        if (healed > 0) {
            System.out.println("\n  Healed elements:");
            results.stream()
                    .filter(HealingResult::wasHealed)
                    .forEach(r -> System.out.printf(
                            "    • %-30s  primary: %-35s  healed with: %s%n",
                            r.getElementName(),
                            r.getPrimaryStrategy(),
                            r.getUsedStrategy()));
        }

        if (healed > 0) {
            System.out.println("\n  ⚠ Update these locators in your POM to avoid future healing overhead:");
            results.stream()
                    .filter(HealingResult::wasHealed)
                    .forEach(r -> System.out.printf(
                            "    %s  →  replace %s with %s%n",
                            r.getElementName(),
                            r.getPrimaryStrategy(),
                            r.getUsedStrategy()));
        }

        System.out.println();
    }

    public void exportHtml(String outputPath) throws IOException {
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        long total   = results.size();
        long primary = results.stream().filter(r -> r.getStatus() == HealingResult.Status.PRIMARY_SUCCESS).count();
        long healed  = results.stream().filter(r -> r.getStatus() == HealingResult.Status.HEALED).count();
        long failed  = results.stream().filter(r -> r.getStatus() == HealingResult.Status.FAILED).count();

        StringBuilder rows = new StringBuilder();
        for (HealingResult r : results) {
            String statusClass = switch (r.getStatus()) {
                case PRIMARY_SUCCESS -> "success";
                case HEALED          -> "healed";
                case FAILED          -> "failed";
            };
            String statusIcon = switch (r.getStatus()) {
                case PRIMARY_SUCCESS -> "✓";
                case HEALED          -> "⚕";
                case FAILED          -> "✗";
            };
            rows.append(String.format("""
                <tr class="%s">
                    <td>%s %s</td>
                    <td>%s</td>
                    <td>%s</td>
                    <td>%s</td>
                    <td>%d</td>
                </tr>
                """,
                    statusClass, statusIcon, r.getStatus(),
                    r.getElementName(),
                    r.getPrimaryStrategy() != null ? r.getPrimaryStrategy() : "—",
                    r.getUsedStrategy()    != null ? r.getUsedStrategy()    : "—",
                    r.getAttemptsCount()));
        }

        String html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>Self-Healing Locator Report</title>
                <style>
                    body { font-family: monospace; background: #1e1e1e; color: #d4d4d4; padding: 2rem; }
                    h1   { color: #4fc3f7; }
                    .stats { display: flex; gap: 2rem; margin-bottom: 2rem; }
                    .stat { background: #2d2d2d; border-radius: 8px; padding: 1rem 2rem; text-align: center; }
                    .stat .n { font-size: 2rem; font-weight: bold; }
                    .stat .l { font-size: 0.8rem; color: #888; }
                    table  { width: 100%%; border-collapse: collapse; }
                    th     { background: #2d2d2d; padding: 0.5rem 1rem; text-align: left; color: #888; }
                    td     { padding: 0.5rem 1rem; border-bottom: 1px solid #333; }
                    .success td:first-child { color: #4caf50; }
                    .healed  td:first-child { color: #ff9800; }
                    .failed  td:first-child { color: #f44336; }
                    .ts { color: #555; font-size: 0.8rem; margin-top: 2rem; }
                </style>
            </head>
            <body>
                <h1>⚕ Self-Healing Locator Report</h1>
                <div class="stats">
                    <div class="stat"><div class="n">%d</div><div class="l">Total</div></div>
                    <div class="stat"><div class="n" style="color:#4caf50">%d</div><div class="l">Primary OK</div></div>
                    <div class="stat"><div class="n" style="color:#ff9800">%d</div><div class="l">Healed</div></div>
                    <div class="stat"><div class="n" style="color:#f44336">%d</div><div class="l">Failed</div></div>
                </div>
                <table>
                    <thead><tr>
                        <th>Status</th><th>Element</th>
                        <th>Primary Strategy</th><th>Used Strategy</th><th>Attempts</th>
                    </tr></thead>
                    <tbody>%s</tbody>
                </table>
                <div class="ts">Generated: %s</div>
            </body>
            </html>
            """.formatted(total, primary, healed, failed, rows, timestamp);

        try (FileWriter fw = new FileWriter(outputPath)) {
            fw.write(html);
        }
        log.info("Healing report written to: " + outputPath);
    }

    public void reset() { results.clear(); }
}
