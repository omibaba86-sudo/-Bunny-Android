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
import androidx.work.OneTimeWorkRequest;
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
        title.setPadding(0,0,0,16); root.addView(title);
        TextView info = new TextView(this);
        info.setText("Bunny backend ला Marathi 9:16, 30-sec Reel generate करण्याची request देतो आणि तयार MP4 Movies/Bunny मध्ये save करतो. वास्तविक video-generation backend/provider URL आवश्यक आहे; केवळ app install केल्याने AI video engine उपलब्ध होत नाही.");
        info.setTextColor(0xFFDCE4FF); info.setTextSize(15); info.setPadding(0,0,0,18); root.addView(info);
        button("HTTPS Backend URL सेट करा",root).setOnClickListener(v -> configureEndpoint());
        button("🎬 आत्ताच Reel Generate करा",root).setOnClickListener(v -> generateNow());
        button("दररोज Auto-Reel सुरू करा",root).setOnClickListener(v -> startDaily());
        button("Daily Auto-Reel बंद करा",root).setOnClickListener(v -> {
            WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_periodic");
            WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_now");
            Toast.makeText(this,"Daily automation बंद केली.",Toast.LENGTH_LONG).show(); updateStatus();
        });
        status=new TextView(this); status.setTextColor(0xFFDCE4FF); status.setTextSize(14);
        status.setPadding(0,16,0,24); root.addView(status);
        button("Manual: फोटो निवडा आणि Editor उघडा",root).setOnClickListener(v -> {
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT); pick.setType("image/*");
            pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true); pick.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(pick,PICK_IMAGES);
        });
        button("परत Bunny",root).setOnClickListener(v -> finish());
        setContentView(root); updateStatus();
    }
    private Button button(String text,LinearLayout root){Button b=new Button(this);b.setText(text);b.setAllCaps(false);root.addView(b);return b;}
    private boolean endpointConfigured(){String e=getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint","");
        return e!=null && e.startsWith("https://") && e.length()>12;}
    private Constraints networkConstraints(){return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();}
    private void configureEndpoint(){
        EditText input=new EditText(this);input.setSingleLine(true);
        input.setHint("https://your-server.example/generate-daily-reel");
        input.setText(getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint",""));
        new AlertDialog.Builder(this).setTitle("Daily Reel Backend")
          .setMessage("Backend contract: POST JSON task=generate_daily_reel, language=mr, aspect_ratio=9:16, duration_seconds=30; response JSON must contain video_url (HTTPS MP4). API secrets backend वर ठेवा.")
          .setView(input).setPositiveButton("Save",(d,w)->{
            String url=input.getText().toString().trim();
            if(!url.startsWith("https://")||url.length()<13){Toast.makeText(this,"Valid HTTPS URL आवश्यक.",Toast.LENGTH_LONG).show();return;}
            getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("endpoint",url).apply();
            Toast.makeText(this,"Backend URL saved.",Toast.LENGTH_SHORT).show();updateStatus();
          }).setNegativeButton("Cancel",null).show();
    }
    private void generateNow(){
        if(!endpointConfigured()){configureEndpoint();Toast.makeText(this,"आधी backend URL सेट करा.",Toast.LENGTH_LONG).show();return;}
        OneTimeWorkRequest req=new OneTimeWorkRequest.Builder(DailyReelWorker.class).setConstraints(networkConstraints()).build();
        WorkManager.getInstance(this).enqueueUniqueWork("bunny_daily_reel_now",androidx.work.ExistingWorkPolicy.REPLACE,req);
        Toast.makeText(this,"Generation request queue केली. Backend complete झाल्यावर MP4 Movies/Bunny मध्ये save होईल.",Toast.LENGTH_LONG).show();
        updateStatus();
    }
    private void startDaily(){
        if(!endpointConfigured()){configureEndpoint();Toast.makeText(this,"आधी HTTPS generation backend URL सेट करा.",Toast.LENGTH_LONG).show();return;}
        PeriodicWorkRequest req=new PeriodicWorkRequest.Builder(DailyReelWorker.class,24,TimeUnit.HOURS)
          .setConstraints(networkConstraints()).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("bunny_daily_reel_periodic",androidx.work.ExistingPeriodicWorkPolicy.UPDATE,req);
        Toast.makeText(this,"Daily schedule चालू. पहिली reel लगेच हवी असल्यास Generate Now दाबा.",Toast.LENGTH_LONG).show();updateStatus();
    }
    private void updateStatus(){
        String endpoint=getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint","");
        long last=getSharedPreferences(PREFS,MODE_PRIVATE).getLong("last_success_ms",0);
        status.setText("Backend: "+(endpointConfigured()?"Configured":"Not configured")+
          "\nLast successful MP4: "+(last==0?"अजून नाही":android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a",last))+
          "\nDaily schedule: WorkManager 24h; Android battery policy exact clock-time guarantee देत नाही.\nOutput folder: Gallery / Movies / Bunny");
    }
    @Override protected void onResume(){super.onResume();if(status!=null)updateStatus();}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(requestCode!=PICK_IMAGES||resultCode!=RESULT_OK||data==null)return;
        ArrayList<Uri> uris=new ArrayList<>();
        if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}
        else if(data.getData()!=null)uris.add(data.getData());if(uris.isEmpty())return;
        Intent send=new Intent(Intent.ACTION_SEND_MULTIPLE);send.setType("image/*");
        send.putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris);send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivity(Intent.createChooser(send,"Reel बनवण्यासाठी editor निवडा"));}
        catch(Exception e){Toast.makeText(this,"या फोटोंसाठी editor उपलब्ध नाही.",Toast.LENGTH_LONG).show();}
    }
}