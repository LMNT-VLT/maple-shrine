package com.biggie.novasync;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.text.SimpleDateFormat;
public class NovaService extends Service {
 static volatile String state="Disconnected"; static volatile long count=0; static final ArrayDeque<String> events=new ArrayDeque<>();
 static final UUID S=UUID.fromString("b568de7c-b6c6-42cb-8303-fcc9cb25007c"), C=UUID.fromString("12345678-9abc-4def-8012-3456789abcde"), D=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
 BluetoothGatt gatt; Handler handler=new Handler(Looper.getMainLooper()); volatile long last=0; volatile boolean subscribed=false;
 static synchronized void record(String kind,String data){events.add(new SimpleDateFormat("HH:mm:ss.SSS",Locale.ROOT).format(new Date())+" | "+SystemClock.elapsedRealtime()+" | "+kind+" | "+data);while(events.size()>12000)events.removeFirst();}
 static synchronized String fullLog(){return String.join("\n",events);}
 static synchronized String tail(){ArrayList<String> a=new ArrayList<>(events);return String.join("\n",a.subList(Math.max(0,a.size()-12),a.size()));}
 final Runnable watchdog=new Runnable(){public void run(){if(subscribed){long gap=SystemClock.elapsedRealtime()-last;state=last>0&&gap<2000?"Telemetry active":"Subscribed — no recent packets";}handler.postDelayed(this,500);}};
 @Override public void onCreate(){super.onCreate();NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("nova","Nova telemetry",NotificationManager.IMPORTANCE_LOW));}
 @Override public int onStartCommand(Intent in,int flags,int id){Notification n=new Notification.Builder(this,"nova").setContentTitle("Biggie Nova telemetry").setContentText("Passive Bluetooth monitoring").setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setOngoing(true).setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build();startForeground(6,n);if(in==null){stopSelf();return START_NOT_STICKY;}close();count=0;last=0;state="Connecting";record("CONNECT","native GATT");try{BluetoothDevice d=getSystemService(BluetoothManager.class).getAdapter().getRemoteDevice(in.getStringExtra("address"));gatt=d.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);}catch(Exception e){fail(e.toString());}handler.removeCallbacks(watchdog);handler.post(watchdog);return START_NOT_STICKY;}
 void fail(String s){state=s;record("ERROR",s);subscribed=false;}
 final BluetoothGattCallback callback=new BluetoothGattCallback(){
 @Override public void onConnectionStateChange(BluetoothGatt g,int status,int newState){if(g!=gatt)return;record("GATT",status+" / "+newState);if(status==0&&newState==BluetoothProfile.STATE_CONNECTED){state="Discovering services";if(!g.discoverServices())fail("Discovery request failed");}else if(newState==BluetoothProfile.STATE_DISCONNECTED||status!=0){subscribed=false;state="Disconnected / GATT "+status;}}
 @Override public void onServicesDiscovered(BluetoothGatt g,int status){if(g!=gatt)return;if(status!=0){fail("Discovery failed "+status);return;}BluetoothGattService s=g.getService(S);BluetoothGattCharacteristic c=s==null?null:s.getCharacteristic(C);if(c==null){fail("Telemetry characteristic unavailable");return;}BluetoothGattDescriptor d=c.getDescriptor(D);if(d==null||!g.setCharacteristicNotification(c,true)){fail("Subscription unavailable");return;}boolean ok;if(Build.VERSION.SDK_INT>=33)ok=g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)==BluetoothStatusCodes.SUCCESS;else{d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);ok=g.writeDescriptor(d);}if(!ok)fail("CCCD request failed");else state="Enabling notifications";}
 @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){if(g!=gatt)return;record("SUBSCRIBE",Integer.toString(status));if(status==0){subscribed=true;state="Subscribed — awaiting packets";}else fail("Subscription failed "+status);}
 void packet(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] v){if(g!=gatt||!C.equals(c.getUuid())||v==null||v.length!=6)return;last=SystemClock.elapsedRealtime();count++;StringBuilder hex=new StringBuilder();for(byte b:v)hex.append(String.format(Locale.ROOT,"%02X ",b&255));java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(v).order(java.nio.ByteOrder.LITTLE_ENDIAN);record("PACKET",hex+" | "+b.getShort()+","+b.getShort()+","+b.getShort());}
 @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] v){packet(g,c,v);}
 @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){if(Build.VERSION.SDK_INT<33)packet(g,c,c.getValue());}
 };
 void close(){subscribed=false;BluetoothGatt old=gatt;gatt=null;if(old!=null){try{old.disconnect();old.close();}catch(Exception ignored){}}}
 @Override public void onDestroy(){handler.removeCallbacks(watchdog);close();state="Disconnected";record("STOP","service stopped");super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
