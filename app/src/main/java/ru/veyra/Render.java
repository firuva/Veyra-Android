package ru.veyra;
import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.content.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import java.util.*;
public class Render extends Object implements Runnable {
    public Render() {
    }
    public void run() {
        if (Main.summary == null) {
            return;
        }
        String text = "Обзор   /   Bluetooth LE\n\n".concat(Main.status);
        text = text.concat("\n\nПульс      ");
        text = text.concat(Main.heart);
        text = text.concat("  уд/мин\n\nЗаряд     ");
        text = text.concat(Main.battery);
        text = text.concat("  %\n\nМодель   ");
        text = text.concat(Main.model);
        Main.summary.setText(text);
        Main.root.findViewWithTag("again").setVisibility(Main.link==null?View.VISIBLE:View.GONE);
    }
}
