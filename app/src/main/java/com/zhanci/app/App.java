package com.zhanci.app;

import android.app.Application;

import com.zhanci.app.data.DeckRepository;
import com.zhanci.app.data.Store;
import com.zhanci.app.model.Deck;
import com.zhanci.app.util.Haptics;

public class App extends Application {

    private static App instance;
    private Store store;
    private Deck deck;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        store = new Store(this);
        deck = DeckRepository.load(this);
        Haptics.init(this);
        Haptics.setEnabled(store.haptic());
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
}