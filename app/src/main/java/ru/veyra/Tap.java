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
public class Tap extends Object implements View.OnClickListener {
    public Tap() {
    }
    public void onClick(View view) {
        Object tag = view.getTag();
        String action = tag.toString();
        Main.action(action);
    }
}
