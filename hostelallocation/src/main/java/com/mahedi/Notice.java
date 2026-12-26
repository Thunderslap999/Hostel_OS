package com.mahedi;

public class Notice {
    private final int id;
    private final String title;
    private final String tag;
    private final String message;
    private final String postDate;

    public Notice(int id, String title, String tag, String message, String postDate) {
        this.id = id;
        this.title = title;
        this.tag = tag;
        this.message = message;
        this.postDate = postDate;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getTag() { return tag; }
    public String getMessage() { return message; }
    public String getPostDate() { return postDate; }
}
