package com.zhanci.app.model;

import java.util.List;

public final class ExamPassage {
    public final String id;
    public final int year;
    public final int textNum;
    public final String topic;
    public final String difficulty;
    public final String content;
    public final List<ExamQuestion> questions;

    public ExamPassage(String id, int year, int textNum, String topic,
                       String difficulty, String content, List<ExamQuestion> questions) {
        this.id = id;
        this.year = year;
        this.textNum = textNum;
        this.topic = topic;
        this.difficulty = difficulty;
        this.content = content;
        this.questions = questions;
    }
}
