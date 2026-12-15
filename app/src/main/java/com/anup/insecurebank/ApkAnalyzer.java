package com.anup.insecurebank;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.net.Uri;
import android.os.Build;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ApkAnalyzer {
    private ApkAnalyzer() {}

    @SuppressWarnings("deprecation")
    public static ScanReport analyze(Context context, Uri apkUri, String fileName) throws Exception {
        ScanReport report = new ScanReport();
        report.fileName = fileName;
        PackageManager pm = context.getPackageManager();
        String path = context.getCacheDir() + "/scan-target.apk";
        try (InputStream in = context.getContentResolver().openInputStream(apkUri);
             java.io.FileOutputStream out = new java.io.FileOutputStream(path)) {
            if (in == null) throw new IllegalStateException("Unable to read selected APK");
            byte[] buffer = new byte[8192]; int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        }
        int flags = PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES |
                PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS | PackageManager.GET_PERMISSIONS;
        PackageInfo info = pm.getPackageArchiveInfo(path, flags);
        if (info == null || info.applicationInfo == null) throw new IllegalArgumentException("This file is not a readable Android APK.");
        ApplicationInfo app = info.applicationInfo;
        report.packageName = info.packageName == null ? "Unknown" : info.packageName;
        report.versionName = info.versionName == null ? "Not set" : info.versionName;
        if (Build.VERSION.SDK_INT >= 28) report.versionCode = (int) info.getLongVersionCode(); else report.versionCode = info.versionCode;

        if ((app.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0)
            add(report, "HIGH", "Debuggable application", "The APK is marked android:debuggable=true.", "Disable debuggable in release builds and verify the release variant.");
        if ((app.flags & ApplicationInfo.FLAG_ALLOW_BACKUP) != 0)
            add(report, "MEDIUM", "Application backup enabled", "The APK allows Android backup by default.", "Review backup rules and exclude authentication tokens, private records, and sensitive databases.");
        if (Build.VERSION.SDK_INT >= 23 && app.targetSdkVersion < 28)
            add(report, "MEDIUM", "Outdated target SDK", "Target SDK is " + app.targetSdkVersion + "; older platform behavior may apply.", "Update targetSdkVersion and retest behavior against current Android security requirements.");
        if (Build.VERSION.SDK_INT >= 24 && app.targetSdkVersion >= 24 && app.networkSecurityConfigRes != 0)
            add(report, "INFO", "Network security configuration present", "A network security configuration resource is referenced. Its rules require manual review.", "Inspect cleartextTrafficPermitted, trust anchors, and debug-only overrides.");
        if (app.targetSdkVersion < 28)
            add(report, "LOW", "Legacy cleartext policy may apply", "Older target SDKs may permit cleartext traffic depending on platform behavior.", "Set an explicit network security policy and use HTTPS for sensitive traffic.");

        if (info.requestedPermissions != null) {
            for (String permission : info.requestedPermissions) {
                if (isSensitivePermission(permission)) add(report, "INFO", "Sensitive permission requested", permission, "Confirm the permission is essential, request it only when needed, and explain its use to users.");
            }
        }
        inspectComponents(report, info);
        inspectDexStrings(context, apkUri, report);
        if (report.findings.isEmpty()) add(report, "INFO", "No configured checks triggered", "No issues were detected by the current static checks.", "This is not proof that the APK is secure. Perform a full authorized security review.");
        return report;
    }

    private static void inspectComponents(ScanReport report, PackageInfo info) {
        if (info.activities != null) for (android.content.pm.ActivityInfo c : info.activities) checkComponent(report, "Activity", c);
        if (info.services != null) for (android.content.pm.ServiceInfo c : info.services) checkComponent(report, "Service", c);
        if (info.receivers != null) for (android.content.pm.ActivityInfo c : info.receivers) checkComponent(report, "Receiver", c);
        if (info.providers != null) for (android.content.pm.ProviderInfo c : info.providers) {
            if (c.exported) add(report, "MEDIUM", "Exported content provider", c.name + " is exported.", "Restrict access with appropriate permissions and validate every incoming request.");
        }
    }

    private static void checkComponent(ScanReport report, String type, ComponentInfo c) {
        if (c.exported) add(report, "MEDIUM", "Exported " + type.toLowerCase(Locale.ROOT), c.name + " is externally accessible according to the parsed manifest.", "Verify that external access is intentional and protected by suitable permissions and input validation.");
    }

    private static boolean isSensitivePermission(String p) {
        return p != null && (p.contains("READ_SMS") || p.contains("RECEIVE_SMS") || p.contains("SEND_SMS") ||
                p.contains("READ_CONTACTS") || p.contains("WRITE_CONTACTS") || p.contains("RECORD_AUDIO") ||
                p.contains("CAMERA") || p.contains("READ_CALL_LOG") || p.contains("ACCESS_FINE_LOCATION") ||
                p.contains("READ_EXTERNAL_STORAGE") || p.contains("MANAGE_EXTERNAL_STORAGE"));
    }

    private static void inspectDexStrings(Context context, Uri uri, ScanReport report) {
        // Heuristic string indicators only; binary DEX scanning can produce false positives.
        try (InputStream raw = context.getContentResolver().openInputStream(uri);
             ZipInputStream zip = new ZipInputStream(raw)) {
            if (raw == null) return;
            ZipEntry entry; byte[] bytes = new byte[2 * 1024 * 1024];
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.getName().matches("classes(\\\\d+)?\\\\.dex")) continue;
                int used = 0, n;
                while (used < bytes.length && (n = zip.read(bytes, used, bytes.length - used)) > 0) used += n;
                String data = new String(bytes, 0, used, StandardCharsets.ISO_8859_1);
                String lower = data.toLowerCase(Locale.ROOT);
                if (lower.contains("http://")) add(report, "LOW", "HTTP URL string detected", "A DEX file contains an HTTP URL string; this does not prove sensitive data is sent without encryption.", "Review each endpoint and use HTTPS with correct certificate validation.");
                if (lower.contains("trustall") || lower.contains("allowallhostnameverifier") || lower.contains("sethostnameverifier"))
                    add(report, "MEDIUM", "Potential permissive TLS code indicator", "A DEX string resembles a permissive TLS or hostname-verifier implementation.", "Manually inspect TLS code and retain normal certificate and hostname validation.");
                if (lower.contains("mode_world_readable") || lower.contains("mode_world_writeable"))
                    add(report, "HIGH", "Legacy world-accessible storage indicator", "A DEX string references a legacy world-readable or world-writable file mode.", "Use app-private storage and Android Keystore for sensitive material.");
                if (lower.contains("des/" ) || lower.contains("cipher.getinstance(\"des") || lower.contains("md5") || lower.contains("sha1"))
                    add(report, "LOW", "Weak cryptography indicator", "A DEX string references a legacy algorithm name. Usage and security impact are unconfirmed.", "Review cryptographic call sites and prefer modern authenticated encryption and approved hash functions.");
                if (lower.contains("begin private key") || lower.contains("api_key=") || lower.contains("client_secret"))
                    add(report, "MEDIUM", "Possible embedded secret marker", "A DEX string contains a generic secret-related marker. No secret value is displayed.", "Verify whether credentials are embedded; rotate exposed credentials and move secrets to a secure backend.");
            }
        } catch (Exception ignored) { /* APK parsing findings remain available if heuristic scan fails. */ }
    }

    private static void add(ScanReport r, String s, String t, String d, String fix) { r.findings.add(new Finding(s, t, d, fix)); }
}
