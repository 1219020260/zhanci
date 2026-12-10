package com.zhanci.app;

import android.app.Application;

import com.zhanci.app.data.DeckRepository;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;

import java.util.ArrayList;
import java.util.List;
import com.zhanci.app.util.Haptics;
import com.zhanci.app.util.SoundFx;

public class App extends Application {

    private static App instance;
    private Store store;
    private List<Deck> decks = new ArrayList<>();
    private Deck deck;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        store = new Store(this);
        decks = DeckRepository.loadAll(this);
        selectDeckInternal(store.selectedDeck());
        Haptics.init(this);
        Haptics.setEnabled(store.haptic());
        SoundFx.init(this);
        SoundFx.setEnabled(store.answerSound());
    }

    public static App get(android.content.Context context) {
        return (App) context.getApplicationContext();
    }

    public Store store() {
        return store;
    }

    public Deck deck() {
        return deck;
    }

    public List<Deck> decks() {
        return decks;
    }

    public void reloadDecks() {
        decks = DeckRepository.loadAll(this);
        selectDeckInternal(store.selectedDeck());
    }

    public void selectDeck(String id) {
        selectDeckInternal(id);
        store.setSelectedDeck(deck == null ? "notes" : deck.id);
    }

    private void selectDeckInternal(String id) {
        if (decks.isEmpty()) {
            deck = null;
            return;
        }
        for (Deck d : decks) {
            if (d.id.equals(id)) {
                deck = d;
                return;
            }
        }
        deck = decks.get(0);
    }
}