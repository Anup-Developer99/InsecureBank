# InsecureBank

**Native Java Android APK Security Analyzer**

InsecureBank performs local static analysis of Android APK files and presents potential security indicators with severity, explanations and remediation guidance.

## Features
- APK selection through Android Storage Access Framework.
- Debuggable flag, backup setting and target SDK checks.
- Sensitive permission and exported component review.
- Heuristic DEX string checks for HTTP URLs, permissive TLS indicators, legacy cryptography and possible embedded-secret markers.
- JSON and text report export.

## Build
Open in Android Studio with JDK 17, sync Gradle, and build the `app` debug variant. Android Gradle Plugin 8.6.1 and compile SDK 35 are configured.

## Limitations
This is a static-analysis learning tool. Heuristics can produce false positives and false negatives. It does not execute APKs or exploit vulnerabilities. Manually verify findings and only analyze APKs you own or are authorized to assess.
