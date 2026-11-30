package com.gathin.tvhome;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Checks GitHub Releases for a newer PureBoxTV version. */
public final class UpdateChecker {

    public static final String RELEASES_API_URL = "https://api.github.com/repos/soyjoao/PureBoxTV/releases/latest";
    public static final String RELEASES_WEB_URL = "https://github.com/soyjoao/PureBoxTV/releases/latest";

    public static final class ReleaseInfo {
        public final String tagName;
        public final String htmlUrl;
        public final boolean isNewer;

        public ReleaseInfo(String tagName, String htmlUrl, boolean isNewer) {
            this.tagName = tagName;
            this.htmlUrl = htmlUrl;
            this.isNewer = isNewer;
        }
    }

    private UpdateChecker() { }

    /** Fetches the latest release metadata synchronously (call on a background thread). */
    public static ReleaseInfo fetchLatest(String currentVersion) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(RELEASES_API_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "PureBoxTV");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            JSONObject obj = new JSONObject(sb.toString());
            String tag = obj.optString("tag_name", "").trim();
            if (tag.isEmpty()) return null;
            String htmlUrl = obj.optString("html_url", RELEASES_WEB_URL).trim();
            if (htmlUrl.isEmpty()) htmlUrl = RELEASES_WEB_URL;
            return new ReleaseInfo(tag, htmlUrl, isNewerVersion(tag, currentVersion));
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Compares a candidate release version (e.g. "v3.6.0.2212" or "v3.6.0.2211b") against
     * the installed version (e.g. "3.6.0.2211a-dev"). Ignores leading "v" and "-dev" suffixes.
     */
    public static boolean isNewerVersion(String latest, String current) {
        if (latest == null || latest.trim().isEmpty()) return false;
        if (current == null || current.trim().isEmpty()) return true;
        List<String> a = tokenizeVersion(normalize(latest));
        List<String> b = tokenizeVersion(normalize(current));
        int max = Math.max(a.size(), b.size());
        for (int i = 0; i < max; i++) {
            String ta = i < a.size() ? a.get(i) : "0";
            String tb = i < b.size() ? b.get(i) : "0";
            boolean na = isNumeric(ta);
            boolean nb = isNumeric(tb);
            int cmp;
            if (na && nb) {
                cmp = Long.compare(Long.parseLong(ta), Long.parseLong(tb));
            } else if (na != nb) {
                // Missing trailing letter ("0") vs letter ("a"): a letter suffix like 2211a is newer than 2211.
                if (i >= b.size() && !na) cmp = 1;
                else if (i >= a.size() && !nb) cmp = -1;
                else cmp = ta.compareToIgnoreCase(tb);
            } else {
                cmp = ta.compareToIgnoreCase(tb);
            }
            if (cmp != 0) return cmp > 0;
        }
        return false;
    }

    static String normalize(String v) {
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        int dash = s.indexOf('-');
        if (dash >= 0) s = s.substring(0, dash);
        return s.trim();
    }

    private static List<String> tokenizeVersion(String s) {
        List<String> tokens = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int mode = 0; // 1 = digit, 2 = letter
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) {
                if (mode != 1 && cur.length() > 0) {
                    tokens.add(cur.toString());
                    cur.setLength(0);
                }
                cur.append(c);
                mode = 1;
            } else if (Character.isLetter(c)) {
                if (mode != 2 && cur.length() > 0) {
                    tokens.add(cur.toString());
                    cur.setLength(0);
                }
                cur.append(Character.toLowerCase(c));
                mode = 2;
            } else {
                if (cur.length() > 0) {
                    tokens.add(cur.toString());
                    cur.setLength(0);
                }
                mode = 0;
            }
        }
        if (cur.length() > 0) tokens.add(cur.toString());
        return tokens;
    }

    private static boolean isNumeric(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    public static String displayVersion(String versionName) {
        if (versionName == null || versionName.isEmpty()) return "v?";
        String v = versionName.trim();
        return (v.startsWith("v") || v.startsWith("V")) ? v : ("v" + v);
    }
}
