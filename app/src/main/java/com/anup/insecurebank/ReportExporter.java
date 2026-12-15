package com.anup.insecurebank;

import org.json.JSONArray;
import org.json.JSONObject;

public final class ReportExporter {
    private ReportExporter() {}
    public static String toJson(ScanReport r) throws Exception {
        JSONObject root = new JSONObject(); root.put("file", r.fileName); root.put("package", r.packageName);
        root.put("version", r.versionName); root.put("versionCode", r.versionCode);
        JSONArray list = new JSONArray();
        for (Finding f : r.findings) { JSONObject o = new JSONObject(); o.put("severity", f.severity); o.put("title", f.title); o.put("details", f.detail); o.put("recommendation", f.recommendation); list.put(o); }
        root.put("findings", list); return root.toString(2);
    }
    public static String toText(ScanReport r) {
        StringBuilder b = new StringBuilder("InsecureBank APK Security Report\n\nFile: ").append(r.fileName)
                .append("\nPackage: ").append(r.packageName).append("\nVersion: ").append(r.versionName)
                .append("\n\nFindings: ").append(r.findings.size()).append(" (High: ").append(r.count("HIGH"))
                .append(", Medium: ").append(r.count("MEDIUM")).append(", Low: ").append(r.count("LOW")).append(")\n\n");
        for (Finding f : r.findings) b.append("[").append(f.severity).append("] ").append(f.title).append("\n")
                .append(f.detail).append("\nRecommendation: ").append(f.recommendation).append("\n\n");
        b.append("Note: Static analysis is heuristic and cannot prove an application secure."); return b.toString();
    }
}
