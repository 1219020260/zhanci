package com.zhanci.app.data;

import android.content.Context;
import android.util.Log;

import com.zhanci.app.model.TranslationItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class TranslationRepository {

    private static final String TAG = "TranslationRepository";

    private TranslationRepository() {
    }

    public static List<TranslationItem> load(Context context) {
        List<TranslationItem> items = new ArrayList<>();
        try {
            InputStream is = context.getAssets().open("translation.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int read;
            while ((read = is.read(buf)) > 0) {
                bos.write(buf, 0, read);
            }
            is.close();
            JSONObject root = new JSONObject(bos.toString("UTF-8"));
            JSONArray array = root.optJSONArray("items");
            if (array == null) {
                array = root.optJSONArray("questions");
            }
            if (array == null) {
                return items;
            }
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                String sentence = o.optString("sentence", "").trim();
                String answer = o.optString("answer", "").trim();
                String explanation = o.optString("explanation", "").trim();
                JSONArray optionsArray = o.optJSONArray("options");
                if (sentence.isEmpty() || answer.isEmpty() || optionsArray == null) {
                    continue;
                }
                List<String> options = new ArrayList<>();
                for (int j = 0; j < optionsArray.length(); j++) {
                    String option = optionsArray.optString(j, "").trim();
                    if (!option.isEmpty()) {
                        options.add(option);
                    }
                }
                if (options.size() < 2 || !options.contains(answer)) {
                    continue;
                }
                List<String> tags = new ArrayList<>();
                JSONArray tagsArray = o.optJSONArray("tags");
                if (tagsArray != null) {
                    for (int j = 0; j < tagsArray.length(); j++) {
                        String tag = tagsArray.optString(j, "").trim();
                        if (!tag.isEmpty()) {
                            tags.add(tag);
                        }
                    }
                }
                items.add(new TranslationItem(o.optString("id", "tr" + i), sentence,
                        answer, explanation, options, tags));
            }
        } catch (Exception e) {
            Log.e(TAG, "load translation failed", e);
        }
        return items;
    }
}
