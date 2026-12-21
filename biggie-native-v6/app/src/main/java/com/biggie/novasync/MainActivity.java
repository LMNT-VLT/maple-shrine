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
 TextView status, count, log, audio, timer; Spinner theme,duration; EditText seed,hz; SeekBar volume,beat,complex,space,nature; CheckBox motion; Handler h=new Handler(Looper.getMainLooper()); Spinner devices; ArrayList<BluetoothDevice> list=new ArrayList<>();
 final Runnable tick=new Runnable(){public void run(){status.setText(NovaService.state);count.setText(NovaService.count+" packets");log.setText(NovaService.tail());audio.setText(NovaService.audioState);Orchestra o=NovaService.orchestra;long s=o==null?0:o.frames/Orchestra.SR;timer.setText(String.format(Locale.ROOT,"%02d:%02d",s/60,s%60));h.postDelayed(this,500);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);
 LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(28,36,28,28);l.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(28,bars.top+24,28,bars.bottom+24);return i;});l.setBackgroundColor(Color.rgb(14,30,34));
 ScrollView sc=new ScrollView(this);sc.addView(l);setContentView(sc);
 TextView title=new TextView(this);title.setText("BIGGIE STUDIO 0.7\nNative Orchestra");title.setTextSize(28);l.addView(title);
 TextView info=new TextView(this);info.setText("Read-only motion telemetry. Keep mask off your face. Connect here, then start Lumenate. No light commands.");l.addView(info);
 devices=new Spinner(this);l.addView(devices);
 button(l,"Find bonded / connected Nova",v->refresh());
 button(l,"Connect & subscribe",v->{if(!allowed()){permissions();return;}int i=devices.getSelectedItemPosition();if(i<0||i>=list.size()){refresh();return;}Intent in=new Intent(this,NovaService.class).putExtra("address",list.get(i).getAddress());startForegroundService(in);});
 button(l,"Disconnect",v->stopService(new Intent(this,NovaService.class)));
 TextView head=new TextView(this);head.setText("Original musical journeys");head.setTextSize(22);l.addView(head);
 theme=selector(l,new String[]{"Gaia · 7.83 Hz","Regeneration · 5 Hz","Lucidity · 10 Hz","Vitality · 14.3 Hz","Integration · 40 Hz","Coherence II · 7.83 Hz"});
 duration=selector(l,new String[]{"1 minute","10 minutes","20 minutes"});duration.setSelection(1);
 seed=number(l,"Composition seed","3790",false);hz=number(l,"Custom difference frequency (blank = theme default)","",true);
 volume=range(l,"Master volume — start low",20);beat=range(l,"Binaural intensity (0 = off)",25);complex=range(l,"Harmonic complexity",65);space=range(l,"Stereo movement",75);nature=range(l,"Nature textures",45);
 motion=new CheckBox(this);motion.setText("Motion-responsive stereo panning");l.addView(motion);
 TextView note=new TextView(this);note.setText("Original audio, not a treatment. Telemetry follows session activity, not individual light pulses. Test off-face. If Lumenate audio competes, use its own audio controls if available.");l.addView(note);
 button(l,"Arm automatic music",v->arm(true));button(l,"Preview music (audio only)",v->arm(false));button(l,"Stop / disarm music",v->{NovaService n=NovaService.instance;if(n!=null)n.stopAudio("user stop");});
 audio=new TextView(this);audio.setTextSize(20);l.addView(audio);timer=new TextView(this);timer.setTextSize(32);l.addView(timer);
 volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){Orchestra o=NovaService.orchestra;if(o!=null)o.volume=p/100.0;}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
 button(l,"Add test marker",v->NovaService.record("MARK","User marker"));
 button(l,"Share log TXT",v->exportLog(false));
 button(l,"Save log TXT",v->exportLog(true));
 status=new TextView(this);status.setTextSize(18);l.addView(status);count=new TextView(this);count.setTextSize(34);l.addView(count);log=new TextView(this);log.setTextSize(12);l.addView(log);
 if(!allowed())permissions();else refresh();}
 Spinner selector(LinearLayout l,String[] a){Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,a));l.addView(s);return s;}
 EditText number(LinearLayout l,String name,String value,boolean decimal){TextView t=new TextView(this);t.setText(name);l.addView(t);EditText e=new EditText(this);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|(decimal?android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL:android.text.InputType.TYPE_NUMBER_FLAG_SIGNED));e.setText(value);l.addView(e);return e;}
 SeekBar range(LinearLayout l,String name,int p){TextView t=new TextView(this);t.setText(name);l.addView(t);SeekBar b=new SeekBar(this);b.setMax(100);b.setProgress(p);l.addView(b);return b;}
 void arm(boolean auto){NovaService n=NovaService.instance;if(n==null){Toast.makeText(this,"Connect Nova first",Toast.LENGTH_LONG).show();return;}try{int i=theme.getSelectedItemPosition(),d=new int[]{60,600,1200}[duration.getSelectedItemPosition()];double f=hz.getText().toString().isEmpty()?Orchestra.BEAT[i]:Double.parseDouble(hz.getText().toString());if(f<1||f>40)throw new IllegalArgumentException("Frequency must be 1–40 Hz");n.arm(i,d,Integer.parseInt(seed.getText().toString()),volume.getProgress()/100.0,beat.getProgress()/100.0,complex.getProgress()/100.0,space.getProgress()/100.0,nature.getProgress()/100.0,f,motion.isChecked(),auto);}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}}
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
