package de.quacki.news;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NewsChecker {

    private static final String FEED_URL =
            "https://baedle.com/neuigkeiten/index.json";

    private static final String PREFS = "news_state";

    public static void check(Context context) {

        HttpURLConnection connection = null;

        try {
            SharedPreferences prefs =
                    context.getSharedPreferences(
                            PREFS, Context.MODE_PRIVATE
                    );

            URL url = new URL(FEED_URL);

            connection =
                    (HttpURLConnection) url.openConnection();

            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setRequestMethod("GET");
            connection.setRequestProperty(
                    "User-Agent", "BaedleNews/1.0"
            );

            String etag = prefs.getString("etag", null);

            if (etag != null) {
                connection.setRequestProperty(
                        "If-None-Match", etag
                );
            }

            long modified = prefs.getLong(
                    "last_modified", 0
            );

            if (modified > 0) {
                connection.setIfModifiedSince(modified);
            }

            int response = connection.getResponseCode();

            if (response == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return;
            }

            if (response != HttpURLConnection.HTTP_OK) {
                return;
            }

            StringBuilder json = new StringBuilder();

            try (BufferedReader reader =
                    new BufferedReader(
                            new InputStreamReader(
                                    connection.getInputStream(),
                                    StandardCharsets.UTF_8
                            ))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    json.append(line);
                }
            }

            JSONObject root = new JSONObject(json.toString());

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

                JSONObject item = items.getJSONObject(i);

                String id = item.optString("id");
                String title = item.optString("title");
                String summary = item.optString("summary");
                String articleUrl = item.optString("url");

                if (id.isEmpty() || articleUrl.isEmpty()) {
                    continue;
                }

                if (initialized && !known.contains(id)) {

                    newItems.add(new NewsItem(
                            id,
                            title,
                            summary,
                            articleUrl
                    ));
                }

                updated.add(id);
            }

            SharedPreferences.Editor editor =
                    prefs.edit();

            editor.putStringSet("known_ids", updated);
            editor.putBoolean("initialized", true);

            String newEtag = connection.getHeaderField("ETag");

            if (newEtag != null) {
                editor.putString("etag", newEtag);
            }

            long newModified =
                    connection.getLastModified();

            if (newModified > 0) {
                editor.putLong("last_modified", newModified);
            }

            editor.apply();

            if (!newItems.isEmpty()) {
                NotificationHelper.showNewArticles(
                        context, newItems
                );
            }

        } catch (Exception e) {

            android.util.Log.e(
                    "BaedleNews",
                    "News-Abfrage fehlgeschlagen",
                    e
            );

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
