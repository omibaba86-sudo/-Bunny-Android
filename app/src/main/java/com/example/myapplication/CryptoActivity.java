package com.example.myapplication;

import android.graphics.Color;
import android.net.Uri;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CryptoActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final DecimalFormat priceFormat = new DecimalFormat("#,##0.########");
    private LinearLayout coinList;
    private TextView statusText, selectedText, estimateText, paperText;
    private EditText investmentInput, targetInput;
    private JSONObject selectedCoin;
    private double selectedPrice;
    private JSONArray marketCoins = new JSONArray();

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(8, 13, 24));
        getWindow().setNavigationBarColor(Color.rgb(8, 13, 24));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(12));
        root.setBackgroundColor(Color.rgb(8, 13, 24));

        TextView title = text("₿  BUNNY CRYPTO AI", 23, Color.WHITE, true);
        root.addView(title);
        root.addView(text("Live market • Manual decisions • Paper trading", 12, 0xFF9BA8C4, false));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(12), 0, dp(8));
        statusText = text("Market data load होत आहे...", 13, 0xFF64E6B2, true);
        header.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1));
        Button refresh = button("Refresh");
        refresh.setOnClickListener(v -> loadMarket());
        header.addView(refresh);
        root.addView(header);

        selectedText = panelText("Coin निवडा. Live price आणि momentum signal इथे दिसेल.");
        root.addView(selectedText);

        root.addView(text("Profit calculator (INR)", 16, Color.WHITE, true));
        investmentInput = input("Investment amount (उदा. 5000)");
        targetInput = input("Target sell price (INR)");
        root.addView(investmentInput);
        root.addView(targetInput);
        Button calculate = button("Calculate estimated profit / loss");
        calculate.setOnClickListener(v -> calculateProfit());
        root.addView(calculate);
        estimateText = panelText("Coin निवडल्यानंतर investment आणि target price टाका.");
        root.addView(estimateText);

        LinearLayout paperActions = new LinearLayout(this);
        Button paperBuy = button("Paper BUY");
        Button paperSell = button("Paper SELL");
        paperBuy.setOnClickListener(v -> paperBuy());
        paperSell.setOnClickListener(v -> paperSell());
        paperActions.addView(paperBuy, new LinearLayout.LayoutParams(0, dp(46), 1));
        paperActions.addView(paperSell, new LinearLayout.LayoutParams(0, dp(46), 1));
        root.addView(paperActions);
        paperText = panelText("Paper portfolio: no open position.");
        root.addView(paperText);

        root.addView(text("Market scanner • Top market-cap coins", 17, Color.WHITE, true));
        ScrollView scroll = new ScrollView(this);
        coinList = new LinearLayout(this);
        coinList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(coinList);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView disclaimer = text("माहिती educational आहे. Signal हा हमीदार Buy/Sell call नाही. API data उशिरा/अनुपलब्ध असू शकतो. Fees आणि tax calculator मध्ये समाविष्ट नाहीत.", 10, 0xFF8794B0, false);
        disclaimer.setPadding(0, dp(8), 0, 0);
        root.addView(disclaimer);

        setContentView(root);
        loadPaperPosition();
        loadMarket();
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private TextView panelText(String value) {
        TextView view = text(value, 13, 0xFFE8EDFF, false);
        view.setBackgroundColor(0xFF172238);
        view.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(7), 0, dp(7));
        view.setLayoutParams(lp);
        return view;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF5546D8));
        return b;
    }

    private EditText input(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setHintTextColor(0xFF8794B0);
        e.setTextColor(Color.WHITE);
        e.setPadding(dp(12), 0, dp(12), 0);
        e.setBackgroundColor(0xFF172238);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48));
        lp.setMargins(0, dp(5), 0, dp(5));
        e.setLayoutParams(lp);
        return e;
    }

    private void loadMarket() {
        statusText.setText("Live market fetch होत आहे...");
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.coingecko.com/api/v3/coins/markets?vs_currency=inr&order=market_cap_desc&per_page=50&page=1&sparkline=false&price_change_percentage=24h%2C7d");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "BunnyAndroid/1.2");
                int code = connection.getResponseCode();
                if (code != 200) throw new Exception("Market API HTTP " + code);
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONArray result = new JSONArray(body.toString());
                runOnUiThread(() -> renderMarket(result));
            } catch (Exception e) {
                runOnUiThread(() -> statusText.setText("Market data मिळाला नाही: " + e.getMessage() + " • Refresh करून पाहा."));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void renderMarket(JSONArray coins) {
        marketCoins = coins;
        coinList.removeAllViews();
        statusText.setText("Live data • " + coins.length() + " coins • " + new java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new java.util.Date()));
        for (int i = 0; i < coins.length(); i++) {
            JSONObject coin = coins.optJSONObject(i);
            if (coin == null) continue;
            String name = coin.optString("name", "Unknown");
            String symbol = coin.optString("symbol", "").toUpperCase(Locale.ROOT);
            double price = coin.optDouble("current_price", 0);
            double d24 = coin.optDouble("price_change_percentage_24h_in_currency", coin.optDouble("price_change_percentage_24h", 0));
            double d7 = coin.optDouble("price_change_percentage_7d_in_currency", 0);
            String signal = d24 > 0 && d7 > 0 ? "Positive momentum" : d24 < 0 && d7 < 0 ? "Weak momentum" : "Mixed / HOLD";
            String rowText = (i + 1) + ". " + name + " (" + symbol + ")\n₹" + priceFormat.format(price)
                    + "   24h " + String.format(Locale.US, "%.2f%%", d24)
                    + "   7d " + String.format(Locale.US, "%.2f%%", d7)
                    + "\n" + signal + "  •  Tap for details";
            TextView row = panelText(rowText);
            row.setOnClickListener(v -> selectCoin(coin));
            coinList.addView(row);
        }
        TextView equityHeading = panelText("📊 NSE / BSE • STOCK & INDEX QUICK SCANNER");
        coinList.addView(equityHeading);
        String[][] watch = {
                {"^NSEI", "NIFTY 50"}, {"^BSESN", "SENSEX"},
                {"RELIANCE.NS", "RELIANCE"}, {"TCS.NS", "TCS"},
                {"INFY.NS", "INFOSYS"}, {"HDFCBANK.NS", "HDFC BANK"},
                {"ICICIBANK.NS", "ICICI BANK"}, {"SBIN.NS", "SBI"}
        };
        for (String[] item : watch) {
            TextView card = panelText(item[1] + " • " + item[0] + "\\nFetching latest provider quote…");
            coinList.addView(card);
            loadEquityQuote(item[0], item[1], card);
        }
    }

    private void loadEquityQuote(String ticker, String label, TextView card) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://query1.finance.yahoo.com/v8/finance/chart/"
                        + Uri.encode(ticker) + "?range=5d&interval=1d");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 BunnyAndroid/1.3");
                int code = connection.getResponseCode();
                if (code != 200) throw new Exception("HTTP " + code);
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONObject root = new JSONObject(body.toString());
                JSONObject chart = root.optJSONObject("chart");
                JSONArray results = chart == null ? null : chart.optJSONArray("result");
                JSONObject result = results == null ? null : results.optJSONObject(0);
                if (result == null) throw new Exception("No quote data");
                JSONObject meta = result.optJSONObject("meta");
                JSONObject indicators = result.optJSONObject("indicators");
                JSONArray quotes = indicators == null ? null : indicators.optJSONArray("quote");
                JSONObject quote = quotes == null ? null : quotes.optJSONObject(0);
                JSONArray closes = quote == null ? null : quote.optJSONArray("close");
                double price = meta == null ? 0 : meta.optDouble("regularMarketPrice", 0);
                double previous = meta == null ? 0 : meta.optDouble("chartPreviousClose", 0);
                if (price <= 0 && closes != null) for (int i=closes.length()-1;i>=0;i--) if (!closes.isNull(i)) { price=closes.optDouble(i); break; }
                if (previous <= 0 && closes != null) for (int i=0;i<closes.length();i++) if (!closes.isNull(i)) { previous=closes.optDouble(i); break; }
                if (price <= 0) throw new Exception("Empty price");
                final double p=price, prev=previous;
                final String currency=meta==null?"INR":meta.optString("currency","INR");
                runOnUiThread(() -> card.setText(label + " • " + ticker + "\\n" + currency + " " + priceFormat.format(p)
                        + (prev>0?"\\nChange vs previous close: "+String.format(Locale.US,"%.2f%%",(p-prev)*100.0/prev):"")
                        + "\\nYahoo Finance • latest provider quote (may be delayed/market closed)"));
            } catch (Exception e) {
                runOnUiThread(() -> card.setText(label + " • " + ticker + "\\nQuote unavailable: " + e.getMessage()));
            } finally { if (connection != null) connection.disconnect(); }
        });
    }

    private void selectCoin(JSONObject coin) {
        selectedCoin = coin;
        selectedPrice = coin.optDouble("current_price", 0);
        String name = coin.optString("name", "Coin");
        String symbol = coin.optString("symbol", "").toUpperCase(Locale.ROOT);
        double d24 = coin.optDouble("price_change_percentage_24h_in_currency", coin.optDouble("price_change_percentage_24h", 0));
        double d7 = coin.optDouble("price_change_percentage_7d_in_currency", 0);
        String signal = d24 > 0 && d7 > 0 ? "Positive momentum — watchlist candidate"
                : d24 < 0 && d7 < 0 ? "Weak momentum — caution"
                : "Mixed momentum — wait / HOLD";
        selectedText.setText(name + " (" + symbol + ")\nLive price: ₹" + priceFormat.format(selectedPrice)
                + "\n24h: " + String.format(Locale.US, "%.2f%%", d24)
                + "  •  7d: " + String.format(Locale.US, "%.2f%%", d7)
                + "\n" + signal + "\nSignal फक्त 24h/7d momentum वर आधारित आहे; पूर्ण technical analysis नाही.");
        loadPaperPosition();
        calculateProfit();
    }

    private void calculateProfit() {
        if (selectedPrice <= 0) {
            estimateText.setText("आधी Market मधून coin निवड.");
            return;
        }
        try {
            double investment = Double.parseDouble(investmentInput.getText().toString().trim());
            double target = Double.parseDouble(targetInput.getText().toString().trim());
            if (investment <= 0 || target <= 0) throw new NumberFormatException();
            double quantity = investment / selectedPrice;
            double pnl = (target - selectedPrice) * quantity;
            estimateText.setText("Entry: ₹" + priceFormat.format(selectedPrice)
                    + "\nQuantity: " + priceFormat.format(quantity)
                    + "\nTarget: ₹" + priceFormat.format(target)
                    + "\nEstimated gross P/L: ₹" + priceFormat.format(pnl)
                    + " (" + String.format(Locale.US, "%.2f%%", pnl / investment * 100) + ")"
                    + "\nTrading fees / tax वजा केलेले नाहीत.");
        } catch (Exception e) {
            estimateText.setText("Investment amount आणि target price योग्य भरा.");
        }
    }

    private void paperBuy() {
        if (selectedCoin == null || selectedPrice <= 0) {
            Toast.makeText(this, "आधी coin निवड भाऊ.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            double amount = Double.parseDouble(investmentInput.getText().toString().trim());
            if (amount <= 0) throw new NumberFormatException();
            double quantity = amount / selectedPrice;
            getSharedPreferences("bunny_crypto_paper", MODE_PRIVATE).edit()
                    .putString("coin_id", selectedCoin.optString("id"))
                    .putString("symbol", selectedCoin.optString("symbol").toUpperCase(Locale.ROOT))
                    .putFloat("entry", (float) selectedPrice)
                    .putFloat("quantity", (float) quantity)
                    .putFloat("amount", (float) amount)
                    .apply();
            loadPaperPosition();
            Toast.makeText(this, "Paper BUY saved. Real order केलेली नाही.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Investment amount योग्य भरा.", Toast.LENGTH_SHORT).show();
        }
    }

    private void paperSell() {
        if (selectedCoin == null || selectedPrice <= 0) {
            Toast.makeText(this, "आधी position चा coin निवड.", Toast.LENGTH_SHORT).show();
            return;
        }
        android.content.SharedPreferences prefs = getSharedPreferences("bunny_crypto_paper", MODE_PRIVATE);
        String savedId = prefs.getString("coin_id", "");
        if (!savedId.equals(selectedCoin.optString("id"))) {
            Toast.makeText(this, "या coin ची open paper position नाही.", Toast.LENGTH_SHORT).show();
            return;
        }
        double entry = prefs.getFloat("entry", 0);
        double quantity = prefs.getFloat("quantity", 0);
        double pnl = (selectedPrice - entry) * quantity;
        prefs.edit().clear().apply();
        paperText.setText("Paper position closed: " + selectedCoin.optString("symbol").toUpperCase(Locale.ROOT)
                + "\nEntry ₹" + priceFormat.format(entry) + " → Exit ₹" + priceFormat.format(selectedPrice)
                + "\nPaper P/L: ₹" + priceFormat.format(pnl) + " (fees/tax excluded)");
        Toast.makeText(this, "Paper trade closed. Real order केलेली नाही.", Toast.LENGTH_LONG).show();
    }

    private void loadPaperPosition() {
        if (paperText == null) return;
        android.content.SharedPreferences prefs = getSharedPreferences("bunny_crypto_paper", MODE_PRIVATE);
        String id = prefs.getString("coin_id", "");
        if (id.isEmpty()) {
            paperText.setText("Paper portfolio: no open position.");
            return;
        }
        paperText.setText("Open paper position: " + prefs.getString("symbol", "")
                + "\nEntry ₹" + priceFormat.format(prefs.getFloat("entry", 0))
                + " • Quantity " + priceFormat.format(prefs.getFloat("quantity", 0))
                + " • Invested ₹" + priceFormat.format(prefs.getFloat("amount", 0)));
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
