package com.example.myapplication;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Lets the user pick a video and opens WhatsApp's share composer.
 * Bunny never sends the media silently; the user reviews and taps Send.
 */
public class BunnyWhatsAppVideoActivity extends Activity {
    private static final int PICK_VIDEO = 9042;
    private String caption = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        caption = getIntent().getStringExtra("caption");
        if (caption == null) caption = "";
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.setType("video/*");
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(pick, PICK_VIDEO);
        } catch (Exception e) {
            Toast.makeText(this, "Video picker उघडता आला नाही.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_VIDEO) return;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            Toast.makeText(this, "Video share cancel केला.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) { }
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("video/*");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        if (!caption.trim().isEmpty()) share.putExtra(Intent.EXTRA_TEXT, caption.trim());
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        share.setClipData(ClipData.newUri(getContentResolver(), "Bunny video", uri));
        try {
            share.setPackage("com.whatsapp");
            startActivity(share);
        } catch (Exception whatsappMissing) {
            share.setPackage(null);
            try {
                startActivity(Intent.createChooser(share, "Video WhatsApp किंवा दुसऱ्या app मध्ये share करा"));
            } catch (Exception e) {
                Toast.makeText(this, "Share composer उघडता आला नाही.", Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}