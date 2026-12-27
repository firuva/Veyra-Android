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
public class Link extends BluetoothGattCallback {
    public Link() {
    }
    public void onConnectionStateChange(BluetoothGatt gatt, int error, int state) {
        if (gatt != Main.link) {
            return;
        }
        if (state == 2 && error == 0) {
            Main.status = "Поиск сервисов…";
            Main.refresh();
            boolean started = gatt.discoverServices();
            if (started == true) {
                return;
            }
        }
        if(Bridge.current!=null)Bridge.current.lost();
    }
    public void onServicesDiscovered(BluetoothGatt gatt, int error) {
        if (gatt != Main.link) {
            return;
        }
        if (error != 0 || gatt.getServices().isEmpty()) {
            if(Bridge.current!=null)Bridge.current.lost();
            return;
        }
        if(Bridge.current==null)return;
        Bridge.current.connected();
        Main.report="Veyra 1.0 · GATT";
        for(BluetoothGattService svc:gatt.getServices()){
            Main.report+="\n"+svc.getUuid();
            for(BluetoothGattCharacteristic c:svc.getCharacteristics())Main.report+="\n  "+c.getUuid()+" • "+c.getProperties();
        }
        BluetoothDevice remote = gatt.getDevice();
        String address = remote.getAddress();
        SharedPreferences.Editor editor = Main.prefs.edit();
        editor.putString("last", address);
        editor.apply();
        Main.status = "Подключено";
        Main.refresh();
        Main.phase = 0;
        Main.next();
    }
    public void onCharacteristicRead(BluetoothGatt gatt, BluetoothGattCharacteristic ch, int error) {
        if (gatt != Main.link) {
            return;
        }
        if (error == 0) {
            if (Main.phase == 1) {
                Main.number(ch, 17, 0);
            }
            if (Main.phase == 2) {
                String name = ch.getStringValue(0);
                if (name != null) {
                    Main.model = name;
                    Main.refresh();
                }
            }
        }
        Main.next();
    }
    public void onDescriptorWrite(BluetoothGatt gatt, BluetoothGattDescriptor desc, int error) {
        if (gatt != Main.link) {
            return;
        }
        if (error == 0) {
            Main.status = "Подключено • датчик пульса активен";
            Main.refresh();
            return;
        }
        Main.next();
    }
    public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic ch) {
        if (gatt != Main.link) {
            return;
        }
        UUID id = ch.getUuid();
        UUID hr = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb");
        boolean match = id.equals(hr);
        if (match == false) {
            return;
        }
        Integer flags = ch.getIntValue(17, 0);
        if (flags == null) {
            return;
        }
        int bits = flags.intValue();
        int wide = bits & 1;
        if (wide == 1) {
            Main.number(ch, 18, 1);
            return;
        }
        Main.number(ch, 17, 1);
    }
}
