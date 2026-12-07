package com.zhanci.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import com.zhanci.app.App;
import com.zhanci.app.R;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.model.Word;
import com.zhanci.app.model.WordState;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.Ui;
import com.zhanci.app.util.WindowSize;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

public class WordListActivity extends Activity {

    private static final int TYPE_SECTION = 0;
    private static final int TYPE_WORD = 1;

    private Deck deck;
    private Store store;
    private ListView listView;
    private TextView emptyView;
    private TextView countView;
    private final List<Row> rows = new ArrayList<>();
    private WordAdapter adapter;
    /** 首次进入的短窗口内，列表行错峰浮入；滚动复用的行不再重播。 */
    private long entranceUntil;

    private static class Row {
        int type;
        String title;
        int count;
        Word word;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wordlist);
        Ui.edgeToEdge(this);
        App app = App.get(this);
        deck = app.deck();
        store = app.store();
        Ui.padVertical(findViewById(R.id.root));
        WindowSize.applyOrientation(this, getResources().getConfiguration());
        Ui.adaptiveContentWidth(this, findViewById(R.id.root), 760);

        listView = findViewById(R.id.word_list);
        emptyView = findViewById(R.id.tv_empty);
        countView = findViewById(R.id.tv_word_count);
        adapter = new WordAdapter();
        listView.setAdapter(adapter);
        final EditText search = findViewById(R.id.et_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                rebuild(s.toString());
            }
        });
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Anim.slideBack(WordListActivity.this);
                finish();
            }
        });
        rebuild("");
        entranceUntil = android.os.SystemClock.uptimeMillis() + 700L;
        Anim.riseIn(findViewById(R.id.top_bar), 0L);
        Anim.riseIn(search, 60L);
        View listContainer = (View) listView.getParent();
        if (listContainer != null) {
            Anim.riseIn(listContainer, 110L);
        }
    }

    /** 列表首次显示时行内容自上而下错峰浮入（最多前 16 行、前 8 个错峰档）。 */
    private void animateRow(View view, int position) {
        if (view == null) {
            return;
        }
        if (android.os.SystemClock.uptimeMillis() < entranceUntil && position < 16) {
            Anim.riseIn(view, Math.min(position, 8) * 35L);
        }
    }

    private void rebuild(String query) {
        rows.clear();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        TreeMap<Integer, List<Word>> pages = new TreeMap<>();
        for (Word word : deck.words) {
            if (!q.isEmpty()) {
                String term = word.term.toLowerCase(Locale.US);
                String meaning = word.meaning.toLowerCase(Locale.US);
                if (!term.contains(q) && !meaning.contains(q)) {
                    continue;
                }
            }
            List<Word> pageWords = pages.get(word.page);
            if (pageWords == null) {
                pageWords = new ArrayList<>();
                pages.put(word.page, pageWords);
            }
            pageWords.add(word);
        }
        int total = 0;
        for (Integer page : pages.keySet()) {
            List<Word> pageWords = pages.get(page);
            Row section = new Row();
            section.type = TYPE_SECTION;
            String sourceName = "workbook".equals(deck.id) ? "练习册" : "手写原稿";
            section.title = getString(R.string.word_list_page_header, page, sourceName);
            section.count = pageWords.size();
            rows.add(section);
            for (Word word : pageWords) {
                Row row = new Row();
                row.type = TYPE_WORD;
                row.word = word;
                rows.add(row);
            }
            total += pageWords.size();
        }
        countView.setText(total + " 词");
        emptyView.setVisibility(total == 0 ? View.VISIBLE : View.GONE);
        listView.setVisibility(total == 0 ? View.INVISIBLE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private void showWord(Word word) {
        StringBuilder msg = new StringBuilder();
        if (!word.pos.isEmpty()) {
            msg.append(word.pos).append("  ");
        }
        msg.append(word.meaning);
        if (!word.note.isEmpty()) {
            msg.append("\n\n笔记：").append(word.note);
        }
        if (!word.example.isEmpty()) {
            msg.append("\n\n").append(word.example);
            if (!word.exampleZh.isEmpty()) {
                msg.append("\n").append(word.exampleZh);
            }
        }
        if (word.page > 0) {
            msg.append("\n\n手写原稿 P").append(word.page);
        }
        OppoSheet.content(this, word.term,
                word.phonetic.isEmpty() ? null : word.phonetic,
                msg.toString(), "知道了");
    }

    private class WordAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public Object getItem(int position) {
            return rows.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Row row = rows.get(position);
            LayoutInflater inflater = LayoutInflater.from(WordListActivity.this);
            if (row.type == TYPE_SECTION) {
                View view = convertView;
                boolean created = false;
                if (view == null || view.getTag() == null || !(view.getTag() instanceof String)) {
                    view = inflater.inflate(R.layout.item_word_section, parent, false);
                    view.setTag("section");
                    created = true;
                }
                TextView title = view.findViewById(R.id.tv_section);
                TextView count = view.findViewById(R.id.tv_section_count);
                title.setText(row.title);
                count.setText(row.count + " 个词");
                if (created) {
                    animateRow(view, position);
                }
                return view;
            }
            View view = convertView;
            boolean created = false;
            if (view == null || !(view.getTag() instanceof String)) {
                view = inflater.inflate(R.layout.item_word, parent, false);
                view.setTag("word");
                created = true;
            }
            final Word word = row.word;
            TextView term = view.findViewById(R.id.tv_term);
            TextView phonetic = view.findViewById(R.id.tv_phonetic);
            TextView meaning = view.findViewById(R.id.tv_meaning);
            TextView status = view.findViewById(R.id.tv_status);
            term.setText(word.term);
            if (word.phonetic.isEmpty()) {
                phonetic.setVisibility(View.GONE);
            } else {
                phonetic.setVisibility(View.VISIBLE);
                phonetic.setText(word.phonetic);
            }
            meaning.setText(word.meaning);
            WordState state = store.state(word.term);
            String label;
            int textColor;
            int bgColor;
            if (state == null || !state.isLearned()) {
                label = getString(R.string.word_status_new);
                textColor = Ui.color(WordListActivity.this, R.color.text_tertiary);
                bgColor = Ui.color(WordListActivity.this, R.color.surface_alt);
            } else if (state.isMastered()) {
                label = getString(R.string.word_status_mastered);
                textColor = Ui.color(WordListActivity.this, R.color.brand);
                bgColor = Ui.color(WordListActivity.this, R.color.brand_soft);
            } else {
                label = getString(R.string.word_status_learning);
                textColor = Ui.color(WordListActivity.this, R.color.accent);
                bgColor = Ui.color(WordListActivity.this, R.color.accent_soft);
            }
            status.setText(label);
            status.setTextColor(textColor);
            status.setBackgroundTintList(ColorStateList.valueOf(bgColor));
            view.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showWord(word);
                }
            });
            if (created) {
                animateRow(view, position);
            }
            return view;
        }
    }
}