package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

/**
 * Reel hand-off helper. Lets the user select photos in Android's picker and
 * hand them to an installed video editor. Bunny does not encode MP4 locally yet.
 */
public class ReelMakerActivity extends Activity {
    private static final int PICK_IMAGES = 7101;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 48, 36, 36);
        root.setBackgroundColor(0xFF080D18);

        TextView title = new TextView(this);
        title.setText("🎬 Bunny Reel Studio");
        title.setTextColor(0xFFF4F6FF);
        title.setTextSize(25);
        title.setPadding(0, 0, 0, 20);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("एकापेक्षा जास्त फोटो निवडा. Bunny ते तुमच्या फोनवरील उपलब्ध video editor कडे पाठवेल.\n\nटीप: हा पहिला hand-off टप्पा आहे; Bunny स्वतः MP4 render किंवा Marathi voice/music mix करत नाही.");
        info.setTextColor(0xFFDCE4FF);
        info.setTextSize(16);
        info.setPadding(0, 0, 0, 28);
        root.addView(info);

        Button choose = new Button(this);
        choose.setText("फोटो निवडा आणि Reel Editor उघडा");
        choose.setAllCaps(false);
        root.addView(choose);
        choose.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.setType("image/*");
            pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(pick, PICK_IMAGES);
        });

        Button back = new Button(this);
        back.setText("परत Bunny");
        back.setAllCaps(false);
        root.addView(back);
        back.setOnClickListener(v -> finish());
        setContentView(root);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGES || resultCode != RESULT_OK || data == null) return;
        ArrayList<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++)
                uris.add(data.getClipData().getItemAt(i).getUri());
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) return;
        Intent send = new Intent(Intent.ACTION_SEND_MULTIPLE);
        send.setType("image/*");
        send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(send, "Reel बनवण्यासाठी editor निवडा"));
        } catch (Exception e) {
            Toast.makeText(this, "या फोटोंसाठी editor उपलब्ध नाही.", Toast.LENGTH_LONG).show();
        }
    }
}