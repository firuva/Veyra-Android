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
public class Search extends ScanCallback implements Runnable {
    public Search() {
    }
    public void run() {
        if (this != Main.searcher) {
            return;
        }
        if (Main.scanner == null) {
            return;
        }
        Main.scanner.stopScan(this);
        Main.scanner = null;
        Main.status = "Поиск завершён • выберите часы или повторите";
        Main.refresh();
    }
    public void onScanResult(int mode, ScanResult result) {
        if (this != Main.searcher) {
            return;
        }
        if (Main.scanner == null) {
            return;
        }
        BluetoothDevice remote = result.getDevice();
        Main.add(remote);
    }
    public void onScanFailed(int error) {
        if (this != Main.searcher) {
            return;
        }
        Main.scanner = null;
        Main.status = "Не удалось запустить поиск";
        Main.refresh();
    }
}
