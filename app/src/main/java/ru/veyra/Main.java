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
public class Main extends Activity {
    public Main() {
    }
    public static volatile Main screen;
    public static volatile LinearLayout root;
    public static volatile LinearLayout devices;
    public static volatile TextView summary;
    public static volatile String status;
    public static volatile String battery;
    public static volatile String heart;
    public static volatile String model;
    public static volatile String report="Veyra 1.0.2 · Сервисы ещё не обнаружены";
    static String profile="Нет данных",firmware="—";
    public static volatile SharedPreferences prefs;
    public static volatile BluetoothLeScanner scanner;
    public static volatile Search searcher;
    public static volatile HashSet seen;
    public static volatile BluetoothGatt link;
    public static volatile int phase;
    public static volatile BluetoothDevice watch;
    public void onCreate(Bundle state) {
        super.onCreate(state);
        this.requestWindowFeature(1);
        getWindow().setStatusBarColor(0xff0b0c0f);getWindow().setNavigationBarColor(0xff0b0c0f);
        Main.screen = this;
        SharedPreferences store = this.getSharedPreferences("local", 0);
        Main.prefs = store;
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        Main.root = layout;
        layout.setOrientation(1);
        scroll.setBackgroundColor(-16053493);
        layout.setPadding(36, 60, 36, 40);
        scroll.addView(layout);
        this.setContentView(scroll);
        TextView title = new TextView(this);
        title.setText("◢  VEYRA   /   1.0.2");
        title.setTextSize(27.0f);
        title.setTextColor(-39680);
        layout.addView(title);
        TextView panel = new TextView(this);
        Main.summary = panel;
        panel.setTextColor(-1);
        panel.setTextSize(19.0f);
        panel.setPadding(28, 42, 28, 42);
        Main.surface(panel, -15395563);
        layout.addView(panel, -1, -2);
        Render.setup(layout);
        Button ask=new Button(this);
        ask.setText("Проверить заряд · тест");ask.setAllCaps(false);ask.setTag("power");
        ask.setTextColor(0xffffffff);surface(ask,0xff32475b);
        ask.setOnClickListener(v->{if(Channels.current!=null)Channels.current.request();});
        addControl(ask);
        LinearLayout list = new LinearLayout(this);
        Main.devices = list;
        list.setOrientation(1);
        Button btn = new Button(Main.screen);
        btn.setText("Поиск часов");
        btn.setTag("scan");
        Tap tap = new Tap();
        btn.setOnClickListener(tap);
        btn.setAllCaps(false);
        Main.surface(btn, -39680);
        btn.setTextColor(-16777216);
        addControl(btn);
        layout.addView(list);
        btn = new Button(Main.screen);
        btn.setText("Подключить повторно");
        btn.setTag("again");
        tap = new Tap();
        btn.setOnClickListener(tap);
        btn.setAllCaps(false);
        Main.surface(btn, -14540254);
        btn.setTextColor(-1);
        addControl(btn);
        btn = new Button(Main.screen);
        btn.setText("Отключить / остановить поиск");
        btn.setTag("stop");
        tap = new Tap();
        btn.setOnClickListener(tap);
        btn.setAllCaps(false);
        Main.surface(btn, -14540254);
        btn.setTextColor(-1);
        addControl(btn);
        btn = new Button(Main.screen);
        btn.setText("Экспорт диагностики");
        btn.setTag("share");
        tap = new Tap();
        btn.setOnClickListener(tap);
        btn.setAllCaps(false);
        Main.surface(btn, -14540254);
        btn.setTextColor(-1);
        addControl(btn);
        btn = new Button(Main.screen);
        btn.setText("Забыть часы");
        btn.setTag("forget");
        tap = new Tap();
        btn.setOnClickListener(tap);
        btn.setAllCaps(false);
        Main.surface(btn, -14540254);
        btn.setTextColor(-1);
        addControl(btn);
        if(Bridge.current==null){
            Main.clearData();Main.status="Часы не подключены";
        }
        Main.refresh();
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
    }
    static void addControl(Button b){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=(int)(10*b.getResources().getDisplayMetrics().density);
        root.addView(b,lp);
    }
    public static void surface(View view, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(32.0f);
        view.setBackground(bg);
        view.setMinimumHeight((int)(52*view.getResources().getDisplayMetrics().density));
    }
    public static void clearData() {
        Main.battery = "—";
        Main.heart = "—";
        Main.model = "—";
        profile="Нет данных"; firmware="—";
    }
    public static void refresh() {
        Bridge.update();
        if (Main.screen == null) {
            return;
        }
        Render task = new Render();
        Main.screen.runOnUiThread(task);
    }
    public static void halt() {
        if (Main.scanner != null) {
            try{Main.scanner.stopScan(Main.searcher);}catch(SecurityException | IllegalStateException ignored){}
            Main.scanner = null;
        }
        if(Bridge.current!=null)Bridge.current.end();
        Main.devices.removeAllViews();
        Main.clearData();
        Main.status = "Часы не подключены";
        Main.refresh();
    }
    public void onDestroy() {
        if (Main.screen == this) {
            if(scanner!=null)searcher.run();
            Main.screen = null;
            Main.root = null;
            Main.summary = null;
            Main.devices = null;
        }
        super.onDestroy();
    }
    public static void action(String tag) {
        boolean match = tag.equals("share");
        if (match == true) {
            Intent send = new Intent("android.intent.action.SEND");
            send.setType("text/plain");
            send.putExtra("android.intent.extra.TEXT", Main.report+(Channels.current==null?"":"\n"+Channels.current.summary(true)));
            Intent chooser = Intent.createChooser(send, "Диагностика");
            Main.screen.startActivity(chooser);
            return;
        }
        Main.halt();
        match = tag.equals("stop");
        if (match == true) {
            return;
        }
        match = tag.equals("forget");
        if (match == true) {
            SharedPreferences.Editor editor = Main.prefs.edit();
            Main.report="Нет сохранённых данных"; editor.clear();
            editor.apply();
            Main.watch = null;
            Main.status = "Сохранённые часы удалены";
            Main.refresh();
            return;
        }
        Main.permit(tag);
    }
    private String afterPermission;
    public void onRequestPermissionsResult(int request,String[] names,int[] results){
        super.onRequestPermissionsResult(request,names,results);
        if(request!=1||afterPermission==null)return;
        String next=afterPermission;afterPermission=null;
        if(results.length==0)return;
        for(int result:results)if(result!=0){status="Нет разрешения для поиска";refresh();return;}
        permit(next);
    }
    public static void permit(String tag) {
        Main.screen.afterPermission=tag;
        int sdk = Build.VERSION.SDK_INT;
        if (sdk >= 31) {
            int grant = Main.screen.checkSelfPermission("android.permission.BLUETOOTH_SCAN");
            if (grant != 0) {
                Main.status = "Разрешите доступ для поиска";
                Main.refresh();
                Main.screen.requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_CONNECT"}, 1);
                return;
            }
            grant = Main.screen.checkSelfPermission("android.permission.BLUETOOTH_CONNECT");
            if (grant != 0) {
                Main.status = "Разрешите доступ для поиска";
                Main.refresh();
                Main.screen.requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_CONNECT"}, 1);
                return;
            }
        }
        if (sdk < 31 && tag.equals("scan")) {
            int grant = Main.screen.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION");
            if (grant != 0) {
                Main.status = "Разрешите доступ для поиска";
                Main.refresh();
                Main.screen.requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION"}, 1);
                return;
            }
        }
        try{Main.start(tag);}catch(SecurityException e){Main.status="Проверь разрешения Bluetooth";Main.refresh();}
    }
    public static void start(String tag) {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) {
            Main.status = "Bluetooth недоступен";
            Main.refresh();
            return;
        }
        boolean enabled = adapter.isEnabled();
        if (enabled == false) {
            Main.status = "Включите Bluetooth";
            Main.refresh();
            return;
        }
        boolean match = tag.equals("scan");
        if (match == true) {
            BluetoothLeScanner ble = adapter.getBluetoothLeScanner();
            if (ble == null) {
                return;
            }
            Main.scanner = ble;
            Search cb = new Search();
            Main.searcher = cb;
            HashSet unique = new HashSet();
            Main.seen = unique;
            Main.status = "Поиск • выберите часы из списка";
            Main.refresh();
            try{ble.startScan(cb);}catch(SecurityException | IllegalStateException e){cb.onScanFailed(0);return;}
            new Handler(Looper.getMainLooper()).postDelayed(cb, 15000L);
            return;
        }
        match = tag.equals("again");
        if (match == true) {
            String last = Main.prefs.getString("last", "");
            if (last.isEmpty()) {
                Main.status = "Сначала выберите часы";
                Main.refresh();
                return;
            }
            tag = last;
        }
        Main.connect(adapter, tag);
    }
    public static void connect(BluetoothAdapter adapter, String address) {
        boolean valid = BluetoothAdapter.checkBluetoothAddress(address);
        if (valid == false) {
            return;
        }
        Main.screen.startForegroundService(new Intent(Main.screen,Bridge.class).putExtra("address",address));
    }
    public static void add(BluetoothDevice device) {
        String address = device.getAddress();
        boolean fresh = Main.seen.add(address);
        if (fresh == false) {
            return;
        }
        String label = device.getName();
        if (label == null) {
            label = "BLE";
        }
        boolean target=label.toUpperCase(Locale.ROOT).replace(" ","").contains("HK89");
        String text=(target?"★  ":"")+label+"  ·  …"+address.substring(address.length()-5);
        Button btn = new Button(Main.screen);
        btn.setText(text);
        btn.setTag(address);
        Tap tap = new Tap();
        btn.setOnClickListener(tap);
        btn.setAllCaps(false);
        Main.surface(btn, -14540254);
        btn.setTextColor(-1);
        if(target){btn.setTextColor(0xffff914c);Main.devices.addView(btn,0);}
        else Main.devices.addView(btn, -1, -2);
    }
    public static void probe(String service, String characteristic, int step) {
        Main.phase = step;
        UUID sid = UUID.fromString(service);
        BluetoothGattService svc = Main.link.getService(sid);
        if (svc != null) {
            UUID cid = UUID.fromString(characteristic);
            BluetoothGattCharacteristic ch = svc.getCharacteristic(cid);
            if (ch != null) {
                if (step == 3) {
                    Main.subscribe(ch);
                    return;
                }
                boolean ok = Main.link.readCharacteristic(ch);
                if (ok == true) {
                    return;
                }
            }
        }
        Main.next();
    }
    public static void next() {
        if (Main.phase == 0) {
            Main.probe("0000180f-0000-1000-8000-00805f9b34fb", "00002a19-0000-1000-8000-00805f9b34fb", 1);
            return;
        }
        if (Main.phase == 1) {
            Main.probe("0000180a-0000-1000-8000-00805f9b34fb", "00002a24-0000-1000-8000-00805f9b34fb", 2);
            return;
        }
        if (Main.phase == 2) {
            Main.probe("0000180a-0000-1000-8000-00805f9b34fb", "00002a26-0000-1000-8000-00805f9b34fb", 4);
            return;
        }
        if (Main.phase == 4) {
            Main.probe("0000180d-0000-1000-8000-00805f9b34fb", "00002a37-0000-1000-8000-00805f9b34fb", 3);
            return;
        }
        Main.status = "Подключено • пульс недоступен";
        Main.refresh();
    }
    public static void subscribe(BluetoothGattCharacteristic ch) {
        UUID cccd = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
        BluetoothGattDescriptor desc = ch.getDescriptor(cccd);
        if (desc != null) {
            boolean enabled = Main.link.setCharacteristicNotification(ch, true);
            if (enabled == true) {
                byte[] payload = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE;
                desc.setValue(payload);
                boolean sent = Main.link.writeDescriptor(desc);
                if (sent == true) {
                    return;
                }
            }
        }
        Main.next();
    }
    public static void number(BluetoothGattCharacteristic ch, int format, int offset) {
        Integer value = ch.getIntValue(format, offset);
        if (value == null) {
            return;
        }
        int amount = value.intValue();
        String text = value.toString();
        if (offset == 0) {
            if (amount > 100) {
                return;
            }
            Main.battery = text;
            Main.refresh();
            return;
        }
        Main.heart = text;
        Main.refresh();
    }
}
