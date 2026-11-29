package com.guilhermepagio.aureus.backend.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Utilitário de sanitização e resolução segura de metadados HTTP e tipos de exceção para logs de segurança.
 */
public final class SecurityLogSupport {

    private static final String DEFAULT_METHOD = "UNKNOWN";
    private static final String DEFAULT_URI = "/";
    private static final String DEFAULT_EXCEPTION = "Exception";

    static final int MAX_METHOD_LENGTH = 32;
    static final int MAX_URI_LENGTH = 512;
    static final int MAX_EXCEPTION_LENGTH = 128;

    private SecurityLogSupport() {
    }

    public static String resolveMethod(final HttpServletRequest request) {
        return resolveMethod(request, DEFAULT_METHOD);
    }

    public static String resolveMethod(final HttpServletRequest request, final String fallback) {
        if (request != null) {
            final String sanitized = sanitizeAndTruncate(request.getMethod(), MAX_METHOD_LENGTH);
            if (!sanitized.isBlank()) {
                return sanitized;
            }
        }
        final String sanitizedFallback = sanitizeAndTruncate(fallback, MAX_METHOD_LENGTH);
        return sanitizedFallback.isBlank() ? DEFAULT_METHOD : sanitizedFallback;
    }

    public static String resolveUri(final HttpServletRequest request) {
        return resolveUri(request, DEFAULT_URI);
    }

    public static String resolveUri(final HttpServletRequest request, final String fallback) {
        if (request != null && request.getRequestURI() != null) {
            final String sanitized = sanitizeUriValue(request.getRequestURI());
            if (!sanitized.isBlank()) {
                return sanitized;
            }
        }
        final String sanitizedFallback = sanitizeUriValue(fallback);
        return sanitizedFallback.isBlank() ? DEFAULT_URI : sanitizedFallback;
    }

    public static String resolveExceptionType(final Throwable ex) {
        if (ex == null) {
            return DEFAULT_EXCEPTION;
        }
        Class<?> current = ex.getClass();
        while (current != null) {
            final String simpleName = current.getSimpleName();
            if (!simpleName.isBlank() && !simpleName.startsWith("$")) {
                final int dollarIdx = simpleName.indexOf('$');
                final String withoutSuffix = dollarIdx > 0 ? simpleName.substring(0, dollarIdx) : simpleName;
                final String sanitized = sanitizeAndTruncate(withoutSuffix, MAX_EXCEPTION_LENGTH);
                if (!sanitized.isBlank()) {
                    return sanitized;
                }
            }
            current = current.getSuperclass();
        }
        return DEFAULT_EXCEPTION;
    }

    private static String sanitizeUriValue(final String rawUri) {
        if (rawUri == null || rawUri.isEmpty()) {
            return "";
        }
        final int cutIndex = findFirstCutIndex(rawUri);
        final String withoutSuffix = cutIndex >= 0 ? rawUri.substring(0, cutIndex) : rawUri;
        return sanitizeAndTruncate(withoutSuffix, MAX_URI_LENGTH);
    }

    private static int findFirstCutIndex(final String value) {
        int minIndex = -1;
        for (int i = 0; i < value.length(); i++) {
            final char ch = value.charAt(i);
            if (ch == '?' || ch == ';' || ch == '#') {
                minIndex = i;
                break;
            }
        }
        return minIndex;
    }

    private static String sanitizeAndTruncate(final String value, final int maxLength) {
        if (value == null || value.isEmpty() || maxLength <= 0) {
            return "";
        }
        final StringBuilder sb = new StringBuilder(Math.min(value.length(), maxLength));
        for (int i = 0; i < value.length(); ) {
            final int cp = value.codePointAt(i);
            final int charCount = Character.charCount(cp);
            i += charCount;
            if (!isAllowedCodePoint(cp)) {
                continue;
            }
            if (sb.length() + charCount > maxLength) {
                break;
            }
            sb.appendCodePoint(cp);
        }
        return sb.toString();
    }

    private static boolean isAllowedCodePoint(final int cp) {
        return !Character.isISOControl(cp)
                && !Character.isWhitespace(cp)
                && !Character.isSpaceChar(cp)
                && Character.getType(cp) != Character.FORMAT
                && cp != '=';
    }
}
