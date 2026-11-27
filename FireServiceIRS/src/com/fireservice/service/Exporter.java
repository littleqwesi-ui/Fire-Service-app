package com.fireservice.service;

import com.fireservice.model.Incident;
import com.fireservice.model.TimelineEntry;
import com.fireservice.model.Unit;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Writes incidents out as a spreadsheet (CSV), a printable incident report (HTML) or a PDF incident report. */
public final class Exporter {
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    private Exporter() {}

    /** CSV opens directly in Excel, Google Sheets or LibreOffice. */
    public static void exportCsv(List<Incident> incidents, Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", "Incident ID", "Reported", "Type", "Severity", "Status", "Address", "Area", "Region", "Responding station",
                "Caller", "Phone", "People trapped", "Units", "Dispatched", "On scene", "Under control", "Closed",
                "Response (min)", "Cause", "Injuries", "Fatalities", "Damage estimate", "Officer in charge"));
        for (Incident i : incidents) {
            lines.add(String.join(",",
                    csv(i.getId()), csv(fmt(i.getReportedAt())), csv(i.getType().label()), csv(i.getSeverity().label()),
                    csv(i.getStatus().label()), csv(i.getAddress()), csv(i.getArea()),
                    csv(i.getRegion() == null ? "" : i.getRegion().label()), csv(i.getStation()), csv(i.getCallerName()),
                    csv(i.getCallerPhone()), i.isPeopleTrapped() ? "Yes" : "No", csv(String.join(" ", i.getUnitIds())),
                    csv(fmt(i.getDispatchedAt())), csv(fmt(i.getOnSceneAt())), csv(fmt(i.getControlledAt())),
                    csv(fmt(i.getClosedAt())), i.responseMinutes() < 0 ? "" : Long.toString(i.responseMinutes()),
                    csv(i.getCause() == null ? "" : i.getCause().label()), Integer.toString(i.getInjuries()),
                    Integer.toString(i.getFatalities()), Long.toString(i.getDamageEstimate()), csv(i.getOfficerInCharge())));
        }
        // The BOM makes Excel read accented characters correctly.
        Files.writeString(file, "﻿" + String.join("\r\n", lines) + "\r\n", StandardCharsets.UTF_8);
    }

    /** A one-page incident report that can be opened in any browser and printed or saved as PDF. */
    public static void exportReport(Incident i, List<Unit> units, Path file) throws IOException {
        exportReport(i, units, file, null);
    }

    /** Same report, with the incident's photos embedded when a photo resolver is given. */
    public static void exportReport(Incident i, List<Unit> units, Path file, Function<String, Path> photos) throws IOException {
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html><head><meta charset='utf-8'><title>Incident Report ").append(e(i.getId()))
                .append("</title><style>")
                .append("body{font-family:Segoe UI,Arial,sans-serif;max-width:820px;margin:32px auto;color:#1d1f24;padding:0 16px}")
                .append("h1{margin:0;color:#c62828}h2{border-bottom:2px solid #c62828;padding-bottom:4px;margin-top:28px;font-size:18px}")
                .append("table{border-collapse:collapse;width:100%}td,th{border:1px solid #ccc;padding:6px 8px;text-align:left;vertical-align:top}")
                .append("th{background:#f4f4f4;width:28%}.muted{color:#666}.tag{display:inline-block;padding:2px 10px;border-radius:12px;background:#ffe0dc;color:#b71c1c;font-weight:600}")
                .append("@media print{body{margin:0}}</style></head><body>");
        h.append("<p class='muted'>FIRE SERVICE &middot; INCIDENT REPORT</p>");
        h.append("<h1>").append(e(i.getId())).append(" &mdash; ").append(e(i.getType().label())).append("</h1>");
        h.append("<p><span class='tag'>").append(e(i.getStatus().label())).append("</span> &nbsp; Severity: <b>")
                .append(e(i.getSeverity().label())).append("</b></p>");

        h.append("<h2>Call details</h2><table>");
        row(h, "Reported", fmt(i.getReportedAt()) + " by " + i.getReportedBy());
        row(h, "Location", i.fullLocation() + (i.getLandmark().isBlank() ? "" : " (landmark: " + i.getLandmark() + ")"));
        row(h, "Caller", i.getCallerName() + "  " + i.getCallerPhone());
        if (!i.getStation().isBlank()) row(h, "Responding station", i.getStation() + (i.getRegion() == null ? "" : " (" + i.getRegion().fullName() + ")"));
        if (i.hasCoordinates()) row(h, "Map pin", coords(i));
        row(h, "People trapped", i.isPeopleTrapped() ? "YES" : "No");
        row(h, "Description", i.getDescription());
        h.append("</table>");

        h.append("<h2>Response</h2><table>");
        row(h, "Dispatched", fmt(i.getDispatchedAt()));
        row(h, "First on scene", fmt(i.getOnSceneAt()));
        row(h, "Response time", i.responseMinutes() < 0 ? "-" : i.responseMinutes() + " minutes");
        row(h, "Under control", fmt(i.getControlledAt()));
        row(h, "Closed", fmt(i.getClosedAt()));
        StringBuilder u = new StringBuilder();
        for (String id : i.getUnitIds()) {
            String name = id;
            for (Unit unit : units) if (unit.getId().equals(id)) name = unit.getCallSign() + " (" + unit.getStation() + ")";
            if (u.length() > 0) u.append(", ");
            u.append(name);
        }
        row(h, "Units attended", u.length() == 0 ? "None" : u.toString());
        h.append("</table>");

        if (!i.getCancelReason().isBlank()) {
            h.append("<h2>Cancellation</h2><table>");
            row(h, "Reason", i.getCancelReason());
            h.append("</table>");
        }
        if (i.getCause() != null) {
            h.append("<h2>Post-incident report</h2><table>");
            row(h, "Cause", i.getCause().label());
            row(h, "Injuries", Integer.toString(i.getInjuries()));
            row(h, "Fatalities", Integer.toString(i.getFatalities()));
            row(h, "Estimated damage", String.format(Locale.ENGLISH, "%,d", i.getDamageEstimate()));
            row(h, "Officer in charge", i.getOfficerInCharge());
            row(h, "Final report", i.getFinalReport());
            h.append("</table>");
        }

        if (photos != null && !i.getPhotos().isEmpty()) {
            h.append("<h2>Photos</h2>");
            for (String rel : i.getPhotos()) {
                try {
                    byte[] data = Files.readAllBytes(photos.apply(rel));
                    h.append("<img style='max-width:48%;margin:0 1% 8px 0' src='data:image/jpeg;base64,")
                            .append(java.util.Base64.getEncoder().encodeToString(data)).append("'>");
                } catch (IOException ignored) {
                    // a missing photo should not stop the report
                }
            }
        }

        h.append("<h2>Timeline</h2><table><tr><th>Time</th><th>By</th><th>Entry</th></tr>");
        for (TimelineEntry t : i.getTimeline()) {
            h.append("<tr><td>").append(e(fmt(t.getTime()))).append("</td><td>").append(e(t.getUser()))
                    .append("</td><td>").append(e(t.getText())).append("</td></tr>");
        }
        h.append("</table><p class='muted'>Generated ").append(e(fmt(LocalDateTime.now()))).append("</p></body></html>");
        Files.writeString(file, h.toString(), StandardCharsets.UTF_8);
    }


    /** A real PDF incident report (A4), including the map pin position and photos. */
    public static void exportPdf(Incident i, List<Unit> units, Path file, Function<String, Path> photos) throws IOException {
        SimplePdf pdf = new SimplePdf();
        pdf.banner("FIRE SERVICE  -  INCIDENT REPORT", i.getId());
        pdf.title(i.getType().label());
        pdf.subtitle(i.getId() + "   |   Status: " + i.getStatus().label() + "   |   Severity: " + i.getSeverity().label());

        pdf.section("Call details");
        pdf.row("Reported", fmt(i.getReportedAt()) + " by " + i.getReportedBy());
        pdf.row("Location", i.fullLocation());
        if (!i.getLandmark().isBlank()) pdf.row("Landmark", i.getLandmark());
        if (!i.getStation().isBlank()) pdf.row("Responding station", i.getStation() + (i.getRegion() == null ? "" : " (" + i.getRegion().fullName() + ")"));
        if (i.hasCoordinates()) pdf.row("Map pin", coords(i));
        pdf.row("Caller", (i.getCallerName() + "  " + i.getCallerPhone()).trim());
        pdf.row("People trapped", i.isPeopleTrapped() ? "YES" : "No");
        pdf.row("Description", i.getDescription());

        pdf.section("Response");
        pdf.row("Dispatched", fmt(i.getDispatchedAt()));
        pdf.row("First on scene", fmt(i.getOnSceneAt()));
        pdf.row("Response time", i.responseMinutes() < 0 ? "-" : i.responseMinutes() + " minutes");
        pdf.row("Under control", fmt(i.getControlledAt()));
        pdf.row("Closed", fmt(i.getClosedAt()));
        StringBuilder u = new StringBuilder();
        for (String id : i.getUnitIds()) {
            String name = id;
            for (Unit unit : units) if (unit.getId().equals(id)) name = unit.getCallSign() + " (" + unit.getStation() + ")";
            if (u.length() > 0) u.append(", ");
            u.append(name);
        }
        pdf.row("Units attended", u.length() == 0 ? "None" : u.toString());

        if (!i.getCancelReason().isBlank()) {
            pdf.section("Cancellation");
            pdf.row("Reason", i.getCancelReason());
        }
        if (i.getCause() != null) {
            pdf.section("Post-incident report");
            pdf.row("Cause", i.getCause().label());
            pdf.row("Injuries", Integer.toString(i.getInjuries()));
            pdf.row("Fatalities", Integer.toString(i.getFatalities()));
            pdf.row("Estimated damage", String.format(Locale.ENGLISH, "%,d", i.getDamageEstimate()));
            pdf.row("Officer in charge", i.getOfficerInCharge());
            pdf.row("Final report", i.getFinalReport());
        }

        if (photos != null && !i.getPhotos().isEmpty()) {
            pdf.startNewPageIfNeeded(240);
            pdf.section("Photos");
            float boxW = (pdf.contentWidth() - 12) / 2f, boxH = 170f;
            int col = 0;
            float rowTop = 0, rowH = 0;
            for (String rel : i.getPhotos()) {
                BufferedImage img;
                try {
                    img = PhotoStore.read(photos.apply(rel).toFile());
                } catch (IOException ex) {
                    continue;   // a missing photo should not stop the report
                }
                if (col == 0) {
                    pdf.startNewPageIfNeeded(boxH + 8);
                    rowTop = pdf.y();
                    rowH = 0;
                }
                pdf.setY(rowTop);
                float h = pdf.image(img, pdf.margin() + col * (boxW + 12), boxW, boxH);
                rowH = Math.max(rowH, h);
                col++;
                if (col == 2) {
                    pdf.setY(rowTop + rowH + 10);
                    col = 0;
                }
            }
            if (col == 1) pdf.setY(rowTop + rowH + 10);
        }

        pdf.section("Timeline");
        for (TimelineEntry t : i.getTimeline()) {
            pdf.row(fmt(t.getTime()), t.getUser() + ": " + t.getText());
        }
        pdf.save(file, "Generated " + fmt(LocalDateTime.now()) + "  -  " + i.getId());
    }

    private static String coords(Incident i) {
        return String.format(Locale.ENGLISH, "%.5f, %.5f  (openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=17/%.5f/%.5f)",
                i.getLatitude(), i.getLongitude(), i.getLatitude(), i.getLongitude(), i.getLatitude(), i.getLongitude());
    }

    private static void row(StringBuilder h, String label, String value) {
        h.append("<tr><th>").append(e(label)).append("</th><td>").append(e(value).replace("\n", "<br>")).append("</td></tr>");
    }

    public static String fmt(LocalDateTime t) {
        return t == null ? "" : t.format(TIME);
    }

    private static String e(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String csv(String s) {
        if (s == null) return "";
        // Stop spreadsheet programs treating text as a formula (CSV injection).
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
