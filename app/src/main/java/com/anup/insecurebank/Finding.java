package com.anup.insecurebank;

public final class Finding {
    public final String severity;
    public final String title;
    public final String detail;
    public final String recommendation;

    public Finding(String severity, String title, String detail, String recommendation) {
        this.severity = severity;
        this.title = title;
        this.detail = detail;
        this.recommendation = recommendation;
    }
}
