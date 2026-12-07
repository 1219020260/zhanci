package com.zhanci.app.model;

import java.util.List;

public final class ExamQuestion {
    public final int num;
    public final String stem;
    public final List<String> options;
    public final String answer;

    public ExamQuestion(int num, String stem, List<String> options, String answer) {
        this.num = num;
        this.stem = stem;
        this.options = options;
        this.answer = answer;
    }
}
