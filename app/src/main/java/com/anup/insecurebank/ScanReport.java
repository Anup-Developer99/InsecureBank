package com.anup.insecurebank;

import java.util.ArrayList;
import java.util.List;

public final class ScanReport {
    public String fileName = "";
    public String packageName = "Unknown";
    public String versionName = "Unknown";
    public int versionCode;
    public final List<Finding> findings = new ArrayList<>();

    public int count(String severity) {
        int total = 0;
        for (Finding finding : findings) if (severity.equals(finding.severity)) total++;
        return total;
    }
}
