package com.zhanci.app.data;

import com.zhanci.app.model.WordState;

public final class Srs {

    /** level 1..6 对应的间隔天数 */
    public static final int[] INTERVALS = {0, 1, 2, 4, 7, 15, 30};

    private Srs() {
    }

    public static int nextLevel(int level, boolean correct) {
        if (correct) {
            return Math.min(6, level + 1);
        }
        return Math.max(0, level - 1);
    }

    public static int intervalOf(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 6) {
            level = 6;
        }
        return INTERVALS[level];
    }

    /**
     * 端侧自适应：根据历史正确率调整基础间隔（简化贝叶斯知识追踪）。
     * 不联网、不依赖任何模型文件，随答题实时更新。
     */
    public static int adaptiveInterval(WordState state, int level) {
        int base = intervalOf(level);
        int total = state.correct + state.wrong;
        if (total <= 0) {
            return base;
        }
        double mastery = (state.correct + 1.0) / (total + 2.0);
        double factor = 0.65 + 0.70 * mastery;
        return Math.max(1, (int) Math.round(base * factor));
    }

    /**
     * 0-100 的记忆强度：答对率 + SRS 等级，本地计算。
     */
    public static int memoryStrength(WordState state) {
        if (state == null || state.seen <= 0) {
            return 0;
        }
        double mastery = (state.correct + 1.0) / (state.correct + state.wrong + 2.0);
        double levelFactor = Math.min(1.0, state.level / 6.0);
        double value = 100.0 * (0.62 * mastery + 0.38 * levelFactor);
        return (int) Math.max(1, Math.min(100, Math.round(value)));
    }

    public static String describeDue(int dueDay, int today) {
        int diff = dueDay - today;
        if (diff <= 0) {
            return "今天";
        }
        if (diff == 1) {
            return "明天";
        }
        return diff + " 天后";
    }
}