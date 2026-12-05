package com.example.myapplication;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.Calendar;

public class AdvancedControlActivity extends Activity {
    private ToolEngine engine;
    private LinearLayout root;
    private TextView status;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        engine = new ToolEngine(this);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28,24,28,28);
        root.setBackgroundColor(0xFF080D18);
        scroll.addView(root);
        setContentView(scroll);
        TextView title = new TextView(this);
        title.setText("🐰 BUNNY ADVANCED CONTROL\nDevice tools • privacy-first • native actions");
        title.setTextColor(0xFFF4F6FF); title.setTextSize(23); title.setPadding(0,0,0,18);
        root.addView(title);
        status = new TextView(this); status.setTextColor(0xFFB9C7E5); status.setTextSize(14);
        status.setText("Choose a tool. Sensitive actions open Android confirmation screens.");
        status.setPadding(12,12,12,16); root.addView(status);
        add("⚡ Full device diagnostics", () -> showResult("get_device_status"));
        add("🔋 Battery report", () -> showResult("get_battery"));
        add("💾 Storage report", () -> showResult("get_storage_status"));
        add("🌐 Network connectivity report", () -> showResult("get_network_status"));
        add("📶 Wi-Fi settings", () -> open(Settings.ACTION_WIFI_SETTINGS));
        add("🔵 Bluetooth settings", () -> open(Settings.ACTION_BLUETOOTH_SETTINGS));
        add("🔔 Bunny notification settings", () -> showResult("open_notification_settings"));
        add("⏱ Create timer", () -> timerDialog());
        add("📅 Create calendar event", () -> eventDialog());
        add("📤 Share text with another app", () -> shareDialog());
        add("📱 Open installed app", () -> appDialog());
        add("⚙️ Android system settings", () -> open(Settings.ACTION_SETTINGS));
        Button back = new Button(this); back.setText("← Back to Bunny"); back.setOnClickListener(v -> finish()); root.addView(back);
    }

    private void add(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(15);
        b.setTextColor(0xFFFFFFFF); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF263653));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin=10;
        root.addView(b,lp); b.setOnClickListener(v -> action.run());
    }
    private void showResult(String tool) {
        String result=engine.execute(tool,new JSONObject());
        status.setText(result);
        new AlertDialog.Builder(this).setTitle("Bunny report").setMessage(result).setPositiveButton("OK",null).show();
    }
    private void open(String action) { try { startActivity(new Intent(action)); } catch(Exception e) { Toast.makeText(this,"हे settings उपलब्ध नाहीत",Toast.LENGTH_SHORT).show(); } }
    private void timerDialog() {
        EditText minutes=new EditText(this); minutes.setHint("Minutes (1–1440)"); minutes.setInputType(2);
        new AlertDialog.Builder(this).setTitle("Timer duration").setView(minutes)
          .setPositiveButton("Open timer",(d,w)->{try {int m=Integer.parseInt(minutes.getText().toString()); if(m<1||m>1440) throw new Exception(); JSONObject a=new JSONObject();a.put("duration_seconds",m*60);a.put("label","Bunny timer");status.setText(engine.execute("set_timer",a));}catch(Exception e){Toast.makeText(this,"1 ते 1440 minutes द्या",Toast.LENGTH_SHORT).show();}})
          .setNegativeButton("Cancel",null).show();
    }
    private void eventDialog() {
        EditText title=new EditText(this); title.setHint("Event title");
        new AlertDialog.Builder(this).setTitle("Calendar event").setView(title)
          .setPositiveButton("Create draft",(d,w)->{try{long start=System.currentTimeMillis()+60000;JSONObject a=new JSONObject();a.put("title",title.getText().toString().trim());a.put("begin_time",start);a.put("end_time",start+3600000);status.setText(engine.execute("create_calendar_event",a));}catch(Exception e){status.setText("Calendar draft तयार करता आला नाही.");}})
          .setNegativeButton("Cancel",null).show();
    }
    private void shareDialog() {
        EditText text=new EditText(this);text.setHint("Text to share");
        new AlertDialog.Builder(this).setTitle("Share through apps").setView(text)
          .setPositiveButton("Choose app",(d,w)->{String s=text.getText().toString();if(!s.trim().isEmpty()){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,s);startActivity(Intent.createChooser(i,"Share with"));}})
          .setNegativeButton("Cancel",null).show();
    }
    private void appDialog() {
        EditText name=new EditText(this);name.setHint("App name (e.g. YouTube)");
        new AlertDialog.Builder(this).setTitle("Launch app").setView(name)
          .setPositiveButton("Open",(d,w)->{try{JSONObject a=new JSONObject();a.put("app_name",name.getText().toString());status.setText(engine.execute("open_app",a));}catch(Exception e){status.setText("App launch failed");}})
          .setNegativeButton("Cancel",null).show();
    }
}