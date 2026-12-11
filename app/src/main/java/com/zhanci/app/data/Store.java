package com.zhanci.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.model.WordState;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

public class Store {

    public static final int MAX_LEVEL = Srs.MAX_LEVEL;
    private static final String PREFS = "zhanci";
    private static final String KEY_BOOKMARKS = "bookmarks";
    private static final String KEY_BOOKMARKS_ORDER = "bookmarks_order";
    private static final String KEY_WRONG_TERMS = "wrong_terms";
    private static final String KEY_WRONG_ORDER = "wrong_terms_order";
    private static final String KEY_WRONG_TIMES = "wrong_times";

    public static class DayStat {
        public int newWords;
        public int reviews;
        public int correct;
        public int total;
        public int seconds;

        public int answered() {
            return total;
        }
    }

    private final SharedPreferences sp;
    private final Map<String, WordState> states = new HashMap<>();
    private final Map<String, DayStat> days = new TreeMap<>();
    /** 生词本：按收藏先后保序，key 为 Word.term 原串（大小写敏感）。 */
    private final Set<String> bookmarks = new LinkedHashSet<>();
    /** 错题本：按答错先后保序，key 为 Word.term 原串。 */
    private final Set<String> wrongTerms = new LinkedHashSet<>();
    /** 错题最近一次答错时间（毫秒），与 wrongTerms 同步维护。 */
    private final Map<String, Long> wrongTimes = new LinkedHashMap<>();

    private int goal = 20;
    private String noticeVersion = "";
    private String nickname = "词芽园丁";
    private boolean autoSpeak = true;
    private boolean onlineSpeak = false;
    private boolean haptic = true;
    private boolean answerSound = true;
    private boolean onboarded = false;
    private boolean consent = false;
    private boolean guest = false;
    private long consentAt = 0L;
    private String selectedDeck = "notes";
    private int streak = 0;
    private int bestStreak = 0;
    private int lastGoalDay = 0;
    private boolean reminderEnabled = false;
    private int reminderHour = 20;
    private int reminderMinute = 0;

    public Store(Context context) {
        sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        load();
    }

    private void load() {
        goal = sp.getInt("goal", 20);
        noticeVersion = sp.getString("notice_version", "");
        nickname = sp.getString("nickname", "词芽园丁");
        if ("单词猎人".equals(nickname) || "斩词用户".equals(nickname)) {
            nickname = "词芽园丁";
        }
        autoSpeak = sp.getBoolean("auto_speak", true);
        onlineSpeak = sp.getBoolean("online_speak", false);
        haptic = sp.getBoolean("haptic", true);
        answerSound = sp.getBoolean("answer_sound", true);
        onboarded = sp.getBoolean("onboarded", false);
        consent = sp.getBoolean("consent", false);
        guest = sp.getBoolean("guest", false);
        consentAt = sp.getLong("consent_at", 0L);
        selectedDeck = sp.getString("deck", "notes");
        streak = sp.getInt("streak", 0);
        bestStreak = sp.getInt("best_streak", 0);
        lastGoalDay = sp.getInt("last_goal_day", 0);
        reminderEnabled = sp.getBoolean("reminder_enabled", false);
        reminderHour = sp.getInt("reminder_hour", 20);
        reminderMinute = sp.getInt("reminder_minute", 0);
        try {
            JSONObject st = new JSONObject(sp.getString("states", "{}"));
            Iterator<String> keys = st.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                states.put(key, WordState.fromJson(st.getJSONObject(key)));
            }
        } catch (JSONException ignored) {
        }
        try {
            JSONObject d = new JSONObject(sp.getString("days", "{}"));
            Iterator<String> keys = d.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject o = d.getJSONObject(key);
                DayStat ds = new DayStat();
                ds.newWords = o.optInt("n", 0);
                ds.reviews = o.optInt("r", 0);
                ds.correct = o.optInt("c", 0);
                ds.total = o.optInt("t", 0);
                ds.seconds = o.optInt("s", 0);
                days.put(key, ds);
            }
        } catch (JSONException ignored) {
        }
        loadBookmarks();
        loadWrong();
    }

    private void loadBookmarks() {
        bookmarks.clear();
        Set<String> saved = new HashSet<>();
        try {
            Set<String> stored = sp.getStringSet(KEY_BOOKMARKS, Collections.<String>emptySet());
            if (stored != null) {
                for (String term : stored) {
                    if (term != null && !term.isEmpty()) {
                        saved.add(term);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // 旧版本/损坏数据不影响启动
        }
        try {
            JSONArray order = new JSONArray(sp.getString(KEY_BOOKMARKS_ORDER, "[]"));
            for (int i = 0; i < order.length(); i++) {
                String term = order.optString(i, "");
                if (saved.remove(term)) {
                    bookmarks.add(term);
                }
            }
        } catch (JSONException ignored) {
        } catch (RuntimeException ignored) {
        }
        bookmarks.addAll(saved);
    }

    private void loadWrong() {
        wrongTerms.clear();
        wrongTimes.clear();
        Set<String> saved = new HashSet<>();
        try {
            Set<String> stored = sp.getStringSet(KEY_WRONG_TERMS, Collections.<String>emptySet());
            if (stored != null) {
                for (String term : stored) {
                    if (term != null && !term.isEmpty()) {
                        saved.add(term);
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        // 顺序数组优先（重启后仍保持答错先后）；老数据没有 order 数组时退化为 wrong_times 的 JSON 顺序。
        try {
            JSONArray order = new JSONArray(sp.getString(KEY_WRONG_ORDER, "[]"));
            for (int i = 0; i < order.length(); i++) {
                String term = order.optString(i, "");
                if (saved.remove(term)) {
                    wrongTerms.add(term);
                }
            }
        } catch (JSONException ignored) {
        } catch (RuntimeException ignored) {
        }
        try {
            JSONObject times = new JSONObject(sp.getString(KEY_WRONG_TIMES, "{}"));
            Iterator<String> keys = times.keys();
            while (keys.hasNext()) {
                String term = keys.next();
                wrongTimes.put(term, times.optLong(term, 0L));
                if (saved.remove(term)) {
                    wrongTerms.add(term);
                }
            }
        } catch (JSONException ignored) {
        } catch (RuntimeException ignored) {
        }
        wrongTerms.addAll(saved);
        long now = System.currentTimeMillis();
        for (String term : wrongTerms) {
            if (!wrongTimes.containsKey(term)) {
                wrongTimes.put(term, now);
            }
        }
        wrongTimes.keySet().retainAll(wrongTerms);
    }

    private void saveMeta() {
        if (guest) {
            return;
        }
        sp.edit()
                .putInt("goal", goal)
                .putString("notice_version", noticeVersion)
                .putString("nickname", nickname)
                .putBoolean("auto_speak", autoSpeak)
                .putBoolean("online_speak", onlineSpeak)
                .putBoolean("haptic", haptic)
                .putBoolean("answer_sound", answerSound)
                .putBoolean("onboarded", onboarded)
                .putBoolean("consent", consent)
                .putLong("consent_at", consentAt)
                .putString("deck", selectedDeck)
                .putInt("streak", streak)
                .putInt("best_streak", bestStreak)
                .putInt("last_goal_day", lastGoalDay)
                .putBoolean("reminder_enabled", reminderEnabled)
                .putInt("reminder_hour", reminderHour)
                .putInt("reminder_minute", reminderMinute)
                .apply();
    }

    private void saveStates() {
        if (guest) {
            return;
        }
        JSONObject o = new JSONObject();
        for (Map.Entry<String, WordState> e : states.entrySet()) {
            try {
                o.put(e.getKey(), e.getValue().toJson());
            } catch (JSONException ignored) {
            }
        }
        sp.edit().putString("states", o.toString()).apply();
    }

    private void saveDays() {
        if (guest) {
            return;
        }
        JSONObject o = new JSONObject();
        for (Map.Entry<String, DayStat> e : days.entrySet()) {
            JSONObject d = new JSONObject();
            DayStat ds = e.getValue();
            try {
                d.put("n", ds.newWords);
                d.put("r", ds.reviews);
                d.put("c", ds.correct);
                d.put("t", ds.total);
                d.put("s", ds.seconds);
            } catch (JSONException ignored) {
            }
            try {
                o.put(e.getKey(), d);
            } catch (JSONException ignored) {
            }
        }
        sp.edit().putString("days", o.toString()).apply();
    }

    /** 生词本持久化：StringSet + 顺序数组（SharedPreferences 的 StringSet 不保证迭代顺序）。 */
    private void saveBookmarks() {
        if (guest) {
            return;
        }
        JSONArray order = new JSONArray();
        for (String term : bookmarks) {
            order.put(term);
        }
        sp.edit()
                .putStringSet(KEY_BOOKMARKS, new HashSet<>(bookmarks))
                .putString(KEY_BOOKMARKS_ORDER, order.toString())
                .apply();
    }

    /** 错题本持久化：StringSet + 顺序数组 + term→最近答错时间 JSON。 */
    private void saveWrong() {
        if (guest) {
            return;
        }
        JSONObject times = new JSONObject();
        JSONArray order = new JSONArray();
        try {
            for (String term : wrongTerms) {
                order.put(term);
                Long time = wrongTimes.get(term);
                times.put(term, time == null ? System.currentTimeMillis() : time.longValue());
            }
        } catch (JSONException ignored) {
        }
        sp.edit()
                .putStringSet(KEY_WRONG_TERMS, new HashSet<>(wrongTerms))
                .putString(KEY_WRONG_ORDER, order.toString())
                .putString(KEY_WRONG_TIMES, times.toString())
                .apply();
    }

    public int goal() {
        return goal;
    }

    /** 供系统内存查杀前快速落盘（只写本机）。 */
    public void flush() {
        saveMeta();
        saveStates();
        saveDays();
        saveBookmarks();
        saveWrong();
    }

    public String noticeVersion() {
        return noticeVersion;
    }

    public void setNoticeVersion(String version) {
        noticeVersion = version == null ? "" : version;
        // 即使访客模式也记录已读的更新提示版本，避免每次冷启动重复弹窗；其他学习数据仍不落盘。
        sp.edit().putString("notice_version", noticeVersion).apply();
        saveMeta();
    }

    public void setGoal(int value) {
        goal = Math.max(1, value);
        saveMeta();
    }

    public String nickname() {
        return nickname;
    }

    public void setNickname(String name) {
        if (name != null && !name.trim().isEmpty()) {
            nickname = name.trim();
            saveMeta();
        }
    }

    public boolean autoSpeak() {
        return autoSpeak;
    }

    public void setAutoSpeak(boolean value) {
        autoSpeak = value;
        saveMeta();
    }

    public boolean onlineSpeak() {
        return onlineSpeak;
    }

    public void setOnlineSpeak(boolean value) {
        onlineSpeak = value;
        saveMeta();
    }

    public boolean haptic() {
        return haptic;
    }

    public boolean answerSound() {
        return answerSound;
    }

    public void setAnswerSound(boolean value) {
        answerSound = value;
        saveMeta();
    }

    public void setHaptic(boolean value) {
        haptic = value;
        saveMeta();
    }

    public boolean onboarded() {
        return onboarded;
    }

    public boolean consentGiven() {
        return consent;
    }

    public boolean isGuest() {
        return guest;
    }

    /** 拒绝隐私政策后的只读体验模式：可学习，但不写入任何学习记录 */
    public void startGuestMode() {
        guest = true;
        onboarded = true;
        consent = false;
        sp.edit().putBoolean("guest", true).putBoolean("onboarded", true)
                .putBoolean("consent", false).apply();
    }

    /** 在访客模式下同意隐私政策：开启本地记录保存 */
    public void acceptPrivacy() {
        guest = false;
        consent = true;
        onboarded = true;
        consentAt = System.currentTimeMillis();
        saveMeta();
        saveStates();
        saveDays();
        saveBookmarks();
        saveWrong();
    }

    public void completeOnboarding(int goal, boolean agreed) {
        this.goal = goal;
        this.onboarded = true;
        this.consent = agreed;
        this.guest = false;
        this.consentAt = System.currentTimeMillis();
        saveMeta();
    }

    public String selectedDeck() {
        return selectedDeck;
    }

    public void setSelectedDeck(String id) {
        selectedDeck = id;
        saveMeta();
    }

    public boolean reminderEnabled() {
        return reminderEnabled;
    }

    public void setReminderEnabled(boolean enabled) {
        reminderEnabled = enabled;
        saveMeta();
    }

    public int reminderHour() {
        return reminderHour;
    }

    public int reminderMinute() {
        return reminderMinute;
    }

    public void setReminderTime(int hour, int minute) {
        reminderHour = Math.max(0, Math.min(23, hour));
        reminderMinute = Math.max(0, Math.min(59, minute));
        saveMeta();
    }

    public int currentStreak() {
        int t = today();
        if (lastGoalDay == t || lastGoalDay == t - 1) {
            return streak;
        }
        return 0;
    }

    public int bestStreak() {
        return Math.max(bestStreak, currentStreak());
    }

    public WordState state(String term) {
        return states.get(term);
    }

    public boolean isLearned(String term) {
        WordState s = states.get(term);
        return s != null && s.isLearned();
    }

    public int learnedCount(Deck deck) {
        int count = 0;
        for (Word w : deck.words) {
            if (isLearned(w.term)) {
                count++;
            }
        }
        return count;
    }

    public int masteredCount(Deck deck) {
        int count = 0;
        for (Word w : deck.words) {
            WordState s = states.get(w.term);
            if (s != null && s.isMastered()) {
                count++;
            }
        }
        return count;
    }

    public int learningCount(Deck deck) {
        int count = 0;
        for (Word w : deck.words) {
            WordState s = states.get(w.term);
            if (s != null && s.isLearned() && !s.isMastered()) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------
    // 生词本 / 错题本（v1.11）
    // 词条统一使用 Word.term 原串作为 key（大小写敏感，不做小写化），与 states 的 key 规则一致。
    // 返回的集合都是副本；迭代顺序为收藏 / 答错先后（跨进程重启也保持）。
    // ------------------------------------------------------------------

    public boolean isBookmarked(String term) {
        return term != null && bookmarks.contains(term);
    }

    /** 切换生词本；返回 true 表示本次已加入，false 表示本次取消或词条为空。 */
    public boolean toggleBookmark(String term) {
        if (term == null || term.trim().isEmpty()) {
            return false;
        }
        boolean added;
        if (bookmarks.contains(term)) {
            bookmarks.remove(term);
            added = false;
        } else {
            bookmarks.add(term);
            added = true;
        }
        saveBookmarks();
        return added;
    }

    /** 生词本副本，迭代顺序为收藏先后。 */
    public Set<String> bookmarkedTerms() {
        return new LinkedHashSet<>(bookmarks);
    }

    public int bookmarkedCount() {
        return bookmarks.size();
    }

    public void clearBookmarks() {
        if (bookmarks.isEmpty()) {
            return;
        }
        bookmarks.clear();
        saveBookmarks();
    }

    public boolean isWrongWord(String term) {
        return term != null && wrongTerms.contains(term);
    }

    /** 错题本副本，迭代顺序为进入错题本的先后（答对移除后再次答错会排到末尾）。 */
    public Set<String> wrongTerms() {
        return new LinkedHashSet<>(wrongTerms);
    }

    public int wrongCount() {
        return wrongTerms.size();
    }

    /** 最近一次答错时间（毫秒），不在错题本中返回 0。 */
    public long wrongTime(String term) {
        if (term == null) {
            return 0L;
        }
        Long time = wrongTimes.get(term);
        return time == null ? 0L : time.longValue();
    }

    public void removeWrong(String term) {
        if (term == null) {
            return;
        }
        boolean removed = wrongTerms.remove(term);
        boolean removedTime = wrongTimes.remove(term) != null;
        if (removed || removedTime) {
            saveWrong();
        }
    }

    public void clearWrong() {
        if (wrongTerms.isEmpty() && wrongTimes.isEmpty()) {
            return;
        }
        wrongTerms.clear();
        wrongTimes.clear();
        saveWrong();
    }

    public int dueCount(Deck deck) {
        int t = today();
        long now = System.currentTimeMillis();
        int count = 0;
        for (Word w : deck.words) {
            WordState s = states.get(w.term);
            if (s != null && s.isLearned() && s.isDue(now, t)) {
                count++;
            }
        }
        return count;
    }

    public List<Word> dueWords(Deck deck, int limit) {
        int t = today();
        long now = System.currentTimeMillis();
        List<Word> list = new ArrayList<>();
        for (Word w : deck.words) {
            WordState s = states.get(w.term);
            if (s != null && s.isLearned() && s.isDue(now, t)) {
                list.add(w);
            }
        }
        Collections.sort(list, new java.util.Comparator<Word>() {
            @Override
            public int compare(Word a, Word b) {
                int sa = Srs.memoryStrength(states.get(a.term));
                int sb = Srs.memoryStrength(states.get(b.term));
                if (sa != sb) {
                    return sa - sb;
                }
                return a.term.compareTo(b.term);
            }
        });
        if (limit > 0 && list.size() > limit) {
            return new ArrayList<>(list.subList(0, limit));
        }
        return list;
    }

    public List<Word> newWordsForToday(Deck deck, int limit) {
        int quota = Math.max(0, goal - todayStat().newWords);
        if (limit > 0) {
            quota = Math.min(quota, limit);
        }
        List<Word> list = new ArrayList<>();
        for (Word w : deck.words) {
            if (!isLearned(w.term)) {
                list.add(w);
            }
        }
        Collections.shuffle(list, new Random(today() * 1000003L + goal));
        if (quota <= 0 || list.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(list.subList(0, Math.min(quota, list.size())));
    }

    public List<Word> learnedWords(Deck deck) {
        List<Word> list = new ArrayList<>();
        for (Word w : deck.words) {
            if (isLearned(w.term)) {
                list.add(w);
            }
        }
        return list;
    }

    public List<Word> practiceWords(Deck deck, int count, boolean spellOnly) {
        List<Word> pool = new ArrayList<>();
        for (Word w : learnedWords(deck)) {
            if (!spellOnly || w.isSpellable()) {
                pool.add(w);
            }
        }
        Collections.shuffle(pool, new Random(System.nanoTime()));
        if (pool.size() > count) {
            return new ArrayList<>(pool.subList(0, count));
        }
        return pool;
    }

    public DayStat todayStat() {
        String key = todayKey();
        DayStat ds = days.get(key);
        if (ds == null) {
            ds = new DayStat();
            days.put(key, ds);
        }
        return ds;
    }

    private DayStat statOf(String key) {
        DayStat ds = days.get(key);
        return ds == null ? new DayStat() : ds;
    }

    public int learnedToday() {
        return todayStat().newWords;
    }

    public int reviewedToday() {
        return todayStat().reviews;
    }

    public int answeredToday() {
        return todayStat().total;
    }

    public int correctToday() {
        return todayStat().correct;
    }

    public int dueTodayCount(Deck deck) {
        return dueCount(deck);
    }

    public int studyDayCount() {
        int n = 0;
        for (DayStat ds : days.values()) {
            if (ds.total > 0) {
                n++;
            }
        }
        return n;
    }

    public int totalLearned() {
        int n = 0;
        for (WordState s : states.values()) {
            if (s.isLearned()) {
                n++;
            }
        }
        return n;
    }

    public int totalMastered() {
        int n = 0;
        for (WordState s : states.values()) {
            if (s.isMastered()) {
                n++;
            }
        }
        return n;
    }

    public int totalAnswers() {
        int n = 0;
        for (WordState s : states.values()) {
            n += s.correct + s.wrong;
        }
        return n;
    }

    public int totalCorrect() {
        int n = 0;
        for (WordState s : states.values()) {
            n += s.correct;
        }
        return n;
    }

    public int weakCount(Deck deck) {
        int count = 0;
        for (Word w : deck.words) {
            WordState s = states.get(w.term);
            if (s != null && s.isLearned() && Srs.memoryStrength(s) < 50) {
                count++;
            }
        }
        return count;
    }

    public int averageMemoryStrength(Deck deck) {
        int sum = 0;
        int count = 0;
        for (Word w : deck.words) {
            WordState s = states.get(w.term);
            if (s != null && s.isLearned()) {
                sum += Srs.memoryStrength(s);
                count++;
            }
        }
        return count == 0 ? 0 : Math.round(sum / (float) count);
    }

    public int accuracyPercent() {
        int total = totalAnswers();
        if (total == 0) {
            return 0;
        }
        return Math.round(totalCorrect() * 100f / total);
    }

    public int todayGoalPercent() {
        if (goal <= 0) {
            return 0;
        }
        return Math.min(100, Math.round(learnedToday() * 100f / goal));
    }

    /** 最近 n 天的答题数，按时间从旧到新 */
    public int[] recentCounts(int n) {
        int[] out = new int[n];
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        for (int i = n - 1; i >= 0; i--) {
            String key = fmt.format(c.getTime());
            out[i] = statOf(key).total;
            c.add(Calendar.DAY_OF_YEAR, -1);
        }
        return out;
    }

    public int[] recentNewCounts(int n) {
        int[] out = new int[n];
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        for (int i = n - 1; i >= 0; i--) {
            String key = fmt.format(c.getTime());
            out[i] = statOf(key).newWords;
            c.add(Calendar.DAY_OF_YEAR, -1);
        }
        return out;
    }

    public void recordAnswer(Word word, boolean correct) {
        WordState st = states.get(word.term);
        if (st == null) {
            st = new WordState();
            states.put(word.term, st);
        }
        int t = today();
        boolean wrongBookChanged = false;
        if (correct) {
            st.correct++;
            st.level = Srs.nextLevel(st.level, true);
            if (st.level < 1) {
                st.level = 1;
            }
            long now = System.currentTimeMillis();
            st.dueAt = Srs.nextDueAt(now, st.level);
            st.due = t + Srs.intervalOf(st.level) - 1;
            // 答对即视为已纠正：移出错题本
            boolean hadTerm = wrongTerms.remove(word.term);
            boolean hadTime = wrongTimes.remove(word.term) != null;
            if (hadTerm || hadTime) {
                wrongBookChanged = true;
            }
        } else {
            st.wrong++;
            st.level = 1;
            long now = System.currentTimeMillis();
            st.dueAt = now + Srs.intervalMinutes(1) * 60_000L;
            st.due = t;
            // 答错：加入错题本并记录最近错误时间
            wrongTerms.add(word.term);
            wrongTimes.put(word.term, System.currentTimeMillis());
            wrongBookChanged = true;
        }
        st.seen++;
        st.last = System.currentTimeMillis();
        DayStat ds = todayStat();
        ds.total++;
        if (correct) {
            ds.correct++;
        }
        saveStates();
        saveDays();
        if (wrongBookChanged) {
            saveWrong();
        }
    }

    public void countNewWord() {
        todayStat().newWords++;
        saveDays();
        checkStreak();
    }

    public void countReview() {
        todayStat().reviews++;
        saveDays();
    }

    public void addStudySeconds(int seconds) {
        if (seconds <= 0) {
            return;
        }
        todayStat().seconds += seconds;
        saveDays();
    }

    private void checkStreak() {
        int t = today();
        if (todayStat().newWords >= goal && lastGoalDay != t) {
            if (lastGoalDay == t - 1) {
                streak++;
            } else {
                streak = 1;
            }
            lastGoalDay = t;
            bestStreak = Math.max(bestStreak, streak);
            saveMeta();
        }
    }

    /**
     * 导出学习数据为 JSON，用于换机、重装或切换签名前的备份。
     */
    public String exportBackup() {
        try {
            JSONObject root = new JSONObject();
            root.put("app", "zhanci");
            root.put("schema", 1);
            root.put("exported_at", System.currentTimeMillis());
            root.put("goal", goal);
            root.put("nickname", nickname);
            root.put("auto_speak", autoSpeak);
            root.put("online_speak", onlineSpeak);
            root.put("haptic", haptic);
            root.put("answer_sound", answerSound);
            root.put("streak", streak);
            root.put("best_streak", bestStreak);
            root.put("last_goal_day", lastGoalDay);
            root.put("reminder_enabled", reminderEnabled);
            root.put("reminder_hour", reminderHour);
            root.put("reminder_minute", reminderMinute);
            JSONArray bm = new JSONArray();
            for (String term : bookmarks) {
                bm.put(term);
            }
            root.put("bookmarks", bm);
            JSONArray wt = new JSONArray();
            for (String term : wrongTerms) {
                wt.put(term);
            }
            root.put("wrong_terms", wt);
            JSONObject wtt = new JSONObject();
            for (Map.Entry<String, Long> e : wrongTimes.entrySet()) {
                wtt.put(e.getKey(), e.getValue());
            }
            root.put("wrong_times", wtt);
            JSONObject st = new JSONObject();
            for (Map.Entry<String, WordState> e : states.entrySet()) {
                st.put(e.getKey(), e.getValue().toJson());
            }
            JSONObject d = new JSONObject();
            for (Map.Entry<String, DayStat> e : days.entrySet()) {
                DayStat ds = e.getValue();
                JSONObject o = new JSONObject();
                o.put("n", ds.newWords);
                o.put("r", ds.reviews);
                o.put("c", ds.correct);
                o.put("t", ds.total);
                o.put("s", ds.seconds);
                d.put(e.getKey(), o);
            }
            try {
                root.put("custom_decks", new JSONArray(sp.getString("custom_decks", "[]")));
            } catch (Throwable ignored) {
                root.put("custom_decks", new JSONArray());
            }
            root.put("states", st);
            root.put("days", d);
            return root.toString(2);
        } catch (JSONException e) {
            return null;
        }
    }

    /**
     * 从备份 JSON 恢复数据；只接受本应用导出的格式，恢复前保留原数据直到校验通过。
     */
    public boolean importBackup(String json) {
        try {
            JSONObject root = new JSONObject(json);
            if (!"zhanci".equals(root.optString("app"))) {
                return false;
            }
            JSONObject st = root.optJSONObject("states");
            JSONObject d = root.optJSONObject("days");
            if (st == null || d == null) {
                return false;
            }
            Map<String, WordState> newStates = new HashMap<>();
            Iterator<String> stKeys = st.keys();
            while (stKeys.hasNext()) {
                String key = stKeys.next();
                newStates.put(key, WordState.fromJson(st.getJSONObject(key)));
            }
            Map<String, DayStat> newDays = new TreeMap<>();
            Iterator<String> dKeys = d.keys();
            while (dKeys.hasNext()) {
                String key = dKeys.next();
                JSONObject o = d.getJSONObject(key);
                DayStat ds = new DayStat();
                ds.newWords = o.optInt("n", 0);
                ds.reviews = o.optInt("r", 0);
                ds.correct = o.optInt("c", 0);
                ds.total = o.optInt("t", 0);
                ds.seconds = o.optInt("s", 0);
                newDays.put(key, ds);
            }
            states.clear();
            states.putAll(newStates);
            days.clear();
            days.putAll(newDays);
            goal = Math.max(1, root.optInt("goal", goal));
            String name = root.optString("nickname", nickname);
            if (!name.trim().isEmpty()) {
                nickname = name.trim();
            }
            autoSpeak = root.optBoolean("auto_speak", autoSpeak);
            onlineSpeak = root.optBoolean("online_speak", onlineSpeak);
            haptic = root.optBoolean("haptic", haptic);
            answerSound = root.optBoolean("answer_sound", answerSound);
            streak = root.optInt("streak", 0);
            bestStreak = root.optInt("best_streak", 0);
            lastGoalDay = root.optInt("last_goal_day", 0);
            reminderEnabled = root.optBoolean("reminder_enabled", false);
            reminderHour = Math.max(0, Math.min(23, root.optInt("reminder_hour", 20)));
            reminderMinute = Math.max(0, Math.min(59, root.optInt("reminder_minute", 0)));
            JSONArray bm = root.optJSONArray("bookmarks");
            if (bm != null) {
                bookmarks.clear();
                for (int i = 0; i < bm.length(); i++) {
                    String term = bm.optString(i, "");
                    if (term != null && !term.trim().isEmpty()) {
                        bookmarks.add(term.trim());
                    }
                }
            }
            JSONArray wt = root.optJSONArray("wrong_terms");
            if (wt != null) {
                wrongTerms.clear();
                for (int i = 0; i < wt.length(); i++) {
                    String term = wt.optString(i, "");
                    if (term != null && !term.trim().isEmpty()) {
                        wrongTerms.add(term.trim());
                    }
                }
                wrongTimes.keySet().retainAll(wrongTerms);
                JSONObject wtt = root.optJSONObject("wrong_times");
                long now = System.currentTimeMillis();
                for (String term : wrongTerms) {
                    long time = wtt == null ? 0L : wtt.optLong(term, 0L);
                    wrongTimes.put(term, time > 0L ? time : now);
                }
            }
            JSONArray customDecks = root.optJSONArray("custom_decks");
            if (customDecks != null) {
                sp.edit().putString("custom_decks", customDecks.toString()).apply();
            }
            saveMeta();
            saveStates();
            saveDays();
            saveBookmarks();
            saveWrong();
            return true;
        } catch (Throwable e) {
            // 审计 L-5：深层嵌套 JSON 可能抛 StackOverflowError（Error 不是 Exception），
            // 这里兜底为导入失败，宁可返回 false 也不让主线程崩溃。
            // 所有内存数据只在解析/校验通过后才写入，异常时保持原数据不变。
            return false;
        }
    }

    public void resetLearning() {
        states.clear();
        days.clear();
        streak = 0;
        bestStreak = 0;
        lastGoalDay = 0;
        // 生词本是用户主动收藏，保留；错题本来自答题结果，随学习进度一起清空。
        boolean hadWrong = !wrongTerms.isEmpty() || !wrongTimes.isEmpty();
        wrongTerms.clear();
        wrongTimes.clear();
        saveStates();
        saveDays();
        saveMeta();
        if (hadWrong) {
            saveWrong();
        }
    }

    public int today() {
        return currentDay();
    }

    public static int currentDay() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return (int) (c.getTimeInMillis() / 86400000L);
    }

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public Set<Integer> studiedPages(Deck deck) {
        Set<Integer> pages = new HashSet<>();
        for (Word w : deck.words) {
            if (isLearned(w.term)) {
                pages.add(w.page);
            }
        }
        return pages;
    }
}