package com.zhanci.app.model;

import java.util.List;

public final class ExamSentencePassage {
    public final String id;
    public final int year;
    public final int textNum;
    public final String topic;
    public final String difficulty;
    public final List<ExamSentence> sentences;

    public ExamSentencePassage(String id, int year, int textNum, String topic,
                               String difficulty, List<ExamSentence> sentences) {
        this.id = id;
        this.year = year;
        this.textNum = textNum;
        this.topic = topic;
        this.difficulty = difficulty;
        this.sentences = sentences;
    }
}
