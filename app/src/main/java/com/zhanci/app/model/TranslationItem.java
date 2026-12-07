package com.zhanci.app.model;

import java.util.List;

public final class TranslationItem {
    public final String id;
    public final String sentence;
    public final String answer;
    public final String explanation;
    public final List<String> options;
    public final List<String> tags;

    public TranslationItem(String id, String sentence, String answer, String explanation,
                           List<String> options, List<String> tags) {
        this.id = id;
        this.sentence = sentence;
        this.answer = answer;
        this.explanation = explanation;
        this.options = options;
        this.tags = tags;
    }
}
