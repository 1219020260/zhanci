package com.zhanci.app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 自定义词书仓库（v1.11）。
 *
 * <p>存储：SharedPreferences "zhanci" 的 key "custom_decks"，值为 JSON 数组：
 * [{id,name,subtitle,emoji,note,words:[{term,pos,phonetic,meaning,note,example,exampleZh,emoji,kind,page}]}]。
 *
 * <p>导入支持三种格式：
 * <ul>
 *   <li>JSON：Deck 对象（同 assets/deck.json 结构）或 words 数组（也兼容单个 word 对象）；</li>
 *   <li>CSV：首行可选表头 term,meaning,pos,phonetic,example,exampleZh，逗号分隔，支持双引号转义；</li>
 *   <li>TXT：每行 "term 中文释义"（空白/Tab 分隔，term 为 ASCII 单词，兼容 "give up 放弃" 多词短语），
 *       # 开头的行为注释。</li>
 * </ul>
 *
 * <p>无 AndroidX 依赖。读取类方法（loadAll/delete/count）不会把异常抛给界面；
 * 解析/保存失败时 parseImport/save 抛出异常（信息为中文），由调用方展示。
 */
public final class CustomDeckRepository {

    private static final String TAG = "CustomDeckRepository";
    /** 与 Store 共用同一个 SharedPreferences。 */
    private static final String PREFS = "zhanci";
    private static final String KEY_DECKS = "custom_decks";

    /** 单个自定义词书最多单词数；导入时超出的行会被跳过。 */
    public static final int MAX_WORDS = 5000;
    /** 自定义词书 id 前缀：custom-<毫秒时间戳>。 */
    public static final String ID_PREFIX = "custom-";
    /** 没有 page 字段的数据按每页 20 词自动分页。 */
    private static final int WORDS_PER_PAGE = 20;
    private static final String DEFAULT_NAME = "自定义词库";
    private static final String DEFAULT_SUBTITLE = "本地导入";
    private static final String DEFAULT_EMOJI = "📚";

    private static final int COL_TERM = 0;
    private static final int COL_MEANING = 1;
    private static final int COL_POS = 2;
    private static final int COL_PHONETIC = 3;
    private static final int COL_EXAMPLE = 4;
    private static final int COL_EXAMPLE_ZH = 5;

    /** TXT 格式要求 term 为 ASCII 单词（允许连字符/撇号）。 */
    private static final Pattern ASCII_TERM = Pattern.compile("[A-Za-z][A-Za-z'\\-]*");
    /** TXT 多词短语（"give up 放弃"）：首个非 ASCII 字符前若都是 ASCII 单词则按短语解析。 */
    private static final Pattern ASCII_PHRASE = Pattern.compile("[A-Za-z][A-Za-z'\\- ]*");

    private static long lastIdMillis = 0L;

    private CustomDeckRepository() {
    }

    // ------------------------------------------------------------------
    // 读取 / 保存 / 删除 / 计数
    // ------------------------------------------------------------------

    /** 读取全部自定义词书；损坏的条目跳过，不抛异常。 */
    public static List<Deck> loadAll(Context context) {
        List<Deck> decks = new ArrayList<>();
        if (context == null) {
            return decks;
        }
        JSONArray array;
        try {
            array = readArray(context);
        } catch (Exception e) {
            Log.e(TAG, "load custom decks failed", e);
            return decks;
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) {
                continue;
            }
            try {
                Deck deck = deckFromJson(item);
                deck.index();
                if (deck.words.isEmpty()) {
                    continue;
                }
                if (deck.name == null || deck.name.trim().isEmpty()) {
                    deck.name = DEFAULT_NAME;
                }
                if (deck.emoji == null || deck.emoji.trim().isEmpty()) {
                    deck.emoji = DEFAULT_EMOJI;
                }
                if (!isCustomId(deck.id)) {
                    deck.id = newId();
                }
                decks.add(deck);
            } catch (Exception e) {
                Log.w(TAG, "skip invalid custom deck #" + i, e);
            }
        }
        return decks;
    }

    /**
     * 解析导入内容，不写存储。格式判定：JSON（{ 或 [ 开头）优先，其次按扩展名
     * .json/.csv/.txt，未知扩展名再按首行特征判断（有逗号视为 CSV，否则 TXT）。
     *
     * @param content  文件文本（UTF-8，允许带 BOM）
     * @param fileName 原文件名，用于默认词书名（去扩展名）及格式判断，可为 null
     * @return 已 index() 的词书；id 为 custom-<时间戳>，name 默认取文件名
     * @throws Exception 内容为空、格式错误或没有解析到有效单词
     */
    public static Deck parseImport(String content, String fileName) throws Exception {
        String text = stripBom(content);
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("文件内容为空");
        }
        String head = text.trim();
        String lower = fileName == null ? "" : fileName.trim().toLowerCase(Locale.US);
        if (head.startsWith("{") || head.startsWith("[")) {
            return finish(parseJson(head), fileName);
        }
        if (lower.endsWith(".json")) {
            return finish(parseJson(head), fileName);
        }
        if (lower.endsWith(".csv")) {
            return finish(parseCsv(text), fileName);
        }
        if (lower.endsWith(".txt") || lower.endsWith(".text")) {
            return finish(parseTxt(text), fileName);
        }
        String first = firstContentLine(text);
        if (first.toLowerCase(Locale.US).startsWith("term,")) {
            return finish(parseCsv(text), fileName);
        }
        if (first.indexOf('\t') >= 0 || first.indexOf(',') < 0) {
            return finish(parseTxt(text), fileName);
        }
        return finish(parseCsv(text), fileName);
    }

    /**
     * 新增或更新（按 id 覆盖）一本自定义词书，并立即 apply() 持久化。
     * 传入 Deck 的 id 不是 custom- 开头时会自动生成新 id。
     */
    public static void save(Context context, Deck deck) throws Exception {
        if (context == null) {
            throw new IllegalArgumentException("context 为空");
        }
        if (deck == null) {
            throw new IllegalArgumentException("词书为空");
        }
        deck.index();
        if (deck.words.isEmpty()) {
            throw new IllegalArgumentException("词书没有单词");
        }
        if (deck.words.size() > MAX_WORDS) {
            throw new IllegalArgumentException("单词数超过上限 " + MAX_WORDS);
        }
        if (!isCustomId(deck.id)) {
            deck.id = newId();
        }
        if (deck.name == null || deck.name.trim().isEmpty()) {
            deck.name = DEFAULT_NAME;
        }
        deck.name = deck.name.trim();
        if (deck.emoji == null || deck.emoji.trim().isEmpty()) {
            deck.emoji = DEFAULT_EMOJI;
        }
        JSONArray array;
        try {
            array = readArray(context);
        } catch (Exception e) {
            Log.e(TAG, "read custom decks failed, rebuild", e);
            array = new JSONArray();
        }
        JSONObject json = deckToJson(deck);
        boolean replaced = false;
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item != null && deck.id.equals(item.optString("id", ""))) {
                array.put(i, json);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            array.put(json);
        }
        writeArray(context, array);
    }

    /** 按 id 删除；不存在或存储损坏时静默忽略。 */
    public static void delete(Context context, String deckId) {
        if (context == null || deckId == null || deckId.trim().isEmpty()) {
            return;
        }
        String target = deckId.trim();
        try {
            JSONArray array = readArray(context);
            JSONArray kept = new JSONArray();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                if (!target.equals(item.optString("id", ""))) {
                    kept.put(item);
                }
            }
            writeArray(context, kept);
        } catch (Exception e) {
            Log.e(TAG, "delete custom deck failed: " + target, e);
        }
    }

    /** 已保存的自定义词书数量（损坏条目不计）。 */
    public static int count(Context context) {
        return loadAll(context).size();
    }

    // ------------------------------------------------------------------
    // JSON / CSV / TXT 解析
    // ------------------------------------------------------------------

    private static Deck parseJson(String content) {
        String text = stripBom(content).trim();
        try {
            if (text.startsWith("[")) {
                Deck deck = newDeck();
                readWordsArray(new JSONArray(text), deck);
                return deck;
            }
            JSONObject root = new JSONObject(text);
            if (root.optJSONArray("words") == null && !root.optString("term", "").trim().isEmpty()) {
                // 兼容单个 word 对象
                Deck deck = newDeck();
                Word word = wordFromJson(root, 0);
                if (word != null) {
                    deck.words.add(word);
                }
                return deck;
            }
            return deckFromJson(root);
        } catch (JSONException e) {
            throw new IllegalArgumentException("JSON 格式不正确：" + e.getMessage());
        }
    }

    private static Deck deckFromJson(JSONObject root) {
        Deck deck = newDeck();
        String id = root.optString("id", "").trim();
        if (!id.isEmpty()) {
            deck.id = id;
        }
        String name = root.optString("name", "").trim();
        if (!name.isEmpty()) {
            deck.name = name;
        }
        String subtitle = root.optString("subtitle", "").trim();
        if (!subtitle.isEmpty()) {
            deck.subtitle = subtitle;
        }
        String emoji = root.optString("emoji", "").trim();
        if (!emoji.isEmpty()) {
            deck.emoji = emoji;
        }
        String note = root.optString("note", "").trim();
        if (!note.isEmpty()) {
            deck.note = note;
        }
        JSONArray words = root.optJSONArray("words");
        if (words != null) {
            readWordsArray(words, deck);
        }
        return deck;
    }

    private static void readWordsArray(JSONArray words, Deck deck) {
        int added = 0;
        for (int i = 0; i < words.length() && added < MAX_WORDS; i++) {
            JSONObject item = words.optJSONObject(i);
            if (item == null) {
                continue;
            }
            Word word = wordFromJson(item, added);
            if (word == null) {
                continue;
            }
            deck.words.add(word);
            added++;
        }
    }

    private static Word wordFromJson(JSONObject item, int index) {
        Word word = Word.fromJson(item);
        word.term = word.term == null ? "" : word.term.trim();
        if (word.term.isEmpty()) {
            return null;
        }
        if (word.kind == null || word.kind.trim().isEmpty()) {
            word.kind = word.term.indexOf(' ') > 0 ? "phrase" : "word";
        }
        if (word.page <= 0) {
            word.page = index / WORDS_PER_PAGE + 1;
        }
        return word;
    }

    private static Deck parseCsv(String content) {
        Deck deck = newDeck();
        String[] lines = splitLines(content);
        int[] cols = null;
        boolean headerChecked = false;
        int added = 0;
        for (String raw : lines) {
            if (added >= MAX_WORDS) {
                break;
            }
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            List<String> fields = splitCsvLine(line);
            if (!headerChecked) {
                headerChecked = true;
                if (isCsvHeader(fields)) {
                    cols = headerColumns(fields);
                    continue;
                }
                cols = defaultCsvColumns();
            }
            String term = field(fields, cols[COL_TERM]);
            String meaning = field(fields, cols[COL_MEANING]);
            if (term.isEmpty() || meaning.isEmpty() || "term".equalsIgnoreCase(term)) {
                continue;
            }
            String pos = field(fields, cols[COL_POS]);
            String phonetic = field(fields, cols[COL_PHONETIC]);
            String example = field(fields, cols[COL_EXAMPLE]);
            String exampleZh = field(fields, cols[COL_EXAMPLE_ZH]);
            deck.words.add(new Word(term, pos, phonetic, meaning, example, exampleZh, "",
                    added / WORDS_PER_PAGE + 1, term.indexOf(' ') > 0 ? "phrase" : "word"));
            added++;
        }
        return deck;
    }

    private static Deck parseTxt(String content) {
        Deck deck = newDeck();
        String[] lines = splitLines(content);
        int added = 0;
        for (String raw : lines) {
            if (added >= MAX_WORDS) {
                break;
            }
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int split = firstWhitespaceIndex(line);
            if (split <= 0) {
                continue;
            }
            String term = line.substring(0, split).trim();
            String meaning = line.substring(split).trim();
            if (term.isEmpty() || meaning.isEmpty() || !ASCII_TERM.matcher(term).matches()) {
                continue;
            }
            // 兼容 "give up 放弃" 这类短语行：释义以 ASCII 开头时，把到首个非 ASCII 字符前的部分都当作 term。
            if (meaning.charAt(0) < 128 && Character.isLetter(meaning.charAt(0))) {
                int firstNonAscii = firstNonAsciiIndex(line);
                if (firstNonAscii > 0) {
                    String prefix = line.substring(0, firstNonAscii).trim();
                    String suffix = line.substring(firstNonAscii).trim();
                    if (!suffix.isEmpty() && ASCII_PHRASE.matcher(prefix).matches()) {
                        term = prefix;
                        meaning = suffix;
                    }
                }
            }
            deck.words.add(new Word(term, "", "", meaning, "", "", "",
                    added / WORDS_PER_PAGE + 1, term.indexOf(' ') > 0 ? "phrase" : "word"));
            added++;
        }
        return deck;
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    private static Deck newDeck() {
        Deck deck = new Deck();
        deck.id = "";
        deck.name = "";
        deck.subtitle = DEFAULT_SUBTITLE;
        deck.emoji = DEFAULT_EMOJI;
        deck.note = "";
        return deck;
    }

    /** 补默认值 + 去重 + 空词书校验。 */
    private static Deck finish(Deck deck, String fileName) {
        deck.index();
        if (deck.words.isEmpty()) {
            throw new IllegalArgumentException("没有解析到有效单词，请检查文件格式");
        }
        if (deck.name == null || deck.name.trim().isEmpty()) {
            deck.name = nameFromFile(fileName);
        }
        if (deck.name == null || deck.name.trim().isEmpty()) {
            deck.name = DEFAULT_NAME;
        }
        deck.name = deck.name.trim();
        if (deck.emoji == null || deck.emoji.trim().isEmpty()) {
            deck.emoji = DEFAULT_EMOJI;
        }
        deck.emoji = deck.emoji.trim();
        if (deck.subtitle == null) {
            deck.subtitle = "";
        }
        if (!isCustomId(deck.id)) {
            deck.id = newId();
        }
        return deck;
    }

    private static JSONArray readArray(Context context) throws JSONException {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_DECKS, "[]");
        if (raw == null || raw.trim().isEmpty()) {
            return new JSONArray();
        }
        return new JSONArray(raw);
    }

    private static void writeArray(Context context, JSONArray array) throws JSONException {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_DECKS, array.toString()).apply();
    }

    private static JSONObject deckToJson(Deck deck) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("id", safe(deck.id));
        root.put("name", safe(deck.name));
        root.put("subtitle", safe(deck.subtitle));
        root.put("emoji", safe(deck.emoji));
        root.put("note", safe(deck.note));
        JSONArray words = new JSONArray();
        for (Word word : deck.words) {
            JSONObject item = new JSONObject();
            item.put("term", safe(word.term));
            item.put("pos", safe(word.pos));
            item.put("phonetic", safe(word.phonetic));
            item.put("meaning", safe(word.meaning));
            item.put("note", safe(word.note));
            item.put("example", safe(word.example));
            item.put("exampleZh", safe(word.exampleZh));
            item.put("emoji", safe(word.emoji));
            item.put("kind", safe(word.kind));
            item.put("page", word.page);
            words.put(item);
        }
        root.put("words", words);
        return root;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    /** 按 \r\n / \n / \r 切行，并去掉可能存在的 UTF-8 BOM。 */
    private static String[] splitLines(String content) {
        return stripBom(content).split("\\r\\n|\\n|\\r");
    }

    private static String stripBom(String text) {
        if (text == null) {
            return "";
        }
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            return text.substring(1);
        }
        return text;
    }

    private static String firstContentLine(String content) {
        String[] lines = splitLines(content);
        for (String line : lines) {
            String trimmed = line == null ? "" : line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                return trimmed;
            }
        }
        return "";
    }

    private static int firstNonAsciiIndex(String line) {
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) > 127) {
                return i;
            }
        }
        return -1;
    }

    private static int firstWhitespaceIndex(String line) {
        for (int i = 0; i < line.length(); i++) {
            if (Character.isWhitespace(line.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    /** 简易 CSV 行拆分：支持 "a,b" 双引号包裹字段与 "" 转义。 */
    private static List<String> splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }

    private static boolean isCsvHeader(List<String> fields) {
        if (fields.isEmpty()) {
            return false;
        }
        String first = fields.get(0).trim().toLowerCase(Locale.US);
        return "term".equals(first) || "word".equals(first) || "单词".equals(first);
    }

    private static int[] defaultCsvColumns() {
        return new int[] {COL_TERM, COL_MEANING, COL_POS, COL_PHONETIC, COL_EXAMPLE, COL_EXAMPLE_ZH};
    }

    private static int[] headerColumns(List<String> header) {
        int[] cols = new int[] {-1, -1, -1, -1, -1, -1};
        for (int i = 0; i < header.size(); i++) {
            String name = header.get(i).trim().toLowerCase(Locale.US);
            if (name.isEmpty()) {
                continue;
            }
            if (cols[COL_TERM] < 0 && ("term".equals(name) || "word".equals(name) || "单词".equals(name))) {
                cols[COL_TERM] = i;
            } else if (cols[COL_MEANING] < 0
                    && ("meaning".equals(name) || "释义".equals(name) || "中文".equals(name))) {
                cols[COL_MEANING] = i;
            } else if (cols[COL_POS] < 0 && ("pos".equals(name) || "词性".equals(name))) {
                cols[COL_POS] = i;
            } else if (cols[COL_PHONETIC] < 0 && ("phonetic".equals(name) || "音标".equals(name))) {
                cols[COL_PHONETIC] = i;
            } else if (cols[COL_EXAMPLE] < 0 && ("example".equals(name) || "例句".equals(name))) {
                cols[COL_EXAMPLE] = i;
            } else if (cols[COL_EXAMPLE_ZH] < 0
                    && ("examplezh".equals(name) || "example_zh".equals(name)
                    || "例句翻译".equals(name) || "例句中文".equals(name))) {
                cols[COL_EXAMPLE_ZH] = i;
            }
        }
        if (cols[COL_TERM] < 0) {
            cols[COL_TERM] = 0;
        }
        if (cols[COL_MEANING] < 0) {
            cols[COL_MEANING] = 1;
        }
        return cols;
    }

    private static String field(List<String> fields, int index) {
        if (index < 0 || index >= fields.size()) {
            return "";
        }
        String value = fields.get(index);
        return value == null ? "" : value.trim();
    }

    private static String nameFromFile(String fileName) {
        if (fileName == null) {
            return "";
        }
        String name = fileName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        return name.trim();
    }

    private static boolean isCustomId(String id) {
        return id != null && id.startsWith(ID_PREFIX) && id.length() > ID_PREFIX.length();
    }

    /** custom-<毫秒时间戳>；同一毫秒内多次调用时自增，保证唯一。 */
    private static synchronized String newId() {
        long now = System.currentTimeMillis();
        if (now <= lastIdMillis) {
            now = lastIdMillis + 1;
        }
        lastIdMillis = now;
        return ID_PREFIX + now;
    }
}
