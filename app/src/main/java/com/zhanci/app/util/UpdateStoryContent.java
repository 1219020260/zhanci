package com.zhanci.app.util;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/** 读取 assets/update_story.txt 中的版本、更新日志与小故事。 */
public final class UpdateStoryContent {

    public String version = "";
    public String title = "本次更新";
    public String log = "";
    public String story = "";

    private static String clean(String value) {
        return value.replaceAll("(?m)^#{1,6}\\s*", "")
                .replace("**", "").replace("`", "").trim();
    }

    public static UpdateStoryContent load(Context context) {
        UpdateStoryContent content = new UpdateStoryContent();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    context.getAssets().open("update_story.txt"), "UTF-8"));
            String line;
            StringBuilder log = new StringBuilder();
            StringBuilder story = new StringBuilder();
            boolean inLog = false;
            boolean inStory = false;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("version=")) {
                    content.version = line.substring("version=".length()).trim();
                    inLog = false;
                    inStory = false;
                } else if (line.startsWith("title=")) {
                    content.title = line.substring("title=".length()).trim();
                } else if (line.startsWith("log=")) {
                    inLog = true;
                    inStory = false;
                    log.append(line.substring("log=".length()));
                } else if (line.startsWith("story=")) {
                    inStory = true;
                    inLog = false;
                    story.append(line.substring("story=".length()));
                } else if (inLog) {
                    log.append('\n').append(line);
                } else if (inStory) {
                    story.append('\n').append(line);
                }
            }
            reader.close();
            content.log = clean(log.toString());
            content.story = clean(story.toString());
        } catch (Throwable ignored) {
        }
        return content;
    }
}
