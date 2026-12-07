package com.zhanci.app.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Deck {

    public String id = "notes";
    public String name = "考研阅读手记";
    public String subtitle = "来自你的手写笔记";
    public String emoji = "📒";
    public String note = "";
    public final List<Word> words = new ArrayList<>();
    public final Map<String, Word> byTerm = new HashMap<>();
    public final Map<Integer, List<Word>> byPage = new LinkedHashMap<>();

    public void index() {
        byTerm.clear();
        byPage.clear();
        List<Word> cleaned = new ArrayList<>();
        for (Word w : words) {
            if (w == null || w.term.isEmpty()) {
                continue;
            }
            if (byTerm.containsKey(w.term)) {
                continue;
            }
            cleaned.add(w);
            byTerm.put(w.term, w);
            List<Word> pageWords = byPage.get(w.page);
            if (pageWords == null) {
                pageWords = new ArrayList<>();
                byPage.put(w.page, pageWords);
            }
            pageWords.add(w);
        }
        words.clear();
        words.addAll(cleaned);
    }

    public List<Word> pageWords(int page) {
        List<Word> list = byPage.get(page);
        return list == null ? Collections.<Word>emptyList() : list;
    }

    public int pageCount() {
        return byPage.size();
    }
}
