package com.zhanci.app.model;

import org.json.JSONObject;

public class Word {

    public String term = "";
    public String pos = "";
    public String phonetic = "";
    public String meaning = "";
    public String note = "";
    public String example = "";
    public String exampleZh = "";
    public String emoji = "";
    public String kind = "word";
    public int page;

    public Word() {
    }

    public Word(String term, String pos, String phonetic, String meaning,
                String example, String exampleZh, String emoji, int page, String kind) {
        this.term = term;
        this.pos = pos;
        this.phonetic = phonetic;
        this.meaning = meaning;
        this.example = example;
        this.exampleZh = exampleZh;
        this.emoji = emoji;
        this.page = page;
        this.kind = kind;
    }

    public boolean isPhrase() {
        return "phrase".equals(kind) || term.indexOf(' ') > 0;
    }

    /** 只有规则拼写的单个英文单词才进入拼写模式 */
    public boolean isSpellable() {
        if (isPhrase()) {
            return false;
        }
        if (term.length() < 2 || term.length() > 16) {
            return false;
        }
        return term.matches("[A-Za-z]{2,16}");
    }

    public String emojiOr(String fallback) {
        return emoji == null || emoji.isEmpty() ? fallback : emoji;
    }

    public static Word fromJson(JSONObject o) {
        Word w = new Word();
        w.term = o.optString("term", "").trim();
        w.pos = o.optString("pos", "");
        w.phonetic = o.optString("phonetic", "");
        w.meaning = o.optString("meaning", "");
        w.note = o.optString("note", "");
        w.example = o.optString("example", "");
        w.exampleZh = o.optString("exampleZh", "");
        w.emoji = o.optString("emoji", "");
        w.kind = o.optString("kind", "word");
        w.page = o.optInt("page", 0);
        return w;
    }
}
