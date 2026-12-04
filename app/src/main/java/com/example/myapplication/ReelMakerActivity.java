package com.example.myapplication;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Surface;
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
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

public class ReelMakerActivity extends Activity {
    private static final int PICK_IMAGES = 7101;
    private static final String PREFS = "bunny_daily_reel";
    private TextView status;
    private final ArrayList<Uri> pickedImages = new ArrayList<>();
    private boolean rendering = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36,42,36,36);
        root.setBackgroundColor(0xFF080D18);
        TextView title=new TextView(this); title.setText("🎬 Bunny Reel Studio"); title.setTextColor(0xFFF4F6FF); title.setTextSize(25); root.addView(title);
        TextView info=new TextView(this);
        info.setText("📱 Local Reel Maker: स्वतःचे 1–10 फोटो निवडा आणि Bunny त्यांना vertical 720×1280 MP4 slideshow मध्ये render करेल. 10 सेकंद, silent video. AI-generated motion/music साठी स्वतंत्र provider आवश्यक.");
        info.setTextColor(0xFFDCE4FF); info.setTextSize(15); info.setPadding(0,16,0,18); root.addView(info);
        button("🖼️ फोटो निवडा (1–10)",root).setOnClickListener(v->pickImages());
        button("🎞️ निवडलेल्या फोटोंपासून MP4 बनवा",root).setOnClickListener(v->renderLocalReel());
        button("HTTPS AI Reel Backend सेट करा (optional)",root).setOnClickListener(v->configureEndpoint());
        button("AI Backend Reel Generate करा",root).setOnClickListener(v->generateNow());
        button("दररोज Auto-Reel सुरू करा",root).setOnClickListener(v->startDaily());
        button("Daily Auto-Reel बंद करा",root).setOnClickListener(v->{WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_periodic");WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_now");Toast.makeText(this,"Daily automation बंद केली.",Toast.LENGTH_LONG).show();updateStatus();});
        status=new TextView(this); status.setTextColor(0xFFDCE4FF); status.setTextSize(14); status.setPadding(0,16,0,24); root.addView(status);
        button("परत Bunny",root).setOnClickListener(v->finish());
        setContentView(root); updateStatus();
    }
    private Button button(String text,LinearLayout root){Button b=new Button(this);b.setText(text);b.setAllCaps(false);root.addView(b);return b;}
    private void pickImages(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_IMAGES);
    }
    private void renderLocalReel(){
        if(rendering)return;
        if(pickedImages.isEmpty()){pickImages();Toast.makeText(this,"पहिले फोटो निवड भाऊ.",Toast.LENGTH_LONG).show();return;}
        rendering=true; status.setText("MP4 render होत आहे… फोन लॉक करू नको.");
        new Thread(()->{
            String result;
            try{
                File dir=new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES),"Bunny");
                if(!dir.exists()&&!dir.mkdirs())throw new Exception("Output folder तयार झाला नाही");
                File out=new File(dir,"BunnyReel_"+System.currentTimeMillis()+".mp4");
                renderSlideshow(out);
                result="✅ MP4 तयार!\n"+out.getAbsolutePath()+"\n10-sec vertical slideshow (silent).";
            }catch(Exception e){result="❌ Reel render failed: "+e.getClass().getSimpleName()+" — "+e.getMessage();}
            final String msg=result;runOnUiThread(()->{rendering=false;status.setText(msg);Toast.makeText(this,msg.startsWith("✅")?"MP4 तयार झाला":"Render failed",Toast.LENGTH_LONG).show();});
        }).start();
    }
    private void renderSlideshow(File output)throws Exception{
        final int W=720,H=1280,FPS=24,FRAMES=240;
        MediaRecorder mr=new MediaRecorder();
        mr.setVideoSource(MediaRecorder.VideoSource.SURFACE);mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264);mr.setVideoSize(W,H);mr.setVideoFrameRate(FPS);mr.setVideoEncodingBitRate(3500000);mr.setOutputFile(output.getAbsolutePath());mr.prepare();
        Surface surface=mr.getSurface();mr.start();
        ArrayList<Bitmap> bitmaps=new ArrayList<>();
        try{
            for(Uri u:pickedImages){InputStream in=getContentResolver().openInputStream(u);Bitmap b=BitmapFactory.decodeStream(in);if(in!=null)in.close();if(b!=null)bitmaps.add(b);}
            if(bitmaps.isEmpty())throw new Exception("फोटो decode झाले नाहीत");
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);Paint shade=new Paint();shade.setColor(0x99000000);
            for(int frame=0;frame<FRAMES;frame++){
                int idx=Math.min(bitmaps.size()-1,(frame*bitmaps.size())/FRAMES);Bitmap b=bitmaps.get(idx);
                Canvas c=surface.lockCanvas(null);
                try{
                    c.drawColor(0xFF101522);
                    float scale=Math.max((float)W/b.getWidth(),(float)H/b.getHeight());int sw=(int)(b.getWidth()*scale),sh=(int)(b.getHeight()*scale);
                    Rect src=new Rect(Math.max(0,(sw-W)/2),Math.max(0,(sh-H)/2),Math.min(sw,(sw+W)/2),Math.min(sh,(sh+H)/2));
                    RectF dst=new RectF(0,0,W,H);c.save();c.scale((float)W/src.width(),(float)H/src.height());c.drawBitmap(b,src,new RectF(0,0,src.width(),src.height()),p);c.restore();
                    c.drawRect(0,H-180,W,H,shade);Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);text.setColor(0xFFFFFFFF);text.setTextSize(42);text.setTypeface(android.graphics.Typeface.create("sans-serif-medium",1));c.drawText("BUNNY REELS",48,H-85,text);text.setTextSize(24);c.drawText("Made with Bunny AI",48,H-42,text);
                }finally{surface.unlockCanvasAndPost(c);}
                try{Thread.sleep(1000/FPS);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new Exception("Render interrupted");}
            }
            mr.stop();
        }finally{
            for(Bitmap b:bitmaps)if(!b.isRecycled())b.recycle();surface.release();mr.release();
        }
    }
    private boolean endpointConfigured(){String e=getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint","");return e!=null&&e.startsWith("https://")&&e.length()>12;}
    private Constraints networkConstraints(){return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();}
    private void configureEndpoint(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("https://your-server.example/generate-daily-reel");input.setText(getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint",""));new AlertDialog.Builder(this).setTitle("AI Reel Backend").setMessage("POST task=generate_daily_reel, language=mr, aspect_ratio=9:16, duration_seconds=30; JSON response video_url (HTTPS MP4). Provider/API key server वरच ठेवा.").setView(input).setPositiveButton("Save",(d,w)->{String url=input.getText().toString().trim();if(!url.startsWith("https://")||url.length()<13){Toast.makeText(this,"Valid HTTPS URL आवश्यक.",Toast.LENGTH_LONG).show();return;}getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("endpoint",url).apply();Toast.makeText(this,"Backend URL saved.",Toast.LENGTH_SHORT).show();updateStatus();}).setNegativeButton("Cancel",null).show();}
    private void generateNow(){if(!endpointConfigured()){configureEndpoint();Toast.makeText(this,"AI backend नसल्यास local photo-to-MP4 वापर.",Toast.LENGTH_LONG).show();return;}OneTimeWorkRequest req=new OneTimeWorkRequest.Builder(DailyReelWorker.class).setConstraints(networkConstraints()).build();WorkManager.getInstance(this).enqueueUniqueWork("bunny_daily_reel_now",androidx.work.ExistingWorkPolicy.REPLACE,req);Toast.makeText(this,"AI generation request queue केली.",Toast.LENGTH_LONG).show();updateStatus();}
    private void startDaily(){if(!endpointConfigured()){configureEndpoint();Toast.makeText(this,"Auto AI-Reel साठी HTTPS backend आवश्यक.",Toast.LENGTH_LONG).show();return;}PeriodicWorkRequest req=new PeriodicWorkRequest.Builder(DailyReelWorker.class,24,TimeUnit.HOURS).setConstraints(networkConstraints()).build();WorkManager.getInstance(this).enqueueUniquePeriodicWork("bunny_daily_reel_periodic",androidx.work.ExistingPeriodicWorkPolicy.UPDATE,req);Toast.makeText(this,"Daily schedule चालू.",Toast.LENGTH_LONG).show();updateStatus();}
    private void updateStatus(){if(status==null)return;String endpoint=getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint","");long last=getSharedPreferences(PREFS,MODE_PRIVATE).getLong("last_success_ms",0);status.setText("Selected photos: "+pickedImages.size()+"\nLocal MP4: app Movies/Bunny folder\nAI Backend: "+(endpointConfigured()?"Configured":"Not configured")+(last==0?"":"\nLast AI MP4: "+android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a",last))+"\nDaily AI schedule: 24h WorkManager (battery may delay).");}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode!=PICK_IMAGES||resultCode!=RESULT_OK||data==null)return;pickedImages.clear();try{if(data.getClipData()!=null){int n=Math.min(10,data.getClipData().getItemCount());for(int i=0;i<n;i++){Uri u=data.getClipData().getItemAt(i).getUri();getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);pickedImages.add(u);}}else if(data.getData()!=null){Uri u=data.getData();getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);pickedImages.add(u);}}catch(Exception ignored){}updateStatus();Toast.makeText(this,pickedImages.size()+" फोटो निवडले.",Toast.LENGTH_SHORT).show();}
}
