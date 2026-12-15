package com.binxai.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout messages;
    private ScrollView scroller;
    private EditText input;
    private Button send;
    private String apiUrl = "";
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0B1020"));

        LinearLayout header = new LinearLayout(this);
        header.setPadding(dp(18), dp(14), dp(18), dp(12));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#11182B"));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.moondev);
        logo.setContentDescription("Moon Dev");
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        logoParams.rightMargin = dp(12);
        header.addView(logo, logoParams);

        LinearLayout titleBlock = new LinearLayout(this);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        titleBlock.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1));

        TextView title = new TextView(this);
        title.setText("Binx AI");
        title.setTextSize(20);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setTextColor(Color.WHITE);

        status = new TextView(this);
        status.setText("Offline assistant");
        status.setTextSize(12);
        status.setTextColor(Color.parseColor("#9DA7C4"));

        titleBlock.addView(title);
        titleBlock.addView(status);

        Button settings = new Button(this);
        settings.setText("Server");
        settings.setAllCaps(false);
        settings.setTextColor(Color.WHITE);
        settings.setBackgroundColor(Color.parseColor("#6C63FF"));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showServerDialog();
            }
        });

        header.addView(titleBlock);
        header.addView(settings);

        scroller = new ScrollView(this);
        scroller.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        scroller.setFillViewport(true);

        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(dp(14), dp(12), dp(14), dp(12));
        scroller.addView(messages);

        LinearLayout composer = new LinearLayout(this);
        composer.setPadding(dp(12), dp(10), dp(12), dp(12));
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setBackgroundColor(Color.parseColor("#11182B"));

        input = new EditText(this);
        input.setHint("Ask Binx anything...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.parseColor("#7F89A8"));
        input.setBackgroundColor(Color.parseColor("#1A2340"));
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1));

        send = new Button(this);
        send.setText("Send");
        send.setAllCaps(false);
        send.setTextColor(Color.WHITE);
        send.setBackgroundColor(Color.parseColor("#6C63FF"));
        send.setEnabled(false);

        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(
                dp(78), dp(48));
        sendParams.leftMargin = dp(8);
        send.setLayoutParams(sendParams);
        send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sendMessage();
            }
        });

        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                send.setEnabled(s.toString().trim().length() > 0);
            }
            public void afterTextChanged(Editable s) {}
        });

        composer.addView(input);
        composer.addView(send);

        root.addView(header);
        root.addView(scroller);
        root.addView(composer);
        setContentView(root);

        addMessage("Hello! I'm Binx AI. Ask me a question or add your API server URL.", false);
    }

    private void showServerDialog() {
        final EditText field = new EditText(this);
        field.setHint("https://server:8000");
        field.setText(apiUrl);
        field.setTextColor(Color.BLACK);
        field.setHintTextColor(Color.GRAY);

        new AlertDialog.Builder(this)
                .setTitle("Binx AI server")
                .setMessage("Enter the FastAPI base URL. Leave empty to use offline replies.")
                .setView(field)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        apiUrl = field.getText().toString().trim().replaceAll("/$", "");
                        status.setText(apiUrl.isEmpty() ? "Offline assistant" : "Connected to server");
                        addMessage(apiUrl.isEmpty()
                                ? "Using offline demo responses."
                                : "Server set to " + apiUrl, false);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendMessage() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        send.setEnabled(false);
        addMessage(text, true);

        if (apiUrl.isEmpty()) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    addMessage(offlineReply(text), false);
                }
            }, 500);
            return;
        }

        final String endpoint = apiUrl + "/chat";
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final String reply = requestChat(endpoint, text);
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            addMessage(reply, false);
                        }
                    });
                } catch (Exception e) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            addMessage("Could not reach the server. Check the URL and try again.", false);
                        }
                    });
                }
            }
        });
    }

    private String requestChat(String endpoint, String text) throws Exception {
        JSONObject body = new JSONObject();
        body.put("message", text);
        body.put("conversation_id", "android");

        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        connection.setDoOutput(true);

        byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream output = connection.getOutputStream()) {
            output.write(payload);
        }

        int code = connection.getResponseCode();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                code >= 400 ? connection.getErrorStream() : connection.getInputStream(),
                StandardCharsets.UTF_8));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) response.append(line);
        reader.close();

        JSONObject result = new JSONObject(response.toString());
        if (result.has("reply")) return result.getString("reply");
        if (result.has("detail")) return result.getString("detail");
        return "The server returned an unexpected response.";
    }

    private String offlineReply(String text) {
        String lower = text.toLowerCase();
        if (lower.contains("code") || lower.contains("python") || lower.contains("java")) {
            return "I can help plan code, debug errors, or explain a snippet. Add an API server URL to enable full AI responses.";
        }
        if (lower.contains("hello") || lower.contains("hi")) {
            return "Hi! I'm your Binx AI assistant. What would you like to work on?";
        }
        if (lower.contains("name")) {
            return "I'm Binx AI, a focused assistant for chat and coding help.";
        }
        return "I understand: \"" + text + "\". This offline build can show chats and connect to a FastAPI server for live AI responses.";
    }

    private void addMessage(String text, boolean user) {
        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(16);
        bubble.setTextColor(user ? Color.WHITE : Color.parseColor("#EDF1FF"));
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        bubble.setBackgroundColor(user
                ? Color.parseColor("#6C63FF")
                : Color.parseColor("#1A2340"));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.width = Math.min(dp(280), getResources().getDisplayMetrics().widthPixels - dp(60));
        params.topMargin = dp(6);
        params.bottomMargin = dp(6);
        params.gravity = user ? Gravity.END : Gravity.START;
        bubble.setLayoutParams(params);
        messages.addView(bubble);

        scroller.post(new Runnable() {
            @Override
            public void run() {
                scroller.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
