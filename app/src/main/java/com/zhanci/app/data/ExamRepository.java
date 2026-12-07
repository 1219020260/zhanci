package com.zhanci.app.data;

import android.content.Context;
import android.util.Log;

import com.zhanci.app.model.ExamPassage;
import com.zhanci.app.model.ExamQuestion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class ExamRepository {

    private static final String TAG = "ExamRepository";

    private ExamRepository() {
    }

    public static List<ExamPassage> load(Context context) {
        List<ExamPassage> out = new ArrayList<>();
        try {
            InputStream is = context.getAssets().open("exam2.json");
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
                String content = p.optString("content", "").trim();
                JSONArray qs = p.optJSONArray("questions");
                if (content.isEmpty() || qs == null || qs.length() == 0) {
                    continue;
                }
                List<ExamQuestion> questions = new ArrayList<>();
                for (int j = 0; j < qs.length(); j++) {
                    JSONObject q = qs.optJSONObject(j);
                    if (q == null) {
                        continue;
                    }
                    JSONArray os = q.optJSONArray("options");
                    List<String> options = new ArrayList<>();
                    if (os != null) {
                        for (int k = 0; k < os.length(); k++) {
                            String option = os.optString(k, "").trim();
                            if (!option.isEmpty()) {
                                options.add(option);
                            }
                        }
                    }
                    if (options.size() < 2) {
                        continue;
                    }
                    questions.add(new ExamQuestion(q.optInt("num", 0),
                            q.optString("stem", "").trim(), options,
                            q.optString("answer", "").trim()));
                }
                out.add(new ExamPassage(p.optString("id", "ky2-" + i),
                        p.optInt("year", 0), p.optInt("textNum", 0),
                        p.optString("topic", ""), p.optString("difficulty", ""),
                        content, questions));
            }
        } catch (Exception e) {
            Log.e(TAG, "load exam failed", e);
        }
        return out;
    }
}
