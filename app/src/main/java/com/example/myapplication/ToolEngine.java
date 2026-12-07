package com.example.myapplication;

import android.Manifest;
import android.content.Context;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.provider.CalendarContract;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.StatFs;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.ContactsContract;
import android.provider.Settings;

import androidx.core.content.ContextCompat;


import org.json.JSONObject;
import org.json.JSONArray;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import java.util.List;
import java.util.Locale;

public class ToolEngine {

    private final Context context;

    public ToolEngine(Context context) {
        this.context = context;
    }

    // ============================================================
    // MAIN TOOL ROUTER
    // ============================================================

    public String execute(String tool, JSONObject args) {

        try {

            if (tool == null || tool.trim().isEmpty()) {
                return "Bunny ला कोणता action करायचा ते समजलं नाही.";
            }

            if (args == null) {
                args = new JSONObject();
            }

            switch (tool) {

                case "market_quote":
                case "stock_quote":
                case "share_quote":
                case "crypto_quote":
                    return marketQuote(args);

                case "open_settings":
                case "open_system_settings":
                    return openSettings(args);

                case "open_app":
                    return openApp(args);

                case "open_app_settings":
                    return openAppSettings(args);

                case "open_notification_settings":
                    return openNotificationSettings();

                case "set_alarm":
                    return setAlarm(args);

                case "call_contact":
                    return callContact(args);

                case "set_volume":
                    return setVolume(args);

                case "get_current_time":
                case "get_date_time":
                    return getCurrentDateTime();

                case "get_battery":
                    return getBatteryStatus();

                case "get_device_status":
                case "system_diagnostics":
                    return getDeviceStatus();

                case "get_storage_status":
                case "storage_diagnostics":
                    return getStorageStatus();
                case "get_network_status":
                case "network_diagnostics": return getNetworkStatus();
                case "set_timer":
                case "create_timer": return setTimer(args);
                case "create_calendar_event":
                case "add_calendar_event": return createCalendarEvent(args);
                case "share_text":
                case "share_content": return shareText(args);

                case "web_search":
                case "search_web":
                    return searchWeb(args);

                case "open_website":
                case "open_url":
                    return openWebsite(args);

                case "search_maps":
                case "navigate":
                    return searchMaps(args);

                case "send_sms":
                case "send_message":
                    return composeSms(args);

                case "whatsapp_share_video":\n                    return shareWhatsAppVideo(args);\n\n                case "whatsapp_message":
                case "whatsapp":
                case "send_whatsapp":
                case "open_whatsapp_chat":
                    return composeWhatsApp(args);

                default:
                    return "हा action Bunny मध्ये अजून उपलब्ध नाही.";
            }

        } catch (Exception e) {

            return "Action execute करता आला नाही: "
                    + safeMessage(e);
        }
    }



    // Live market lookup: CoinGecko public API for crypto; Yahoo Finance chart endpoint for NSE/BSE/US symbols.
    private String marketQuote(JSONObject args) {
        String symbol = args.optString("symbol", args.optString("ticker", args.optString("coin", ""))).trim();
        String type = args.optString("asset_type", args.optString("market", "auto")).toLowerCase(Locale.ROOT);
        if (symbol.isEmpty()) return "Market quote साठी symbol द्या (उदा. BTC, RELIANCE.NS, TCS.NS, ^NSEI).";
        HttpURLConnection connection = null;
        try {
            String upper = symbol.toUpperCase(Locale.ROOT).replace(" ", "");
            boolean knownCrypto = java.util.Arrays.asList("BTC","ETH","SOL","XRP","DOGE","ADA","BNB","TRX","TON","AVAX","LINK","DOT","LTC","BCH","SHIB").contains(upper);
            boolean crypto = type.contains("crypto") || (!symbol.contains(".") && !symbol.startsWith("^") && knownCrypto);
            String endpoint;
            if (crypto) {
                String id = symbol.toLowerCase(Locale.ROOT);
                switch (upper) {
                    case "BTC": id = "bitcoin"; break; case "ETH": id = "ethereum"; break;
                    case "SOL": id = "solana"; break; case "XRP": id = "ripple"; break;
                    case "DOGE": id = "dogecoin"; break; case "ADA": id = "cardano"; break;
                    case "BNB": id = "binancecoin"; break; case "TRX": id = "tron"; break;
                    case "TON": id = "the-open-network"; break; case "AVAX": id = "avalanche-2"; break;
                    case "LINK": id = "chainlink"; break; case "DOT": id = "polkadot"; break;
                    case "LTC": id = "litecoin"; break; case "BCH": id = "bitcoin-cash"; break;
                    case "SHIB": id = "shiba-inu"; break;
                }
                endpoint = "https://api.coingecko.com/api/v3/simple/price?ids=" + Uri.encode(id)
                        + "&vs_currencies=inr,usd&include_24hr_change=true";
            } else {
                String ticker = upper;
                if (ticker.equals("NIFTY") || ticker.equals("NIFTY50")) ticker = "^NSEI";
                else if (ticker.equals("SENSEX")) ticker = "^BSESN";
                else if (ticker.equals("BANKNIFTY") || ticker.equals("NIFTYBANK")) ticker = "^NSEBANK";
                else if (ticker.equals("FINNIFTY")) ticker = "^NSEFIN";
                else if (ticker.equals("RELIANCE")) ticker = "RELIANCE.NS";
                else if (ticker.equals("TCS")) ticker = "TCS.NS";
                else if (ticker.equals("INFY") || ticker.equals("INFOSYS")) ticker = "INFY.NS";
                else if (ticker.equals("HDFCBANK")) ticker = "HDFCBANK.NS";
                else if (ticker.equals("ICICIBANK")) ticker = "ICICIBANK.NS";
                else if (ticker.equals("SBIN") || ticker.equals("SBI")) ticker = "SBIN.NS";
                else if (ticker.equals("ITC")) ticker = "ITC.NS";
                else if (ticker.equals("LT") || ticker.equals("LARSEN")) ticker = "LT.NS";
                else if (ticker.equals("WIPRO")) ticker = "WIPRO.NS";
                else if (ticker.equals("BHARTIARTL") || ticker.equals("AIRTEL")) ticker = "BHARTIARTL.NS";
                else if (ticker.equals("TATAMOTORS")) ticker = "TATAMOTORS.NS";
                else if (ticker.equals("MARUTI")) ticker = "MARUTI.NS";
                else if (ticker.equals("ADANIENT")) ticker = "ADANIENT.NS";
                else if (ticker.equals("ADANIPORTS")) ticker = "ADANIPORTS.NS";
                else if (!ticker.startsWith("^") && !ticker.contains(".") && !ticker.matches("\\d+")) ticker += ".NS";
                endpoint = "https://query1.finance.yahoo.com/v8/finance/chart/" + Uri.encode(ticker)
                        + "?range=5d&interval=1d";
            }
            URL url = new URL(endpoint);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET"); connection.setConnectTimeout(12000); connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 BunnyAndroid/1.3");
            int code = connection.getResponseCode();
            if (code != 200) return "Live market API ने HTTP " + code + " दिला. थोड्या वेळाने retry करा; मी stale quote बनवणार नाही.";
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder body = new StringBuilder(); String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            JSONObject root = new JSONObject(body.toString());
            if (crypto) {
                JSONObject coin = root.optJSONObject(symbol.toLowerCase(Locale.ROOT));
                if (coin == null) {
                    String id = symbol.equalsIgnoreCase("BTC") ? "bitcoin" : symbol.equalsIgnoreCase("ETH") ? "ethereum" : symbol.toLowerCase(Locale.ROOT);
                    coin = root.optJSONObject(id);
                }
                if (coin == null) return "CoinGecko ने " + symbol + " साठी quote दिला नाही. coin ID वापरून पुन्हा विचारा.";
                return "LIVE CRYPTO • " + symbol.toUpperCase(Locale.ROOT) + "\nINR ₹" + coin.optDouble("inr", 0)
                        + " • USD $" + coin.optDouble("usd", 0) + "\n24h change: "
                        + String.format(Locale.US, "%.2f%%", coin.optDouble("inr_24h_change", coin.optDouble("usd_24h_change", 0)))
                        + "\nSource: CoinGecko public API. Fetch timestamp: " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new java.util.Date());
            }
            JSONObject chart = root.optJSONObject("chart");
            JSONArray results = chart == null ? null : chart.optJSONArray("result");
            JSONObject result = results == null ? null : results.optJSONObject(0);
            if (result == null) return "Yahoo Finance कडून " + symbol + " साठी market data नाही.";
            JSONObject meta = result.optJSONObject("meta");
            JSONObject indicators = result.optJSONObject("indicators");
            JSONArray quoteArr = indicators == null ? null : indicators.optJSONArray("quote");
            JSONObject quote = quoteArr == null ? null : quoteArr.optJSONObject(0);
            JSONArray closes = quote == null ? null : quote.optJSONArray("close");
            double last = meta == null ? 0 : meta.optDouble("regularMarketPrice", 0);
            double prev = meta == null ? 0 : meta.optDouble("chartPreviousClose", 0);
            if (last <= 0 && closes != null) for (int i=closes.length()-1;i>=0;i--) if (!closes.isNull(i)) { last=closes.optDouble(i); break; }
            if (prev <= 0 && closes != null) for (int i=0;i<closes.length();i++) if (!closes.isNull(i)) { prev=closes.optDouble(i); break; }
            if (last <= 0) return "Yahoo Finance quote रिकामा आहे. Symbol तपासा.";
            double change = prev > 0 ? (last-prev)*100.0/prev : 0;
            String currency = meta == null ? "INR" : meta.optString("currency", "INR");
            return "LIVE/RECENT MARKET • " + (meta == null ? symbol : meta.optString("symbol", symbol))
                    + "\nPrice: " + currency + " " + last + "\nChange vs previous close: " + String.format(Locale.US, "%.2f%%", change)
                    + "\nSource: Yahoo Finance chart endpoint. Market may be closed; quote timestamp is provider's latest.";
        } catch (Exception e) {
            return "Market quote fetch अपयशी: " + safeMessage(e);
        } finally { if (connection != null) connection.disconnect(); }
    }

    private String openNotificationSettings() {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName());
            } else {
                intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + context.getPackageName()));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return "Bunny च्या Notification Settings उघडत आहे; परवानगी तुम्ही review करा.";
        } catch (Exception e) {
            return "Notification Settings उघडता आली नाही: " + safeMessage(e);
        }
    }

    private String openAppSettings(JSONObject args) {
        String packageName = args.optString("package_name", "").trim();
        if (packageName.isEmpty() || !packageName.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) {
            return "App settings साठी valid package_name द्या (उदा. com.whatsapp).";
        }
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return packageName + " ची Android App Settings उघडत आहे; बदल तुम्ही review करून करा.";
        } catch (Exception e) {
            return "App Settings उघडता आली नाही: " + safeMessage(e);
        }
    }

    private String getCurrentDateTime() {
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat(
                "EEEE, dd MMMM yyyy • HH:mm:ss z", Locale.getDefault());
        format.setTimeZone(java.util.TimeZone.getDefault());
        return "फोनचा स्थानिक वेळ: " + format.format(new java.util.Date())
                + "\nTimezone: " + java.util.TimeZone.getDefault().getID();
    }

    // ============================================================
    // SETTINGS
    // ============================================================

    private String openSettings(JSONObject args) {
        try {
            String category=args.optString("category","general").toLowerCase(Locale.ROOT); String action;
            switch(category) { case "wifi": action=Settings.ACTION_WIFI_SETTINGS; break; case "bluetooth": action=Settings.ACTION_BLUETOOTH_SETTINGS; break; case "location": action=Settings.ACTION_LOCATION_SOURCE_SETTINGS; break; case "display": action=Settings.ACTION_DISPLAY_SETTINGS; break; case "sound": action=Settings.ACTION_SOUND_SETTINGS; break; case "battery": action=Settings.ACTION_BATTERY_SAVER_SETTINGS; break; case "apps": action=Settings.ACTION_APPLICATION_SETTINGS; break; case "date_time": action=Settings.ACTION_DATE_SETTINGS; break; case "accessibility": action=Settings.ACTION_ACCESSIBILITY_SETTINGS; break; case "security": action=Settings.ACTION_SECURITY_SETTINGS; break; default: action=Settings.ACTION_SETTINGS; }
            Intent intent = new Intent(action);

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
            );

            context.startActivity(intent);

            return "Settings उघडले.";

        } catch (Exception e) {

            return "Settings उघडता आली नाही.";
        }
    }


    private String setTimer(JSONObject args) {
        int seconds=args.optInt("duration_seconds",args.optInt("seconds",-1));
        if(seconds<1||seconds>86400)return "Timer duration must be 1..86400 seconds.";
        try { Intent i=new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH,seconds).putExtra(AlarmClock.EXTRA_MESSAGE,args.optString("label","Bunny Timer")).putExtra(AlarmClock.EXTRA_SKIP_UI,false).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(i); return "Clock timer opened; review and press Start."; } catch(Exception e){return "Timer could not open: "+safeMessage(e);}
    }
    private String createCalendarEvent(JSONObject args) {
        String title=args.optString("title","").trim(); long begin=args.optLong("begin_time",0), end=args.optLong("end_time",0);
        if(title.isEmpty()||begin<=0||end<=begin)return "Calendar requires title and begin_time/end_time epoch milliseconds.";
        try { Intent i=new Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI).putExtra(CalendarContract.Events.TITLE,title).putExtra(CalendarContract.Events.DESCRIPTION,args.optString("description","")).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin).putExtra(CalendarContract.EXTRA_EVENT_END_TIME,end).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(i); return "Calendar draft opened; review and Save."; } catch(Exception e){return "Calendar failed: "+safeMessage(e);}
    }
    private String shareText(JSONObject args) {
        String body=args.optString("text",args.optString("message","")).trim(); if(body.isEmpty())return "Text missing.";
        try { Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,body); Intent chooser=Intent.createChooser(send,"Share with"); chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(chooser); return "Android share chooser opened; confirm in selected app."; } catch(Exception e){return "Share failed: "+safeMessage(e);}
    }
    private String getNetworkStatus() {
        try { ConnectivityManager cm=(ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE); if(cm==null)return "Network service unavailable."; if(Build.VERSION.SDK_INT<23){ android.net.NetworkInfo ni=cm.getActiveNetworkInfo(); return ni!=null&&ni.isConnected()?"Connected network type="+ni.getType()+".":"No active network."; } Network n=cm.getActiveNetwork(); if(n==null)return "No active network."; NetworkCapabilities c=cm.getNetworkCapabilities(n); if(c==null)return "Network connected; capabilities unavailable."; String type=c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Mobile data":c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)?"Ethernet":"Other"; return "Active network: "+type+", internet="+c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)+", validated="+c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)+". No SSID/IP collected."; } catch(Exception e){return "Network diagnostics failed: "+safeMessage(e);}
    }

    // ============================================================
    // OPEN APP
    // ============================================================

    private String openApp(JSONObject args) {

        String requestedName =
                args.optString(
                        "app_name",
                        ""
                ).trim();

        if (requestedName.isEmpty()) {
            return "कोणता app उघडायचा ते समजलं नाही.";
        }

        PackageManager pm =
                context.getPackageManager();


        // --------------------------------------------------------
        // Known apps
        // --------------------------------------------------------

        String knownPackage =
                getKnownPackage(requestedName);

        if (!knownPackage.isEmpty()) {

            try {

                Intent knownIntent =
                        pm.getLaunchIntentForPackage(
                                knownPackage
                        );

                if (knownIntent != null) {

                    knownIntent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                    );

                    context.startActivity(
                            knownIntent
                    );

                    return requestedName +
                            " उघडत आहे.";
                }

            } catch (Exception ignored) {
            }
        }


        // --------------------------------------------------------
        // Search installed apps
        // --------------------------------------------------------

        try {

            Intent launcherIntent =
                    new Intent(
                            Intent.ACTION_MAIN,
                            null
                    );

            launcherIntent.addCategory(
                    Intent.CATEGORY_LAUNCHER
            );

            List<android.content.pm.ResolveInfo> apps =
                    pm.queryIntentActivities(
                            launcherIntent,
                            PackageManager.MATCH_ALL
                    );

            String target =
                    normalizeAppName(
                            requestedName
                    );

            android.content.pm.ResolveInfo bestMatch =
                    null;

            int bestScore = 0;


            for (
                    android.content.pm.ResolveInfo info
                    : apps
            ) {

                if (
                        info == null ||
                        info.activityInfo == null
                ) {
                    continue;
                }


                String label =
                        info.loadLabel(pm)
                                .toString();


                String normalizedLabel =
                        normalizeAppName(label);


                String packageName =
                        info.activityInfo.packageName;


                String normalizedPackage =
                        normalizeAppName(packageName);


                int score =
                        calculateAppMatchScore(
                                target,
                                normalizedLabel,
                                normalizedPackage
                        );


                if (score > bestScore) {

                    bestScore = score;
                    bestMatch = info;
                }
            }


            if (
                    bestMatch != null &&
                    bestScore >= 50
            ) {

                Intent launchIntent =
                        new Intent(
                                Intent.ACTION_MAIN
                        );

                launchIntent.addCategory(
                        Intent.CATEGORY_LAUNCHER
                );

                launchIntent.setClassName(
                        bestMatch.activityInfo.packageName,
                        bestMatch.activityInfo.name
                );

                launchIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                );

                context.startActivity(
                        launchIntent
                );

                String label =
                        bestMatch
                                .loadLabel(pm)
                                .toString();

                return label +
                        " उघडत आहे.";
            }

        } catch (Exception ignored) {
        }


        return requestedName +
                " अॅप सापडलं नाही.";
    }


    // ============================================================
    // KNOWN APP PACKAGES
    // ============================================================

    private String getKnownPackage(
            String appName
    ) {

        String value =
                normalizeAppName(appName);


        if (containsAny(
                value,
                "youtube",
                "यूट्यूब",
                "youtube com"
        )) {

            return "com.google.android.youtube";
        }


        if (containsAny(
                value,
                "whatsapp",
                "व्हाट्सअप",
                "व्हॉट्सअप",
                "व्हॉट्सअॅप",
                "whats app"
        )) {

            return "com.whatsapp";
        }


        if (containsAny(
                value,
                "instagram",
                "इंस्टाग्राम"
        )) {

            return "com.instagram.android";
        }


        if (containsAny(
                value,
                "chrome",
                "क्रोम",
                "google chrome"
        )) {

            return "com.android.chrome";
        }


        if (containsAny(
                value,
                "calculator",
                "calc",
                "कॅल्क्युलेटर",
                "गणक"
        )) {

            String[] packages = {

                    "com.google.android.calculator",

                    "com.motorola.calculator2",

                    "com.android.calculator2"
            };


            PackageManager pm =
                    context.getPackageManager();


            for (String pkg : packages) {

                try {

                    if (
                            pm.getLaunchIntentForPackage(
                                    pkg
                            ) != null
                    ) {

                        return pkg;
                    }

                } catch (Exception ignored) {
                }
            }
        }


        return "";
    }


    // ============================================================
    // APP MATCH SCORE
    // ============================================================

    private int calculateAppMatchScore(
            String target,
            String label,
            String packageName
    ) {

        if (target.isEmpty()) {
            return 0;
        }


        if (label.equals(target)) {
            return 100;
        }


        if (label.startsWith(target)) {
            return 90;
        }


        if (label.contains(target)) {
            return 80;
        }


        if (
                target.contains(label) &&
                label.length() >= 3
        ) {

            return 75;
        }


        if (packageName.contains(target)) {
            return 60;
        }


        String[] targetWords =
                target.split(" ");


        int matchedWords = 0;


        for (String word : targetWords) {

            if (word.length() < 2) {
                continue;
            }


            if (
                    label.contains(word) ||
                    packageName.contains(word)
            ) {

                matchedWords++;
            }
        }


        if (matchedWords > 0) {

            return 50 +
                    Math.min(
                            matchedWords * 5,
                            20
                    );
        }


        return 0;
    }


    // ============================================================
    // ALARM
    // ============================================================

    private String setAlarm(
            JSONObject args
    ) {

        try {

            int hour =
                    args.getInt("hour");


            int minute =
                    args.getInt("minute");


            String label =
                    args.optString(
                            "label",
                            "Bunny Alarm"
                    );


            // ----------------------------------------------------
            // Validate time
            // ----------------------------------------------------

            if (hour < 0 || hour > 23) {

                return "Alarm ची hour चुकीची आहे.";
            }


            if (minute < 0 || minute > 59) {

                return "Alarm चे minutes चुकीचे आहेत.";
            }


            // ----------------------------------------------------
            // Create alarm intent
            // ----------------------------------------------------

            Intent alarmIntent =
                    new Intent(
                            AlarmClock.ACTION_SET_ALARM
                    );


            alarmIntent.putExtra(
                    AlarmClock.EXTRA_HOUR,
                    hour
            );


            alarmIntent.putExtra(
                    AlarmClock.EXTRA_MINUTES,
                    minute
            );


            alarmIntent.putExtra(
                    AlarmClock.EXTRA_MESSAGE,
                    label
            );


            /*
             * IMPORTANT:
             *
             * Clock app ला UI न दाखवता
             * alarm directly set करण्याची request.
             */

            alarmIntent.putExtra(
                    AlarmClock.EXTRA_SKIP_UI,
                    true
            );


            alarmIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
            );


            PackageManager pm =
                    context.getPackageManager();


            if (
                    alarmIntent.resolveActivity(pm)
                    == null
            ) {

                return "या फोनवर alarm app उपलब्ध नाही.";
            }


            // ----------------------------------------------------
            // Start Clock alarm action
            // ----------------------------------------------------

            context.startActivity(
                    alarmIntent
            );


            return "हो भाऊ ❤️ " +
                    formatTime(hour, minute) +
                    " चा alarm set करण्याची request दिली.";


        } catch (Exception e) {

            return "Alarm set करता आला नाही.";
        }
    }


    // ============================================================
    // FORMAT TIME
    // ============================================================

    private String formatTime(
            int hour,
            int minute
    ) {

        String suffix =
                hour >= 12
                        ? "PM"
                        : "AM";


        int displayHour =
                hour % 12;


        if (displayHour == 0) {
            displayHour = 12;
        }


        String displayMinute =
                minute < 10
                        ? "0" + minute
                        : String.valueOf(minute);


        return displayHour +
                ":" +
                displayMinute +
                " " +
                suffix;
    }


    // ============================================================
    // CALL CONTACT
    // ============================================================

    private String callContact(
            JSONObject args
    ) {

        String name =
                args.optString(
                        "name",
                        ""
                ).trim();


        if (name.isEmpty()) {

            return "कोणाला call करायचा ते समजलं नाही.";
        }


        if (
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_CONTACTS
                )
                        != PackageManager.PERMISSION_GRANTED
        ) {
            if (context instanceof android.app.Activity) {
                androidx.core.app.ActivityCompat.requestPermissions(
                        (android.app.Activity) context,
                        new String[]{Manifest.permission.READ_CONTACTS},
                        1002
                );
                return "Contacts permission मागितली आहे भाऊ. Permission दिल्यावर पुन्हा call सांग.";
            }
            return "Contacts permission आवश्यक आहे.";
        }


        String number =
                findContactNumber(name);


        if (
                number == null ||
                number.trim().isEmpty()
        ) {

            return name +
                    " नावाचा contact सापडला नाही.";
        }


        try {

            Intent callIntent =
                    new Intent(
                            Intent.ACTION_DIAL
                    );


            callIntent.setData(
                    Uri.parse(
                            "tel:" +
                            Uri.encode(number)
                    )
            );


            callIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
            );


            context.startActivity(
                    callIntent
            );


            return name +
                    " चा नंबर dialer मध्ये उघडला. Call करण्यापूर्वी तपासून Call दाबा.";

        } catch (Exception e) {

            try {

                Intent dialIntent =
                        new Intent(
                                Intent.ACTION_DIAL
                        );


                dialIntent.setData(
                        Uri.parse(
                                "tel:" +
                                Uri.encode(number)
                        )
                );


                dialIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                );


                context.startActivity(
                        dialIntent
                );


                return name +
                        " चा नंबर dialer मध्ये उघडला.";

            } catch (Exception ignored) {

                return "Call सुरू करता आला नाही.";
            }
        }
    }


    // ============================================================
    // FIND CONTACT
    // ============================================================

    private String findContactNumber(
            String contactName
    ) {

        Cursor cursor = null;


        try {

            String target =
                    normalizeContactName(
                            contactName
                    );


            cursor =
                    context
                            .getContentResolver()
                            .query(
                                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,

                                    new String[]{
                                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                                            ContactsContract.CommonDataKinds.Phone.NUMBER
                                    },

                                    null,
                                    null,
                                    null
                            );


            if (cursor == null) {
                return null;
            }


            String bestNumber = null;

            int bestScore = 0;


            while (
                    cursor.moveToNext()
            ) {

                String displayName =
                        cursor.getString(
                                cursor.getColumnIndexOrThrow(
                                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                                )
                        );


                String number =
                        cursor.getString(
                                cursor.getColumnIndexOrThrow(
                                        ContactsContract.CommonDataKinds.Phone.NUMBER
                                )
                        );


                String normalizedName =
                        normalizeContactName(
                                displayName
                        );


                int score =
                        calculateContactScore(
                                target,
                                normalizedName
                        );


                if (score > bestScore) {

                    bestScore = score;
                    bestNumber = number;
                }


                if (score >= 100) {

                    return number;
                }
            }


            if (bestScore >= 50) {

                return bestNumber;
            }


        } catch (Exception ignored) {

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }


        return null;
    }


    // ============================================================
    // CONTACT MATCH SCORE
    // ============================================================

    private int calculateContactScore(
            String target,
            String name
    ) {

        if (
                target.isEmpty() ||
                name.isEmpty()
        ) {

            return 0;
        }


        if (name.equals(target)) {
            return 100;
        }


        if (name.contains(target)) {
            return 90;
        }


        if (
                target.contains(name) &&
                name.length() >= 3
        ) {

            return 80;
        }


        String[] words =
                target.split(" ");


        int matched = 0;


        for (String word : words) {

            if (word.length() < 2) {
                continue;
            }


            if (name.contains(word)) {

                matched++;
            }
        }


        if (matched > 0) {

            return 50 +
                    Math.min(
                            matched * 10,
                            30
                    );
        }


        return 0;
    }


    // ============================================================
    // CONTACT NORMALIZATION
    // ============================================================

    private String normalizeContactName(
            String text
    ) {

        if (text == null) {
            return "";
        }


        String value =
                text
                        .toLowerCase(
                                Locale.ROOT
                        )
                        .trim();


        return value
                .replaceAll(
                        "[^\\p{L}\\p{N}]+",
                        " "
                )
                .replaceAll(
                        "\\s+",
                        " "
                )
                .trim();
    }


    // ============================================================
    // APP NAME NORMALIZATION
    // ============================================================

    private String normalizeAppName(
            String text
    ) {

        if (text == null) {
            return "";
        }


        String value =
                text
                        .toLowerCase(
                                Locale.ROOT
                        )
                        .trim();


        return value
                .replaceAll(
                        "[^\\p{L}\\p{N}]+",
                        " "
                )
                .replaceAll(
                        "\\s+",
                        " "
                )
                .trim();
    }


    // ============================================================
    // DEVICE VOLUME
    // ============================================================

    private String setVolume(JSONObject args) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio == null) return "Volume control उपलब्ध नाही.";

        String streamName = args.optString("stream", "music").toLowerCase(Locale.ROOT);
        int stream;
        switch (streamName) {
            case "ring": case "ringtone": stream = AudioManager.STREAM_RING; break;
            case "alarm": stream = AudioManager.STREAM_ALARM; break;
            case "notification": stream = AudioManager.STREAM_NOTIFICATION; break;
            case "voice": case "call": stream = AudioManager.STREAM_VOICE_CALL; break;
            default: stream = AudioManager.STREAM_MUSIC; break;
        }

        int max = audio.getStreamMaxVolume(stream);
        int percent = args.optInt("level", -1);
        if (percent < 0) return "Volume किती टक्के ठेवायचा ते सांगा (0 ते 100).";
        percent = Math.max(0, Math.min(100, percent));
        int target = Math.round(max * (percent / 100f));
        audio.setStreamVolume(stream, target, 0);
        return "Volume " + percent + "% केला.";
    }

    // ============================================================
    // BATTERY STATUS
    // ============================================================

    // On-demand local diagnostics. No identifiers or diagnostics are transmitted.
    private String getDeviceStatus() {
        try {
            boolean mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED;
            boolean contacts = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
                    == PackageManager.PERMISSION_GRANTED;
            String battery = getBatteryStatus();
            return "Bunny local diagnostics\\n"
                    + "Android: " + android.os.Build.VERSION.RELEASE
                    + " (API " + android.os.Build.VERSION.SDK_INT + ")\\n"
                    + "Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\\n"
                    + "Microphone permission: " + (mic ? "granted" : "not granted") + "\\n"
                    + "Contacts permission: " + (contacts ? "granted" : "not granted") + "\\n"
                    + battery + "\\n"
                    + getStorageStatus() + "\\n"
                    + "Diagnostic is local-only; no device ID or data was uploaded.";
        } catch (Exception e) {
            return "Local diagnostics failed: " + safeMessage(e);
        }
    }

    private String getStorageStatus() {
        try {
            // App-private filesystem statistics; does not enumerate user files.
            StatFs stats = new StatFs(context.getFilesDir().getAbsolutePath());
            long available = stats.getAvailableBytes();
            long total = stats.getTotalBytes();
            return "App data storage: " + String.format(Locale.US, "%.1f GB available / %.1f GB total",
                    available / (1024d * 1024d * 1024d), total / (1024d * 1024d * 1024d))
                    + " (filesystem shared; app-private path only, no files scanned).";
        } catch (Exception e) {
            return "Storage status unavailable: " + safeMessage(e);
        }
    }

    private String getBatteryStatus() {
        try {
            Intent battery = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery == null) return "Battery माहिती मिळाली नाही.";
            int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (level < 0 || scale <= 0) return "Battery माहिती मिळाली नाही.";
            int percent = Math.round(level * 100f / scale);
            String state = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                    ? "चार्ज होत आहे" : "चार्ज होत नाही";
            return "Battery " + percent + "% आहे; " + state + ".";
        } catch (Exception e) {
            return "Battery माहिती मिळवता आली नाही.";
        }
    }


    // ============================================================
    // WEB SEARCH
    // ============================================================

    private String searchWeb(JSONObject args) {
        String query = args.optString("query", args.optString("search_query", "")).trim();
        if (query.isEmpty()) return "काय शोधायचं आहे ते सांगा भाऊ.";
        try {
            Uri uri = Uri.parse("https://www.google.com/search")
                    .buildUpon().appendQueryParameter("q", query).build();
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return query + " साठी Google search उघडला.";
        } catch (Exception e) {
            return "Search उघडता आला नाही.";
        }
    }

    // ============================================================
    // OPEN WEBSITE
    // ============================================================

    private String openWebsite(JSONObject args) {
        String address = args.optString("url", args.optString("website", "")).trim();
        if (address.isEmpty()) return "कोणती website उघडायची ते सांगा.";
        if (!address.matches("(?i)^https?://.*")) address = "https://" + address;
        try {
            Uri uri = Uri.parse(address);
            if (uri.getHost() == null) return "Website address योग्य नाही.";
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return uri.getHost() + " उघडत आहे.";
        } catch (Exception e) {
            return "Website उघडता आली नाही.";
        }
    }

    // ============================================================
    // MAP SEARCH / NAVIGATION
    // ============================================================

    private String searchMaps(JSONObject args) {
        String place = args.optString("destination",
                args.optString("query", args.optString("place", ""))).trim();
        if (place.isEmpty()) return "कुठे जायचं आहे ते सांगा भाऊ.";
        try {
            Uri uri = Uri.parse("https://www.google.com/maps/dir/")
                    .buildUpon().appendQueryParameter("api", "1")
                    .appendQueryParameter("destination", place)
                    .build();
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.setPackage("com.google.android.apps.maps");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(intent);
            } catch (Exception noMapsApp) {
                intent.setPackage(null);
                context.startActivity(intent);
            }
            return place + " साठी Maps route उघडला.";
        } catch (Exception e) {
            return "Maps उघडता आले नाही.";
        }
    }

    // ============================================================
    // SMS COMPOSER (USER REVIEWS AND SENDS)
    // ============================================================

    private String composeSms(JSONObject args) {
        String recipient = args.optString("number",
                args.optString("phone", args.optString("to", args.optString("recipient", "")))).trim();
        String message = args.optString("message", args.optString("text", "")).trim();
        if (recipient.isEmpty()) return "SMS साठी contact नाव किंवा फोन नंबर सांगा.";
        String number = recipient;
        if (!recipient.matches("[+0-9() .-]{5,}")) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
                    != PackageManager.PERMISSION_GRANTED)
                return "Contact नावाने message करण्यासाठी Bunny ला Contacts permission द्या; नंतर पुन्हा सांगा.";
            number = resolveContactPhone(recipient);
            if ("__AMBIGUOUS__".equals(number)) return "या नावाचे एकापेक्षा जास्त contacts आहेत. पूर्ण नाव किंवा नंबर सांगा.";
            if (number == null) return "Contacts मध्ये '" + recipient + "' सापडला नाही.";
        }
        try {
            Uri uri = Uri.fromParts("smsto", number.replaceAll("[^+0-9]", ""), null);
            Intent intent = new Intent(Intent.ACTION_SENDTO, uri);
            intent.putExtra("sms_body", message);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return "SMS draft तयार केला. Recipient आणि मजकूर तपासून Send दाबा.";
        } catch (Exception e) {
            return "SMS app उघडता आला नाही.";
        }
    }

    // ============================================================
    // WHATSAPP MESSAGE COMPOSER
    // ============================================================

    private String composeWhatsApp(JSONObject args) {
        String recipient = args.optString("number",
                args.optString("phone", args.optString("to", args.optString("recipient", "")))).trim();
        String message = args.optString("message", args.optString("text", "")).trim();
        if (recipient.isEmpty()) return "WhatsApp साठी contact नाव किंवा नंबर सांगा.";
        String number = recipient;
        if (!recipient.matches("[+0-9() .-]{5,}")) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
                    != PackageManager.PERMISSION_GRANTED)
                return "Contact नावाने WhatsApp उघडण्यासाठी Bunny ला Contacts permission द्या; नंतर पुन्हा सांगा.";
            number = resolveContactPhone(recipient);
            if ("__AMBIGUOUS__".equals(number)) return "या नावाचे अनेक contacts आहेत. पूर्ण नाव किंवा नंबर सांगा.";
            if (number == null) return "Contacts मध्ये '" + recipient + "' सापडला नाही.";
        }
        number = number.replaceAll("[^0-9]", "");
        // wa.me expects international format; normalize Indian local mobiles.
        if (number.length() == 10) number = "91" + number;
        try {
            Uri uri = Uri.parse("https://wa.me/" + number)
                    .buildUpon().appendQueryParameter("text", message).build();
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return "WhatsApp chat आणि message draft उघडला. तपासून Send करा.";
        } catch (Exception e) {
            return "WhatsApp chat उघडता आली नाही.";
        }
    }

    // Resolve a spoken contact name only when the match is unambiguous.
    private String resolveContactPhone(String displayName) {
        Cursor cursor = null;
        java.util.LinkedHashSet<String> numbers = new java.util.LinkedHashSet<>();
        java.util.LinkedHashSet<String> exactNumbers = new java.util.LinkedHashSet<>();
        try {
            Uri lookupUri = ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI
                    .buildUpon().appendPath(displayName).build();
            cursor = context.getContentResolver().query(lookupUri,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            if (cursor == null) return null;
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                String phone = cursor.getString(1);
                if (phone == null || phone.trim().isEmpty()) continue;
                String normalized = phone.replaceAll("[^+0-9]", "");
                numbers.add(normalized);
                if (name != null && name.trim().equalsIgnoreCase(displayName.trim()))
                    exactNumbers.add(normalized);
            }
            if (exactNumbers.size() == 1) return exactNumbers.iterator().next();
            if (exactNumbers.size() > 1 || numbers.size() > 1) return "__AMBIGUOUS__";
            return numbers.isEmpty() ? null : numbers.iterator().next();
        } catch (SecurityException denied) {
            return null;
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    // ============================================================
    // STRING MATCH HELPER
    // ============================================================

    private boolean containsAny(
            String value,
            String... words
    ) {

        if (value == null) {
            return false;
        }


        for (String word : words) {

            if (word == null) {
                continue;
            }


            String normalizedWord =
                    normalizeAppName(word);


            if (
                    value.equals(normalizedWord) ||
                    value.contains(normalizedWord)
            ) {

                return true;
            }
        }


        return false;
    }


    // ============================================================
    // SAFE ERROR
    // ============================================================

    private String safeMessage(
            Exception e
    ) {

        if (
                e == null ||
                e.getMessage() == null ||
                e.getMessage().trim().isEmpty()
        ) {

            return "unknown error";
        }


        return e.getMessage();
    }

    // Opens the Android video picker, then WhatsApp's share composer. User taps Send.
    private String shareWhatsAppVideo(JSONObject args) {
        try {
            Intent i = new Intent(context, BunnyWhatsAppVideoActivity.class);
            i.putExtra("caption", args.optString("caption", ""));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
            return "Video picker उघडत आहे. Video निवडल्यानंतर WhatsApp composer मध्ये user review करून Send करेल.";
        } catch (Exception e) {
            return "WhatsApp video share सुरू करता आला नाही: " + safeMessage(e);
        }
    }

}