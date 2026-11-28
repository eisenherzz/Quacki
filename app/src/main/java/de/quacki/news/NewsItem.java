package de.quacki.news;

public class NewsItem {

    public final String id;
    public final String title;
    public final String summary;
    public final String url;

    public NewsItem(
            String id,
            String title,
            String summary,
            String url) {

        this.id = id;
        this.title = title;
        this.summary = summary;
        this.url = url;
    }
}
