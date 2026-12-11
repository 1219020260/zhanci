package com.zhanci.app.data;

import android.content.Context;
import android.util.Log;

import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class DeckRepository {

    private static final String TAG = "DeckRepository";

    private DeckRepository() {
    }

    public static List<Deck> loadAll(Context context) {
        List<Deck> decks = new ArrayList<>();
        Deck notes = loadAsset(context, "deck.json");
        if (notes != null && !notes.words.isEmpty()) {
            decks.add(notes);
        }
        Deck workbook = loadAsset(context, "workbook.json");
        if (workbook != null && !workbook.words.isEmpty()) {
            decks.add(workbook);
        }
        Deck kaoyan = loadAsset(context, "kaoyan5500.json");
        if (kaoyan != null && !kaoyan.words.isEmpty()) {
            decks.add(kaoyan);
        }
        decks.addAll(CustomDeckRepository.loadAll(context));
        if (decks.isEmpty()) {
            Deck fallback = fallback();
            fallback.index();
            decks.add(fallback);
        }
        return decks;
    }

    public static Deck load(Context context) {
        Deck notes = loadAsset(context, "deck.json");
        if (notes != null) {
            return notes;
        }
        return fallback();
    }

    private static Deck loadAsset(Context context, String name) {
        try {
            InputStream is = context.getAssets().open(name);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int read;
            while ((read = is.read(buf)) > 0) {
                bos.write(buf, 0, read);
            }
            is.close();
            Deck deck = parse(bos.toString("UTF-8"));
            deck.index();
            return deck;
        } catch (Exception e) {
            Log.e(TAG, "load " + name + " failed", e);
            return null;
        }
    }

    public static Deck parse(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        Deck deck = new Deck();
        deck.id = root.optString("id", "notes");
        deck.name = root.optString("name", "考研阅读手记");
        deck.subtitle = root.optString("subtitle", "");
        deck.emoji = root.optString("emoji", "📒");
        deck.note = root.optString("note", "");
        JSONArray arr = root.optJSONArray("words");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                deck.words.add(Word.fromJson(arr.getJSONObject(i)));
            }
        }
        return deck;
    }

    private static Deck fallback() {
        Deck d = new Deck();
        d.id = "sample";
        d.name = "示例词库";
        d.subtitle = "词库加载失败时使用的内置小词库";
        d.emoji = "📘";
        d.words.addAll(Arrays.asList(
                new Word("abandon", "v.", "/əˈbændən/", "放弃；抛弃",
                        "They had to abandon the plan.", "他们不得不放弃这个计划。", "🚪", 1, "word"),
                new Word("benefit", "n./v.", "/ˈbenɪfɪt/", "好处；受益",
                        "Regular exercise benefits your health.", "经常锻炼有益健康。", "💪", 1, "word"),
                new Word("campus", "n.", "/ˈkæmpəs/", "校园",
                        "The campus is quiet in the morning.", "清晨的校园很安静。", "🏫", 1, "word"),
                new Word("delicate", "adj.", "/ˈdelɪkət/", "微妙的；易碎的",
                        "It is a delicate problem.", "这是一个微妙的问题。", "🌸", 1, "word"),
                new Word("efficient", "adj.", "/ɪˈfɪʃnt/", "高效的",
                        "She is an efficient worker.", "她工作效率很高。", "⚡", 1, "word"),
                new Word("fascinate", "v.", "/ˈfæsɪneɪt/", "使着迷",
                        "The stars fascinate children.", "星星让孩子们着迷。", "✨", 1, "word"),
                new Word("generate", "v.", "/ˈdʒenəreɪt/", "产生；发电",
                        "The plant generates electricity.", "这座工厂发电。", "🔌", 1, "word"),
                new Word("hesitate", "v.", "/ˈhezɪteɪt/", "犹豫",
                        "Do not hesitate to ask.", "有问题尽管问。", "🤔", 1, "word"),
                new Word("impact", "n./v.", "/ˈɪmpækt/", "影响；冲击",
                        "The decision has a big impact.", "这个决定影响很大。", "💥", 1, "word"),
                new Word("justify", "v.", "/ˈdʒʌstɪfaɪ/", "证明……合理",
                        "Nothing can justify such behavior.", "没有什么能为这种行为辩解。", "⚖️", 1, "word"),
                new Word("keen", "adj.", "/kiːn/", "热衷的；敏锐的",
                        "He is keen on reading.", "他热衷于阅读。", "🔍", 1, "word"),
                new Word("landscape", "n.", "/ˈlændskeɪp/", "风景；格局",
                        "The landscape changes with the seasons.", "风景随季节变化。", "🏞️", 1, "word")
        ));
        return d;
    }
}