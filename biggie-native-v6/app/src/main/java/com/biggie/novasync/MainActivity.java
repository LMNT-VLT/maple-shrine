package com.biggie.novasync;
import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.graphics.Color;
import android.widget.*;
import android.view.*;
import java.util.*;
public class MainActivity extends Activity {
 TextView status, count, log; Handler h=new Handler(Looper.getMainLooper()); Spinner devices; ArrayList<BluetoothDevice> list=new ArrayList<>();
 final Runnable tick=new Runnable(){public void run(){status.setText(NovaService.state);count.setText(NovaService.count+" packets");log.setText(NovaService.tail());h.postDelayed(this,500);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);
 LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(28,36,28,28);l.setBackgroundColor(Color.rgb(14,30,34));
 ScrollView sc=new ScrollView(this);sc.addView(l);setContentView(sc);
 TextView title=new TextView(this);title.setText("BIGGIE STUDIO 0.6\nNova Native Lab");title.setTextSize(28);l.addView(title);
 TextView info=new TextView(this);info.setText("Read-only motion telemetry. Keep mask off your face. Connect here, then start Lumenate. No light commands.");l.addView(info);
 devices=new Spinner(this);l.addView(devices);
 button(l,"Find bonded / connected Nova",v->refresh());
 button(l,"Connect & subscribe",v->{if(!allowed()){permissions();return;}int i=devices.getSelectedItemPosition();if(i<0||i>=list.size()){refresh();return;}Intent in=new Intent(this,NovaService.class).putExtra("address",list.get(i).getAddress());startForegroundService(in);});
 button(l,"Disconnect",v->stopService(new Intent(this,NovaService.class)));
 button(l,"Add test marker",v->NovaService.record("MARK","User marker"));
 button(l,"Share log TXT",v->exportLog(false));
 button(l,"Save log TXT",v->exportLog(true));
 status=new TextView(this);status.setTextSize(18);l.addView(status);count=new TextView(this);count.setTextSize(34);l.addView(count);log=new TextView(this);log.setTextSize(12);l.addView(log);
 if(!allowed())permissions();else refresh();}
 String pendingLog;
 void exportLog(boolean save){String data=NovaService.fullLog();String name="Biggie-Nova-"+new java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss",Locale.ROOT).format(new Date())+".txt";if(save){pendingLog=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,42);return;}try{java.io.File dir=new java.io.File(getCacheDir(),"logs");if(!dir.exists()&&!dir.mkdirs())throw new java.io.IOException("Cannot create log folder");java.io.File f=new java.io.File(dir,name);try(java.io.FileOutputStream out=new java.io.FileOutputStream(f)){out.write(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));}android.net.Uri uri=android.net.Uri.parse("content://"+getPackageName()+".logs/"+name);Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);i.setClipData(ClipData.newRawUri(name,uri));startActivity(Intent.createChooser(i,"Share log file"));}catch(Exception e){Toast.makeText(this,e.toString(),Toast.LENGTH_LONG).show();}}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==42&&result==RESULT_OK&&data!=null&&pendingLog!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(pendingLog.getBytes(java.nio.charset.StandardCharsets.UTF_8));Toast.makeText(this,"Log saved",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,e.toString(),Toast.LENGTH_LONG).show();}finally{pendingLog=null;}}}
 void button(LinearLayout l,String s,View.OnClickListener f){Button b=new Button(this);b.setText(s);b.setOnClickListener(f);l.addView(b);}
 boolean allowed(){return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
 void permissions(){requestPermissions(Build.VERSION.SDK_INT>=33?new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.POST_NOTIFICATIONS}:new String[]{Manifest.permission.BLUETOOTH_CONNECT},1);}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(allowed())refresh();}
 void refresh(){if(!allowed()){permissions();return;}list.clear();ArrayList<String> labels=new ArrayList<>();try{BluetoothManager m=getSystemService(BluetoothManager.class);BluetoothAdapter a=m.getAdapter();if(a==null||!a.isEnabled()){status.setText("Turn Bluetooth on");return;}LinkedHashSet<BluetoothDevice> d=new LinkedHashSet<>(a.getBondedDevices());d.addAll(m.getConnectedDevices(BluetoothProfile.GATT));for(BluetoothDevice x:d){String n=x.getName();if(n!=null&&n.toLowerCase(Locale.ROOT).contains("nova")){list.add(x);labels.add(n+" ("+x.getAddress()+")");}}devices.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));if(list.isEmpty())Toast.makeText(this,"No bonded or connected Nova found",Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,e.toString(),Toast.LENGTH_LONG).show();}}
 @Override protected void onResume(){super.onResume();h.post(tick);}
 @Override protected void onPause(){h.removeCallbacks(tick);super.onPause();}
}
