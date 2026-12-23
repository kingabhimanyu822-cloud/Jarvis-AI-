package com.my.jarvis;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class JarvisService extends AccessibilityService {
    private TextView button;
    private SpeechRecognizer ear;
    private TextToSpeech voice;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        voice = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) voice.setLanguage(new Locale("hi", "IN"));
        });
        button = new TextView(this);
        button.setText("J");
        button.setTextSize(24);
        button.setTextColor(0xFFFFFFFF);
        button.setGravity(Gravity.CENTER);
        color(0xFF0288D1);
        button.setOnClickListener(v -> listen());
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(150, 150,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        getSystemService(WindowManager.class).addView(button, p);
    }

    private void color(int c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(c);
        button.setBackground(d);
    }

    private void listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("इस फोन में speech service नहीं है");
            return;
        }
        if (ear != null) ear.destroy();
        voice.stop();
        ear = SpeechRecognizer.createSpeechRecognizer(this);
        ear.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle b) { color(0xFFD32F2F); }
            public void onResults(Bundle r) {
                color(0xFF0288D1);
                ArrayList<String> list = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty()) run(list.get(0));
            }
            public void onError(int e) {
                color(0xFF0288D1);
                say(e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        ? "Mic permission दीजिए" : "फिर से बोलिए");
            }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle b) {}
            public void onEvent(int t, Bundle b) {}
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        ear.startListening(i);
    }

    private void say(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
        voice.speak(s, TextToSpeech.QUEUE_FLUSH, null, "j");
    }

    private boolean has(String c, String... words) {
        for (String w : words) if (c.contains(w)) return true;
        return false;
    }

    private void run(String raw) {
        String c = raw.toLowerCase(Locale.ROOT).replace("jarvis", "").trim();
        if (c.startsWith("type ") || c.startsWith("likho ")) {
            type(c.substring(c.indexOf(' ') + 1));
        } else if (has(c, "screenshot", "screen shot")) {
            button.setVisibility(View.GONE);
            handler.postDelayed(() -> {
                boolean ok = performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT);
                handler.postDelayed(() -> {
                    button.setVisibility(View.VISIBLE);
                    say(ok ? "Screenshot ले लिया" : "Screenshot नहीं हो पाया");
                }, 1000);
            }, 300);
        } else if (has(c, "on my screen", "screen par kya", "screen pe kya", "read screen")) {
            StringBuilder s = new StringBuilder();
            read(getRootInActiveWindow(), s);
            say(s.length() == 0 ? "कुछ पढ़ने को नहीं मिला" : s.toString());
        } else if (c.startsWith("open ") || c.endsWith(" kholo") || c.endsWith(" open karo")) {
            open(c.replace("open karo", "").replace("open ", "").replace("kholo", "").trim());
        } else if (has(c, "home")) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            say("Home screen");
        } else if (has(c, "back", "peeche", "piche")) {
            performGlobalAction(GLOBAL_ACTION_BACK);
            say("ठीक है");
        } else if (has(c, "notification")) {
            performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
        } else if (has(c, "time", "samay", "kitne baje")) {
            say(new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
        } else if (has(c, "hello", "hi", "namaste")) {
            say("नमस्ते, मैं आपकी क्या मदद करूँ?");
        } else {
            say("यह command मुझे अभी नहीं आती");
        }
    }

    private void open(String name) {
        String want = name.replace(" ", "");
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String best = null;
        for (ResolveInfo r : getPackageManager().queryIntentActivities(q, 0)) {
            String label = r.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT).replace(" ", "");
            if (label.equals(want)) { best = r.activityInfo.packageName; break; }
            if (best == null && !want.isEmpty() && label.contains(want)) best = r.activityInfo.packageName;
        }
        Intent go = best == null ? null : getPackageManager().getLaunchIntentForPackage(best);
        if (go == null) { say(name + " नहीं मिला"); return; }
        startActivity(go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        say(name + " खोल रही हूँ");
    }

    private AccessibilityNodeInfo editable(AccessibilityNodeInfo n) {
        if (n == null) return null;
        if (n.isEditable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo f = editable(n.getChild(i));
            if (f != null) return f;
        }
        return null;
    }

    private void type(String text) {
        AccessibilityNodeInfo box = findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (box == null || !box.isEditable()) box = editable(getRootInActiveWindow());
        Bundle a = new Bundle();
        a.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        boolean ok = box != null && box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, a);
        say(ok ? "लिख दिया" : "पहले text box पर tap कीजिए");
    }

    private void read(AccessibilityNodeInfo n, StringBuilder s) {
        if (n == null || s.length() > 300) return;
        if (n.isVisibleToUser() && !n.isPassword() && n.getText() != null) s.append(n.getText()).append(". ");
        for (int i = 0; i < n.getChildCount(); i++) read(n.getChild(i), s);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    @Override
    public void onDestroy() {
        if (button != null) getSystemService(WindowManager.class).removeView(button);
        if (ear != null) ear.destroy();
        if (voice != null) voice.shutdown();
        super.onDestroy();
    }
}
