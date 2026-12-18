package com.bluehijacking.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.graphics.Color;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView tv = new TextView(this);
        tv.setText("BLUEHIJACKING\nby Hussain\n\nBT Dual Connect Tool");
        tv.setTextSize(24);
        tv.setTextColor(Color.GREEN);
        tv.setBackgroundColor(Color.BLACK);
        setContentView(tv);
    }
}
