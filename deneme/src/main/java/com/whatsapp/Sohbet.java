package com.whatsapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;

public class Sohbet extends Activity {
    @Override protected void onCreate(Bundle b) { super.onCreate(b); setContentView(R.layout.sohbet); show(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); show(i); }

    private void show(Intent i) {
        String no = i.getData() == null ? "" : i.getData().getQueryParameter("phone");
        String text = i.getData() == null ? "" : i.getData().getQueryParameter("text");
        EditText e = findViewById(R.id.entry);
        // "999" ile biten numara: WhatsApp kullanmayan kişi, sohbet açılmaz
        e.setText(no.endsWith("999") ? "" : text);
        findViewById(R.id.send).setOnClickListener(v -> {
            Log.i("SAHTE", "GONDERILDI " + no + " | " + e.getText());
            e.setText("");
        });
    }
}
