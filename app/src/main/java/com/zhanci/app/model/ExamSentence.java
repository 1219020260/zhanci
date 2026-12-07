package com.zhanci.app.model;

import java.util.List;

public final class ExamSentence {
    public final String en;
    public final String correct;
    public final List<String> distractors;

    public ExamSentence(String en, String correct, List<String> distractors) {
        this.en = en;
        this.correct = correct;
        this.distractors = distractors;
    }
}
