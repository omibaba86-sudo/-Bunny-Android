package com.example.myapplication;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.ContentResolver;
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
import java.io.OutputStream;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

public class ReelMakerActivity extends Activity {
    private static final int PICK_IMAGES = 7101;
    private static final String PREFS = "bunny_daily_reel";
    private TextView status;
    private EditText topicInput;
    private final ArrayList<Uri> pickedImages = new ArrayList<>();
    private boolean rendering = false;
    private Uri lastGalleryUri;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36,42,36,36);
        root.setBackgroundColor(0xFF080D18);
        TextView title=new TextView(this); title.setText("🎬 Bunny Reel Studio"); title.setTextColor(0xFFF4F6FF); title.setTextSize(25); root.addView(title);
        TextView info=new TextView(this);
        info.setText("✨ Bunny topic वरून 18-sec vertical MP4 Reel बनवतो: animated story cards, Marathi emotional hooks, captions आणि CTA. CapCut/AI Reel app install नको. Gallery Movies/Bunny मध्ये export. Offline render animated cards आहे; actual generated footage/voice/music साठी configured AI backend लागतो.");
        info.setTextColor(0xFFDCE4FF); info.setTextSize(15); info.setPadding(0,16,0,18); root.addView(info);
        topicInput=new EditText(this); topicInput.setSingleLine(false); topicInput.setMinLines(2); topicInput.setHint("Reel चा विषय लिहा (उदा. एकतर्फी प्रेमाची गोष्ट)"); topicInput.setTextColor(0xFFFFFFFF); topicInput.setHintTextColor(0xFF9AA8C7); root.addView(topicInput);
        button("🚀 माझ्यासाठी Reel तयार कर (Auto MP4)",root).setOnClickListener(v->generateTopicReel());
        button("💘 Smart Reel Package + Free MP4",root).setOnClickListener(v->showSmartReelPackage());
        button("📲 Instagram वर Share latest Reel",root).setOnClickListener(v->shareLatestReel());
        button("🖼️ फोटो निवडा (1–10)",root).setOnClickListener(v->pickImages());
        button("🎞️ Instagram Reel (photos + cinematic text)",root).setOnClickListener(v->renderLocalReel());
        button("🆓 Topic Text Reel (Free MP4)",root).setOnClickListener(v->renderTextReel());
        button("HTTPS AI Reel Backend सेट करा (optional)",root).setOnClickListener(v->configureEndpoint());
        button("🌐 Optional: External AI footage generate",root).setOnClickListener(v->generateTopicReel());
        button("दररोज Auto-Reel सुरू करा",root).setOnClickListener(v->startDaily());
        button("Daily Auto-Reel बंद करा",root).setOnClickListener(v->{WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_periodic");WorkManager.getInstance(this).cancelUniqueWork("bunny_daily_reel_now");Toast.makeText(this,"Daily automation बंद केली.",Toast.LENGTH_LONG).show();updateStatus();});
        status=new TextView(this); status.setTextColor(0xFFDCE4FF); status.setTextSize(14); status.setPadding(0,16,0,24); root.addView(status);
        button("परत Bunny",root).setOnClickListener(v->finish());
        setContentView(root); updateStatus();
        if (getIntent().getBooleanExtra("BUNNY_CREATE_REEL_NOW", false)) {
            String incomingTopic = getIntent().getStringExtra("BUNNY_REEL_TOPIC");
            if (incomingTopic != null && incomingTopic.trim().length() >= 3) topicInput.setText(incomingTopic.trim());
            topicInput.post(this::generateTopicReel);
        }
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
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);Paint shade=new Paint();shade.setColor(0xAA080914);
            String topic=topicInput==null?"":topicInput.getText().toString().trim();if(topic.isEmpty())topic="काही भावना शब्दांत सांगता येत नाहीत…";
            Paint caption=new Paint(Paint.ANTI_ALIAS_FLAG);caption.setColor(0xFFFFFFFF);caption.setTextSize(42);caption.setTypeface(android.graphics.Typeface.create("sans-serif-medium",1));caption.setShadowLayer(5,2,3,0xFF000000);
            Paint accent=new Paint(Paint.ANTI_ALIAS_FLAG);accent.setColor(0xFFFFC2D9);accent.setTextSize(27);accent.setTypeface(android.graphics.Typeface.create("sans-serif",0));
            for(int frame=0;frame<FRAMES;frame++){
                int idx=Math.min(bitmaps.size()-1,(frame*bitmaps.size())/FRAMES);Bitmap b=bitmaps.get(idx);
                Canvas c=surface.lockCanvas(null);
                try{
                    c.drawColor(0xFF101522);
                    int bw=b.getWidth(),bh=b.getHeight();Rect src;
                    if((long)bw*H>(long)bh*W){int cw=(int)((long)bh*W/H);int left=(bw-cw)/2;src=new Rect(left,0,left+cw,bh);}else{int ch=(int)((long)bw*H/W);int top=(bh-ch)/2;src=new Rect(0,top,bw,top+ch);}
                    float pulse=1.02f+0.035f*(float)Math.sin(frame*0.035);float dw=W*pulse,dh=H*pulse;RectF dst=new RectF((W-dw)/2,(H-dh)/2,(W+dw)/2,(H+dh)/2);
                    c.drawBitmap(b,src,dst,p);c.drawRect(0,760,W,H,shade);
                    String[] parts=topic.split("\\s+");java.util.ArrayList<String> lines=new java.util.ArrayList<>();String line="";
                    for(String word:parts){String test=line.isEmpty()?word:line+" "+word;if(caption.measureText(test)>610&&!line.isEmpty()){lines.add(line);line=word;}else line=test;}if(!line.isEmpty())lines.add(line);
                    float ty=900-(lines.size()-1)*32;for(String ln:lines){c.drawText(ln,Math.max(42,(W-caption.measureText(ln))/2),ty,caption);ty+=64;}
                    c.drawText("♡  SAVE  •  SHARE  •  FEEL",180,1090,accent);c.drawText("BUNNY • YOUR STORY",205,1170,accent);
                }finally{surface.unlockCanvasAndPost(c);}
                try{Thread.sleep(1000/FPS);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new Exception("Render interrupted");}
            }
            mr.stop();
        }finally{
            for(Bitmap b:bitmaps)if(!b.isRecycled())b.recycle();surface.release();mr.release();
        }
    }

    // Copy rendered private MP4 into the public Movies/Bunny collection so Gallery/Instagram can see it.
    private Uri publishVideoToGallery(File source) throws Exception {
        if (android.os.Build.VERSION.SDK_INT < 29) throw new Exception("Public Gallery export requires Android 10+");
        ContentResolver resolver=getContentResolver();
        ContentValues values=new ContentValues();
        values.put(android.provider.MediaStore.Video.Media.DISPLAY_NAME,source.getName());
        values.put(android.provider.MediaStore.Video.Media.MIME_TYPE,"video/mp4");
        values.put(android.provider.MediaStore.Video.Media.RELATIVE_PATH,Environment.DIRECTORY_MOVIES+"/Bunny");
        values.put(android.provider.MediaStore.Video.Media.IS_PENDING,1);
        Uri uri=resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);
        if(uri==null) throw new Exception("Gallery MediaStore insert failed");
        try(InputStream in=new FileInputStream(source); OutputStream out=resolver.openOutputStream(uri)) {
            if(out==null) throw new Exception("Gallery output stream unavailable");
            byte[] buffer=new byte[8192]; int n; while((n=in.read(buffer))!=-1) out.write(buffer,0,n);
        } catch(Exception e) { resolver.delete(uri,null,null); throw e; }
        ContentValues done=new ContentValues();done.put(android.provider.MediaStore.Video.Media.IS_PENDING,0);resolver.update(uri,done,null,null);
        return uri;
    }

    private boolean endpointConfigured(){String e=getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint","");String t=getSharedPreferences(PREFS,MODE_PRIVATE).getString("api_token","");return e!=null&&e.startsWith("https://")&&e.length()>12&&t!=null&&t.length()>=24;}
    private Constraints networkConstraints(){return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();}
    private void configureEndpoint(){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(24,8,24,0);
        EditText urlInput=new EditText(this);urlInput.setSingleLine(true);urlInput.setHint("https://your-server.example/generate-daily-reel");urlInput.setText(getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint",""));form.addView(urlInput);
        EditText tokenInput=new EditText(this);tokenInput.setSingleLine(true);tokenInput.setHint("Bunny access token");tokenInput.setText(getSharedPreferences(PREFS,MODE_PRIVATE).getString("api_token",""));form.addView(tokenInput);
        new AlertDialog.Builder(this).setTitle("fal.ai Reel Backend").setMessage("Backend URL आणि access token टाक. fal API key फक्त server वर ठेव. एक generation: 6-sec vertical 480P clip; fal account मध्ये current price तपास.").setView(form).setPositiveButton("Save",(d,w)->{
            String url=urlInput.getText().toString().trim();String token=tokenInput.getText().toString().trim();
            if(!url.startsWith("https://")||url.length()<13){Toast.makeText(this,"Valid HTTPS URL आवश्यक.",Toast.LENGTH_LONG).show();return;}
            if(token.length()<24){Toast.makeText(this,"Access token किमान 24 characters असावा.",Toast.LENGTH_LONG).show();return;}
            getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("endpoint",url).putString("api_token",token).apply();
            Toast.makeText(this,"fal backend settings saved.",Toast.LENGTH_SHORT).show();updateStatus();
        }).setNegativeButton("Cancel",null).show();
    }
    private void generateTopicReel(){
        String topic=topicInput==null?"":topicInput.getText().toString().trim();
        if(topic.length()<3){Toast.makeText(this,"Reel चा विषय किमान 3 अक्षरांत लिही.",Toast.LENGTH_LONG).show();return;}
        // Do not silently substitute a text-card MP4 when the user asked for AI-generated footage.
        if(!endpointConfigured()){
            new AlertDialog.Builder(this).setTitle("AI Reel backend आवश्यक")
                    .setMessage("Bunny offline मध्ये animated text-card MP4 बनवू शकतो; cinematic moving scenes + Marathi voice/audio साठी सुरक्षित HTTPS AI-video backend connect करावा लागेल. API key थेट APK मध्ये ठेवू नका. Backend configure करा किंवा offline card reel वेगळी निवडा.")
                    .setPositiveButton("Configure backend",(d,w)->configureEndpoint())
                    .setNeutralButton("Offline card MP4",(d,w)->renderTextReel())
                    .setNegativeButton("Cancel",null).show();
            return;
        }
        androidx.work.Data input=new androidx.work.Data.Builder()
                .putString("topic",topic).putString("language","mr")
                .putString("style","recurring Bunny mascot avatar: cute premium anthropomorphic white bunny, soft cream-white fur, large warm brown expressive eyes, small pink nose, upright ears with blush-pink inner fur, rose-gold accent, pastel lavender jacket; keep same recognizable face, fur, ears, outfit and proportions in every shot; cinematic 3D animation, expressive acting, luxury detailed backgrounds, emotional viral short-form story")
                .putInt("duration_seconds",18).putString("aspect_ratio","9:16").build();
        OneTimeWorkRequest req=new OneTimeWorkRequest.Builder(DailyReelWorker.class).setInputData(input).setConstraints(networkConstraints()).build();
        WorkManager wm=WorkManager.getInstance(this);
        wm.enqueueUniqueWork("bunny_daily_reel_now",androidx.work.ExistingWorkPolicy.REPLACE,req);
        status.setText("Bunny AI Reel queued… 18-sec 9:16 cinematic scenes. Waiting for provider.");
        Toast.makeText(this,"Bunny AI Reel generation सुरू…",Toast.LENGTH_LONG).show();
        wm.getWorkInfoById(req.getId()).addListener(()->{
            try{
                androidx.work.WorkInfo info=wm.getWorkInfoById(req.getId()).get();
                if(info==null)return;
                androidx.work.WorkInfo.State state=info.getState();
                if(state==androidx.work.WorkInfo.State.SUCCEEDED){
                    status.setText("✅ AI Reel पूर्ण! Gallery → Movies/Bunny मध्ये MP4 तपास.");
                    Toast.makeText(this,"AI Reel Gallery मध्ये save झाली ❤️",Toast.LENGTH_LONG).show();
                    updateStatus();
                }else if(state==androidx.work.WorkInfo.State.FAILED){
                    status.setText("❌ AI provider ने Reel तयार केली नाही. Endpoint response/log तपासा; offline text-card auto fallback केलेला नाही.");
                    Toast.makeText(this,"Provider generation failed; Bunny ने fake AI video दाखवलेली नाही.",Toast.LENGTH_LONG).show();
                }else if(state==androidx.work.WorkInfo.State.CANCELLED){
                    status.setText("AI Reel generation cancelled.");
                }
            }catch(Exception e){
                status.setText("AI Reel status वाचता आला नाही: "+e.getClass().getSimpleName());
            }
        },command->new android.os.Handler(android.os.Looper.getMainLooper()).post(command));
    }

    // Offline/free creator: renders a vertical animated text-card reel without API or credits.
    private void renderTextReel(){
        if(rendering)return;
        String topic=topicInput==null?"":topicInput.getText().toString().trim();
        if(topic.length()<3){Toast.makeText(this,"Reel topic किमान 3 अक्षरांत लिही.",Toast.LENGTH_LONG).show();return;}
        rendering=true;status.setText("18-sec offline animated-card Reel render होत आहे… app foreground मध्ये ठेवा.");
        new Thread(()->{String result;try{
            File dir=new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES),"Bunny");if(!dir.exists()&&!dir.mkdirs())throw new Exception("Output folder create failed");
            File out=new File(dir,"BunnyFreeReel_"+System.currentTimeMillis()+".mp4");renderTextCard(out,topic);Uri gallery=publishVideoToGallery(out);
            lastGalleryUri=gallery; result="✅ FREE MP4 तयार आणि Gallery मध्ये save!\\n"+gallery+"\\nMovies/Bunny — no API/credits, silent.";
        }catch(Exception e){result="❌ Free render failed: "+e.getClass().getSimpleName()+" — "+e.getMessage();}
        final String msg=result;runOnUiThread(()->{rendering=false;status.setText(msg);Toast.makeText(this,msg.startsWith("✅")?"Free MP4 तयार":"Render failed",Toast.LENGTH_LONG).show();});}).start();
    }
    private void renderTextCard(File output,String topic)throws Exception{
        final int W=720,H=1280,FPS=24,FRAMES=432;
        MediaRecorder mr=new MediaRecorder();
        mr.setVideoSource(MediaRecorder.VideoSource.SURFACE);mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264);mr.setVideoSize(W,H);mr.setVideoFrameRate(FPS);
        mr.setVideoEncodingBitRate(3500000);mr.setOutputFile(output.getAbsolutePath());mr.prepare();
        Surface surface=mr.getSurface();mr.start();boolean stopped=false;
        String lower=topic.toLowerCase(java.util.Locale.ROOT);
        String[] headlines; String[] subtitles;
        if(lower.contains("एकतर्फी")||lower.contains("one sided")||lower.contains("heartbreak")||lower.contains("breakup")){
            headlines=new String[]{"ती online होती… 💔","Reply मात्र आला नाही…","तरी भावना खऱ्या होत्या…","तुझी story सांग ❤️"};
            subtitles=new String[]{topic,"वाट पाहणंही कधी कधी प्रेम असतं","स्वतःला हरवू नको…","Comment • Save • Share"};
        }else if(lower.contains("distance")||lower.contains("दूर")||lower.contains("long distance")){
            headlines=new String[]{"अंतर खूप आहे… ❤️","पण रोज मन भेटतं…","एक call पुरेसा असतो…","तुमची person कोण? 💌"};
            subtitles=new String[]{topic,"शहरं वेगळी, भावना नाही","त्या आवाजात घर वाटतं","Tag नको—मनापासून share कर"};
        }else if(lower.contains("couple")||lower.contains("romance")||lower.contains("जोडी")){
            headlines=new String[]{"एक छोटंसं smile… ❤️","आणि दिवस सुंदर झाला…","प्रेम moments मध्ये असतं…","तुमचा खास moment? 💌"};
            subtitles=new String[]{topic,"मोठ्या gifts पेक्षा छोटी काळजी","दररोज निवडलेलं प्रेम","Comment your memory"};
        }else{
            headlines=new String[]{"थांब… हे तुझ्यासाठी ❤️","मनातलं प्रत्येक वादळ कायम राहत नाही…","स्वतःची किंमत विसरू नकोस…","आज स्वतःला निवड ❤️"};
            subtitles=new String[]{"एक छोटी emotional story", "तुझं मनही ऐकून घे…","तू पुरेसा/पुरेशी आहेस","Save कर • share कर • स्वतःची काळजी घे"};
        }
        int[] bg={0xFF25152D,0xFF102832,0xFF321827,0xFF1B203A};
        try{
            Paint title=new Paint(Paint.ANTI_ALIAS_FLAG);title.setColor(0xFFFFFFFF);title.setTextSize(46);
            title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",1));title.setShadowLayer(7,2,3,0xFF000000);
            Paint sub=new Paint(Paint.ANTI_ALIAS_FLAG);sub.setColor(0xFFFFC5DA);sub.setTextSize(31);
            Paint brand=new Paint(Paint.ANTI_ALIAS_FLAG);brand.setColor(0xCCFFFFFF);brand.setTextSize(24);
            Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);glow.setColor(0x223FA9F5);
            for(int f=0;f<FRAMES;f++){
                int scene=Math.min(3,f/(FRAMES/4));Canvas c=surface.lockCanvas(null);
                try{
                    c.drawColor(bg[scene]);float pulse=1f+(float)Math.sin(f*0.025)*0.025f;
                    c.save();c.scale(pulse,pulse,W/2f,H/2f);c.drawCircle(360,250,270,glow);c.restore();
                    c.drawRoundRect(48,400,672,890,34,34,new Paint(){ {setColor(0x44101018);} });
                    drawWrapped(c,headlines[scene],title,80,570,560,66);
                    drawWrapped(c,subtitles[scene],sub,80,730,560,52);
                    c.drawText("♡  SAVE  •  SHARE  •  FEEL",170,1010,brand);
                    c.drawText("BUNNY REEL STUDIO",205,1150,brand);
                }finally{surface.unlockCanvasAndPost(c);}
                Thread.sleep(1000/FPS);
            }
            mr.stop();stopped=true;
        }finally{surface.release();mr.release();if(!stopped&&output.exists())output.delete();}
    }
    private void drawWrapped(Canvas canvas,String text,Paint paint,float x,float y,float maxWidth,float lineHeight){
        String[] words=text.split("\\s+");String line="";java.util.ArrayList<String> lines=new java.util.ArrayList<>();
        for(String word:words){String test=line.isEmpty()?word:line+" "+word;
            if(paint.measureText(test)>maxWidth&&!line.isEmpty()){lines.add(line);line=word;}else line=test;}
        if(!line.isEmpty())lines.add(line);float start=y-(lines.size()-1)*lineHeight/2f;
        for(String item:lines){canvas.drawText(item,Math.max(x,(720-paint.measureText(item))/2f),start,paint);start+=lineHeight;}
    }
    private String buildSmartReelPackage(String topic){
        String t=topic.toLowerCase(java.util.Locale.ROOT);
        String hook1="थांब… हे तुझ्यासाठी ❤️",hook2="काही भावना कधी सांगताच येत नाहीत…",hook3="ती online होती… पण माझ्यासाठी नव्हती 💔";
        String caption="काही भावना शब्दांत नाही… फक्त मनात राहतात. तुझी story comment कर ❤️";
        String tags="#RomanticReels #LoveShayari #HeartTouching #MarathiReels #OneSidedLove #CoupleReels #DilKiBaat";
        if(t.contains("break")||t.contains("heart")||t.contains("एकतर्फी")||t.contains("one sided")){
            hook1="ती online होती… पण माझ्यासाठी नव्हती 💔";hook2="ज्याची वाट पाहतो, तोच reply देत नाही…";hook3="एकतर्फी प्रेम इतकं शांत का असतं?";
            caption="Reply नाही आला… पण भावना खऱ्या होत्या 💔 तुझा अनुभव सांग.";
        }else if(t.contains("couple")||t.contains("जोडी")||t.contains("romance")){
            hook1="तिचं एक smile… आणि माझा पूर्ण दिवस ❤️";hook2="प्रेम मोठ्या गोष्टींत नसतं…";hook3="तुमच्या नात्यातली छोटीशी खास गोष्ट?";
            caption="छोट्या moments मध्येच मोठं प्रेम असतं ❤️ त्या special व्यक्तीला share कर.";
            tags="#CoupleReels #RomanticReels #LoveMoments #RelationshipGoals #MarathiReels #CuteCouple #Love";
        }else if(t.contains("long distance")||t.contains("दूर")||t.contains("distance")){
            hook1="दूर आहोत… पण मन रोज भेटतं ❤️";hook2="एक call, आणि सगळं ठीक वाटतं…";hook3="Distance प्रेम कमी करू शकतं का?";
            caption="अंतर फक्त शहरांचं… मनांचं नाही ❤️ तुमच्या person ला पाठव.";
        }
        return "BUNNY SMART ROMANTIC REEL PACKAGE\\nTOPIC: "+topic+
          "\\n\\n3 HOOK OPTIONS (0-3s):\\n1. "+hook1+"\\n2. "+hook2+"\\n3. "+hook3+
          "\\nSELECTED: "+hook1+
          "\\n\\n15-SECOND STORYBOARD (9:16):\\n0-3s | Close-up phone/eyes | "+hook1+
          "\\n3-6s | Rainy window, slow push-in | "+topic+
          "\\n6-11s | Quiet street / memory moment | भावना शब्दांत नाही…"+
          "\\n11-15s | Match-cut back to opening | तुझी story? Comment ❤️ (loop)"+
          "\\n\\nAI VISUAL PROMPT: 15-sec vertical 9:16 realistic cinematic romantic Indian short, "+topic+
          ", natural human expressions and skin texture, consistent character, subtle emotion, rainy-window reflections, soft blush pink and midnight blue practical lighting, slow gentle camera push-in, authentic location, clean composition, shallow depth of field, crisp 1080x1920, no artificial faces, no extra fingers, no text, no logos, no watermark; four connected shots and seamless loop."+
          "\\n\\nAUDIO: soft romantic piano/lo-fi, 72-84 BPM, restrained ambience; add a currently rising Instagram audio only after verifying it in Reels audio."+
          "\\n\\nCAPTION: "+caption+"\\nCTA: Comment your story / share with your person."+
          "\\nHASHTAGS: "+tags+
          "\\n\\nGROWTH ACTION: Publish a clear first-frame hook; reply thoughtfully to early comments; review watch time, saves, shares and follows after 24h."+
          "\\nTREND STATUS: Live trend/audio not verified in this offline package.";
    }
    private void showSmartReelPackage(){
        String topic=topicInput.getText().toString().trim();if(topic.length()<3){topic="एकतर्फी प्रेम";topicInput.setText(topic);}
        final String pack=buildSmartReelPackage(topic);
        new AlertDialog.Builder(this).setTitle("Bunny Smart Reel • "+topic).setMessage(pack)
          .setPositiveButton("Copy Complete Package",(d,w)->{
            ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Bunny Smart Reel Package",pack));
            Toast.makeText(this,"Complete storyboard, prompts, caption and tags copied!",Toast.LENGTH_LONG).show();
          }).setNeutralButton("Create 15-sec MP4",(d,w)->renderTextReel())
          .setNegativeButton("Close",null).show();
    }
    private Uri findLatestBunnyGalleryReel(){
        if(android.os.Build.VERSION.SDK_INT<29)return lastGalleryUri;
        String[] projection={android.provider.MediaStore.Video.Media._ID};
        String selection=android.provider.MediaStore.Video.Media.RELATIVE_PATH+"=?";
        String[] args={Environment.DIRECTORY_MOVIES+"/Bunny/"};
        try(android.database.Cursor cursor=getContentResolver().query(
                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,projection,selection,args,
                android.provider.MediaStore.Video.Media.DATE_ADDED+" DESC")){
            if(cursor!=null&&cursor.moveToFirst()){
                long id=cursor.getLong(cursor.getColumnIndexOrThrow(android.provider.MediaStore.Video.Media._ID));
                return Uri.withAppendedPath(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,String.valueOf(id));
            }
        }catch(Exception ignored){}
        return lastGalleryUri;
    }
    private void shareLatestReel(){
        Uri uri=findLatestBunnyGalleryReel();
        if(uri==null){Toast.makeText(this,"Movies/Bunny मध्ये Reel नाही. आधी generate कर भाऊ.",Toast.LENGTH_LONG).show();return;}
        lastGalleryUri=uri;
        Intent share=new Intent(Intent.ACTION_SEND);share.setType("video/mp4");share.putExtra(Intent.EXTRA_STREAM,uri);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        share.putExtra(Intent.EXTRA_TEXT,"Made with Bunny Reel Studio ❤️");
        startActivity(Intent.createChooser(share,"Share Reel to Instagram"));
    }
    private void generateNow(){generateTopicReel();}
    private void startDaily(){if(!endpointConfigured()){configureEndpoint();Toast.makeText(this,"Auto AI-Reel साठी HTTPS backend आवश्यक.",Toast.LENGTH_LONG).show();return;}PeriodicWorkRequest req=new PeriodicWorkRequest.Builder(DailyReelWorker.class,24,TimeUnit.HOURS).setConstraints(networkConstraints()).build();WorkManager.getInstance(this).enqueueUniquePeriodicWork("bunny_daily_reel_periodic",androidx.work.ExistingPeriodicWorkPolicy.UPDATE,req);Toast.makeText(this,"Daily schedule चालू.",Toast.LENGTH_LONG).show();updateStatus();}
    private void updateStatus(){if(status==null)return;String endpoint=getSharedPreferences(PREFS,MODE_PRIVATE).getString("endpoint","");long last=getSharedPreferences(PREFS,MODE_PRIVATE).getLong("last_success_ms",0);status.setText("Selected photos: "+pickedImages.size()+"\nLocal MP4: app Movies/Bunny folder\nfal.ai Backend: "+(endpointConfigured()?"Configured":"Not configured")+(last==0?"":"\nLast AI MP4: "+android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a",last))+"\nDaily AI schedule: 24h WorkManager (battery may delay).");}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode!=PICK_IMAGES||resultCode!=RESULT_OK||data==null)return;pickedImages.clear();try{if(data.getClipData()!=null){int n=Math.min(10,data.getClipData().getItemCount());for(int i=0;i<n;i++){Uri u=data.getClipData().getItemAt(i).getUri();getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);pickedImages.add(u);}}else if(data.getData()!=null){Uri u=data.getData();getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);pickedImages.add(u);}}catch(Exception ignored){}updateStatus();Toast.makeText(this,pickedImages.size()+" फोटो निवडले.",Toast.LENGTH_SHORT).show();}
}
