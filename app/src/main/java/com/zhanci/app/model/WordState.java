package com.zhanci.app.model;

import org.json.JSONException;
import org.json.JSONObject;

public class WordState {

    public int level;
    public int due;
    public long dueAt;
    public int seen;
    public int correct;
    public int wrong;
    public long last;

    public boolean isMastered() {
        return level >= 8;
    }

    public boolean isDue(long now, int today) {
        if (dueAt > 0L) {
            return dueAt <= now;
        }
        return due <= today;
    }

    public boolean isLearned() {
        return seen > 0;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("l", level);
            o.put("d", due);
            o.put("a", dueAt);
            o.put("s", seen);
            o.put("c", correct);
            o.put("w", wrong);
            o.put("t", last);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static WordState fromJson(JSONObject o) {
        WordState s = new WordState();
        s.level = o.optInt("l", 0);
        s.due = o.optInt("d", 0);
        s.dueAt = o.optLong("a", 0L);
        s.seen = o.optInt("s", 0);
        s.correct = o.optInt("c", 0);
        s.wrong = o.optInt("w", 0);
        s.last = o.optLong("t", 0);
        return s;
    }
}
