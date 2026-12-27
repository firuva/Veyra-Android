package ru.veyra;

import android.bluetooth.*;
import java.util.*;

final class Profile {
    static String classify(Collection<String> services) {
        boolean uart=services.contains("6e400001-b5a3-f393-e0a9-e50e24dcca9e");
        boolean sma=false;
        for(String s:services)if(s.matches("c6a2(2905|2916|2920|2922|2924|2926|b98b)-f821-18bf-9704-0266f20e80fd"))sma=true;
        return sma?(uart?"C6A2 + UART":"C6A2"):uart?"Nordic UART":"Нет совпадения с C6A2 / UART";
    }
    static String flags(int p){
        StringBuilder b=new StringBuilder();
        if((p&2)!=0)b.append(" R");
        if((p&4)!=0)b.append(" WNR");
        if((p&8)!=0)b.append(" W");
        if((p&16)!=0)b.append(" N");
        if((p&32)!=0)b.append(" I");
        return b.toString();
    }
    static String inspect(BluetoothGatt g){
        StringBuilder b=new StringBuilder("Veyra 1.0.2 · Android API ").append(android.os.Build.VERSION.SDK_INT);
        Set<String> ids=new HashSet<>();
        int count=0;
        for(BluetoothGattService s:g.getServices()){
            ids.add(s.getUuid().toString());
            b.append("\n\n").append(s.getUuid());
            for(BluetoothGattCharacteristic c:s.getCharacteristics()){
                count++;
                b.append("\n  ").append(c.getUuid()).append(flags(c.getProperties()));
            }
        }
        String summary=g.getServices().size()+" сервисов · "+count+" характеристик\n"+classify(ids);
        Main.report=b.append("\n\n").append(summary).toString();
        return summary;
    }
}
