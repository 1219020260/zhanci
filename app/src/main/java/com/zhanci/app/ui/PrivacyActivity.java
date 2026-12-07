package com.zhanci.app.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Ui;

public class PrivacyActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy);
        Ui.edgeToEdge(this);
        Ui.padVertical(findViewById(R.id.root));
        TextView body = findViewById(R.id.tv_privacy);
        body.setText(R.string.privacy_body);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}