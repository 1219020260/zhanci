package com.zhanci.app.data;

import com.zhanci.app.model.WordState;

public final class Srs {

    /** 艾宾浩斯复习间隔（分钟）：5 分钟 / 30 分钟 / 12 小时 / 1、2、4、7、15、30、60 天。 */
    public static final int MAX_LEVEL = 10;
    private static final long[] INTERVALS_MIN = {
            0L, 5L, 30L, 720L, 1440L, 2880L, 5760L, 10080L, 21600L, 43200L, 86400L
    };

    private Srs() {
    }

    public static int nextLevel(int level, boolean correct) {
        if (correct) {
            return Math.min(MAX_LEVEL, level + 1);
        }
        return Math.max(0, level - 1);
    }

    public static long intervalMinutes(int level) {
        if (level < 1) {
            level = 1;
        }
        if (level > MAX_LEVEL) {
            level = MAX_LEVEL;
        }
        return INTERVALS_MIN[level];
    }

    /** 兼容旧 UI：把艾宾浩斯分钟间隔换算成天数（向上取整）。 */
    public static int intervalOf(int level) {
        long minutes = intervalMinutes(level);
        return (int) Math.max(1L, (minutes + 1439L) / 1440L);
    }

    /**
     * 端侧自适应：根据历史正确率调整基础间隔（简化贝叶斯知识追踪）。
     * 不联网、不依赖任何模型文件，随答题实时更新。
     */
    /** 按艾宾浩斯固定节点计算下次复习的毫秒时间戳。 */
    public static long nextDueAt(long now, int level) {
        return now + intervalMinutes(level) * 60_000L;
    }


    /**
     * 0-100 的记忆强度：答对率 + SRS 等级，本地计算。
     */
    public static int memoryStrength(WordState state) {
        if (state == null || state.seen <= 0) {
            return 0;
        }
        double mastery = (state.correct + 1.0) / (state.correct + state.wrong + 2.0);
        double levelFactor = Math.min(1.0, state.level / (double) MAX_LEVEL);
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