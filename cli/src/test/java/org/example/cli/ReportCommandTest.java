package org.example.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportCommandTest {

    @Test
    void call_generatesHtmlFile(@TempDir Path tempDir) throws Exception {
        InMemoryTransactionRepository repo = new InMemoryTransactionRepository();
        repo.add(TransactionFixtures.withMerchant(java.util.UUID.randomUUID(), "ShopA"));

        Path output = tempDir.resolve("report.html");
        List<Path> opened = new ArrayList<>();

        ReportCommand cmd = new ReportCommand(repo, opened::add);
        cmd.setFrom("2026-01-01");
        cmd.setTo("2026-01-31");
        cmd.setOutput(output.toString());

        int exitCode = cmd.call();

        assertEquals(0, exitCode);
        assertTrue(Files.exists(output), "Report file should be created");
        String html = Files.readString(output);
        assertTrue(html.startsWith("<!DOCTYPE html>"), "Output should be valid HTML");
        assertTrue(html.contains("REPORT_DATA"), "Report should contain data");
    }

    @Test
    void call_opensBrowserWithReportPath(@TempDir Path tempDir) throws Exception {
        InMemoryTransactionRepository repo = new InMemoryTransactionRepository();
        Path output = tempDir.resolve("report.html");
        List<Path> opened = new ArrayList<>();

        ReportCommand cmd = new ReportCommand(repo, opened::add);
        cmd.setFrom("2026-01-01");
        cmd.setTo("2026-01-31");
        cmd.setOutput(output.toString());

        cmd.call();

        assertEquals(1, opened.size(), "Browser opener should be called once");
        assertEquals(output, opened.get(0), "Browser opener should receive the report path");
    }

    @Test
    void call_defaultsToLast12MonthsWhenNoDatesProvided(@TempDir Path tempDir) {
        InMemoryTransactionRepository repo = new InMemoryTransactionRepository();
        Path output = tempDir.resolve("report.html");

        ReportCommand cmd = new ReportCommand(repo, p -> {
        });
        cmd.setOutput(output.toString());

        int exitCode = cmd.call();

        assertEquals(0, exitCode, "Should succeed with default date range");
        assertTrue(Files.exists(output), "Report file should be created");
    }

    @Test
    void call_returnsErrorOnInvalidDateFormat() {
        InMemoryTransactionRepository repo = new InMemoryTransactionRepository();
        List<Path> opened = new ArrayList<>();

        ReportCommand cmd = new ReportCommand(repo, opened::add);
        cmd.setFrom("not-a-date");

        int exitCode = cmd.call();

        assertEquals(1, exitCode, "Should fail on invalid date format");
        assertTrue(opened.isEmpty(), "Browser should not be opened on error");
    }
}
