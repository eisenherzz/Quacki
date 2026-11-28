package de.quacki.news;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NewsChecker {

    private static final String TAG = "Quacki";

    private static final String FEED_URL =
            "https://baedle.com/neuigkeiten/index.json";

    private static final String PREFS = "news_state";

    private static final int CONNECT_TIMEOUT = 15000;
    private static final int READ_TIMEOUT = 15000;

    private static final int MAX_FEED_SIZE = 2 * 1024 * 1024;

    public static void check(Context context) {

        HttpURLConnection connection = null;

        try {

            SharedPreferences prefs =
                    context.getSharedPreferences(
                            PREFS,
                            Context.MODE_PRIVATE
                    );

            URL url = new URL(FEED_URL);

            connection =
                    (HttpURLConnection) url.openConnection();

            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            connection.setRequestMethod("GET");

            connection.setRequestProperty(
                    "User-Agent", "Quacki/1.0"
            );

            connection.setRequestProperty(
                    "Accept", "application/json"
            );

            // ETag verwenden

            String etag = prefs.getString("etag", null);

            if (etag != null) {
                connection.setRequestProperty(
                        "If-None-Match", etag
                );
            }

            // Last-Modified verwenden

            long modified =
                    prefs.getLong("last_modified", 0);

            if (modified > 0) {
                connection.setIfModifiedSince(modified);
            }

            int response = connection.getResponseCode();

            if (response == HttpURLConnection.HTTP_NOT_MODIFIED) {

                Log.d(TAG, "Keine neuen Feed-Daten (304)");
                return;
            }

            if (response != HttpURLConnection.HTTP_OK) {

                Log.w(TAG, "HTTP-Fehler: " + response);
                return;
            }

            // Feed lesen

            String json = readResponse(
                    connection.getInputStream()
            );

            JSONObject root = new JSONObject(json);

            JSONArray items = root.getJSONArray("items");

            Set<String> known = new HashSet<>(
                    prefs.getStringSet(
                            "known_ids",
                            new HashSet<>()
                    )
            );

            boolean initialized =
                    prefs.getBoolean("initialized", false);

            Set<String> updated = new HashSet<>(known);

            List<NewsItem> newItems = new ArrayList<>();

            for (int i = 0; i < items.length(); i++) {

                try {

                    JSONObject item = items.getJSONObject(i);

                    String id = item.optString("id", "");
                    String title = item.optString("title", "");
                    String summary = item.optString("summary", "");
                    String articleUrl = item.optString("url", "");

                    if (id.isEmpty()) {
                        continue;
                    }

                    if (!isValidUrl(articleUrl)) {
                        Log.w(TAG, "Ungültige Artikel-URL: " + articleUrl);
                        continue;
                    }

                    if (updated.contains(id)) {
                        continue;
                    }

                    updated.add(id);

                    if (initialized) {

                        newItems.add(
                                new NewsItem(
                                        id,
                                        title,
                                        summary,
                                        articleUrl
                                )
                        );
                    }

                } catch (Exception e) {

                    Log.w(TAG,
                            "Fehlerhafter Feed-Eintrag " + i, e);
                }
            }

            // Erst nach erfolgreicher Verarbeitung speichern

            SharedPreferences.Editor editor =
                    prefs.edit();

            editor.putStringSet("known_ids", updated);

            editor.putBoolean("initialized", true);

            String newEtag =
                    connection.getHeaderField("ETag");

            if (newEtag != null) {
                editor.putString("etag", newEtag);
            }

            long newModified =
                    connection.getLastModified();

            if (newModified > 0) {
                editor.putLong("last_modified", newModified);
            }

            editor.apply();

            Log.i(TAG,
                    "Feed geprüft. Neue Artikel: "
                            + newItems.size());

            // Benachrichtigungen

            if (!newItems.isEmpty()) {

                NotificationHelper.showNewArticles(
                        context,
                        newItems
                );
            }

        } catch (Exception e) {

            Log.e(TAG,
                    "News-Abfrage fehlgeschlagen", e);

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readResponse(InputStream input)
            throws Exception {

        try (InputStream in = input;
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            byte[] buffer = new byte[8192];

            int total = 0;
            int length;

            while ((length = in.read(buffer)) != -1) {

                total += length;

                if (total > MAX_FEED_SIZE) {
                    throw new Exception(
                            "Feed überschreitet maximale Größe"
                    );
                }

                output.write(buffer, 0, length);
            }

            return output.toString("UTF-8");
        }
    }

    private static boolean isValidUrl(String url) {

        try {

            Uri uri = Uri.parse(url);

            String host = uri.getHost();

            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (
                        host.equalsIgnoreCase("baedle.com")
                        || host.toLowerCase().endsWith(".baedle.com")
                    );

        } catch (Exception e) {

            return false;
        }
    }
}
