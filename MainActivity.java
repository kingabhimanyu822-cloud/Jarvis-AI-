package com.my.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 120, 48, 48);
        TextView info = new TextView(this);
        info.setTextSize(18);
        info.setText("JARVIS\n\n1. Mic permission दें\n2. Accessibility में Jarvis ON करें\n3. नीला J button दबाकर बोलें");
        Button mic = new Button(this);
        mic.setText("1. Mic Permission");
        mic.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1));
        Button acc = new Button(this);
        acc.setText("2. Accessibility Settings");
        acc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        box.addView(info);
        box.addView(mic);
        box.addView(acc);
        setContentView(box);
    }
}
