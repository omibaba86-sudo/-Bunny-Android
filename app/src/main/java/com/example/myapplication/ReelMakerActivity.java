package com.example.myapplication;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

public class ReelMakerActivity extends Activity {
    private static final int PICK_IMAGES = 7101;
    private static final String PREFS = "bunny_daily_reel";
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 42, 36, 36);
        root.setBackgroundColor(0xFF080D18);

        TextView title = new TextView(this);
        title.setText("🎬 Bunny Reel Studio");
        title.setTextColor(0xFFF4F6FF); title.setTextSize(25);
        title.setPadding(0, 0, 0, 16); root.addView(title);

        TextView info = new TextView(this);
        info.setText("Daily Auto-Reel: Bunny दररोज backend कडून Marathi 9:16 Reel मागवेल आणि तयार MP4 Movies/Bunny मध्ये सेव्ह करेल. यासाठी तुमचा HTTPS generation backend आवश्यक आहे.");
        info.setTextColor(0xFFDCE4FF); info.setTextSize(15);
        info.setPadding(0, 0, 0, 18); root.addView(info);

        Button configure = button("HTTPS Backend URL सेट करा", root);
        configure.setOnClickListener(v -> configureEndpoint());
        Button schedule = button("दररोज Auto-Reel सुरू करा", root);
        schedule.setOnClickListener(v -> startDaily());
        Button stop = button("Daily Auto-Reel बंद करा", root);
        stop.setOnClickListener(v -> {
            WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel");
            WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_periodic");
            Toast.makeText(this, "Daily automation बंद केली.", Toast.LENGTH_LONG).show();
            updateStatus();
        });
        status = new TextView(this); status.setTextColor(0xFFDCE4FF);
        status.setTextSize(14); status.setPadding(0, 16, 0, 24); root.addView(status);
        Button choose = button("Manual: फोटो निवडा आणि Editor उघडा", root);
        choose.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.setType("image/*"); pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            pick.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(pick, PICK_IMAGES);
        });
        Button back = button("परत Bunny", root); back.setOnClickListener(v -> finish());
        setContentView(root); updateStatus();
    }

    private Button button(String text, LinearLayout root) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false); root.addView(b); return b;
    }

    private void configureEndpoint() {
        EditText input = new EditText(this); input.setSingleLine(true);
        input.setHint("https://your-server.example/generate-daily-reel");
        input.setText(getSharedPreferences(PREFS, MODE_PRIVATE).getString("endpoint", ""));
        new AlertDialog.Builder(this).setTitle("Daily Reel Backend")
                .setMessage("HTTPS endpoint. API keys app मध्ये/public repo मध्ये ठेवू नका; backend secrets वापरा.")
                .setView(input).setPositiveButton("Save", (d, w) -> {
                    String url = input.getText().toString().trim();
                    if (!url.startsWith("https://") || url.length() < 12) {
                        Toast.makeText(this, "Valid HTTPS URL आवश्यक आहे.", Toast.LENGTH_LONG).show(); return;
                    }
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("endpoint", url).apply();
                    Toast.makeText(this, "Backend URL saved.", Toast.LENGTH_SHORT).show(); updateStatus();
                }).setNegativeButton("Cancel", null).show();
    }

    private void startDaily() {
        String endpoint = getSharedPreferences(PREFS, MODE_PRIVATE).getString("endpoint", "");
        if (endpoint == null || !endpoint.startsWith("https://")) {
            configureEndpoint();
            Toast.makeText(this, "पहिले HTTPS backend URL सेट करा.", Toast.LENGTH_LONG).show(); return;
        }
        Constraints constraints = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(DailyReelWorker.class, 24, TimeUnit.HOURS)
                .setConstraints(constraints).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("bunny_daily_reel_periodic",
                androidx.work.ExistingPeriodicWorkPolicy.UPDATE, request);
        Toast.makeText(this, "Daily Auto-Reel schedule enabled (network required).", Toast.LENGTH_LONG).show();
        updateStatus();
    }

    private void updateStatus() {
        String endpoint = getSharedPreferences(PREFS, MODE_PRIVATE).getString("endpoint", "");
        long last = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("last_success_ms", 0);
        status.setText("Backend: " + ((endpoint != null && endpoint.startsWith("https://")) ? "Configured" : "Not configured")
                + "\\nLast successful MP4: " + (last == 0 ? "अजून नाही" : android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a", last))
                + "\\nSchedule: WorkManager 24-hour periodic (Android battery policy मुळे exact clock-time guarantee नाही).");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGES || resultCode != RESULT_OK || data == null) return;
        ArrayList<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
        } else if (data.getData() != null) uris.add(data.getData());
        if (uris.isEmpty()) return;
        Intent send = new Intent(Intent.ACTION_SEND_MULTIPLE); send.setType("image/*");
        send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris); send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(Intent.createChooser(send, "Reel बनवण्यासाठी editor निवडा")); }
        catch (Exception e) { Toast.makeText(this, "या फोटोंसाठी editor उपलब्ध नाही.", Toast.LENGTH_LONG).show(); }
    }
}
