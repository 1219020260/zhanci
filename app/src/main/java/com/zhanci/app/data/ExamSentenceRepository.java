package com.zhanci.app.data;

import android.content.Context;
import android.util.Log;

import com.zhanci.app.model.ExamSentence;
import com.zhanci.app.model.ExamSentencePassage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** 考研英语二逐句翻译题库。 */
public final class ExamSentenceRepository {

    private static final String TAG = "ExamSentenceRepo";

    private ExamSentenceRepository() {
    }

    public static List<ExamSentencePassage> load(Context context) {
        List<ExamSentencePassage> out = new ArrayList<>();
        try {
            InputStream is = context.getAssets().open("exam_sentences.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int read;
            while ((read = is.read(buf)) > 0) {
                bos.write(buf, 0, read);
            }
            is.close();
            JSONObject root = new JSONObject(bos.toString("UTF-8"));
            JSONArray passages = root.optJSONArray("passages");
            if (passages == null) {
                return out;
            }
            for (int i = 0; i < passages.length(); i++) {
                JSONObject p = passages.optJSONObject(i);
                if (p == null) {
                    continue;
                }
                JSONArray array = p.optJSONArray("sentences");
                if (array == null || array.length() == 0) {
                    continue;
                }
                List<ExamSentence> sentences = new ArrayList<>();
                for (int j = 0; j < array.length(); j++) {
                    JSONObject item = array.optJSONObject(j);
                    if (item == null) {
                        continue;
                    }
                    String en = item.optString("en", "").trim();
                    String correct = item.optString("correct", "").trim();
                    JSONArray ds = item.optJSONArray("distractors");
                    List<String> distractors = new ArrayList<>();
                    if (ds != null) {
                        for (int k = 0; k < ds.length(); k++) {
                            String d = ds.optString(k, "").trim();
                            if (!d.isEmpty() && !d.equals(correct)) {
                                distractors.add(d);
                            }
                        }
                    }
                    if (!en.isEmpty() && !correct.isEmpty() && distractors.size() >= 3) {
                        sentences.add(new ExamSentence(en, correct, distractors.subList(0, 3)));
                    }
                }
                if (!sentences.isEmpty()) {
                    out.add(new ExamSentencePassage(p.optString("id", "ky2-" + i),
                            p.optInt("year", 0), p.optInt("textNum", 0),
                            p.optString("topic", ""), p.optString("difficulty", ""),
                            sentences));
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "load sentences failed", e);
        }
        return out;
    }
}
