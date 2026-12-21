package com.biggie.novasync;
import android.media.*;
import android.os.Process;
import java.util.*;
public final class Orchestra {
 static final String[] NAMES={"Gaia","Regeneration","Lucidity","Vitality","Integration","Coherence II"};
 static final double[] BASE={98,82.407,130.813,146.832,110,110}, BEAT={7.83,5,10,14.3,40,7.83};
 static final int SR=48000, BLOCK=480;
 volatile boolean running=true, playing=false, motion=false;
 volatile double volume=.20, orientation=0;
 volatile long frames=0;
 final int theme, duration,seed; final double beat,complex,space,nature,frequency;
 final Thread worker;
 Orchestra(int theme,int duration,int seed,double volume,double beat,double complex,double space,double nature,double frequency,boolean motion){
 this.theme=theme;this.duration=duration;this.seed=seed;this.volume=volume;this.beat=beat;this.complex=complex;this.space=space;this.nature=nature;this.frequency=frequency;this.motion=motion;
 worker=new Thread(this::render,"Original stereo audio");worker.start();}
 void close(){running=false;playing=false;}
 boolean completed(){return frames>=duration*(long)SR;}
 void render(){AudioTrack track=null;try{
 Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
 int min=AudioTrack.getMinBufferSize(SR,AudioFormat.CHANNEL_OUT_STEREO,AudioFormat.ENCODING_PCM_16BIT);
 track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(SR).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(Math.max(min,BLOCK*4*4)).setTransferMode(AudioTrack.MODE_STREAM).build();
 if(track.getState()!=AudioTrack.STATE_INITIALIZED)throw new IllegalStateException("AudioTrack init");
 short[] out=new short[BLOCK*2]; Random rand=new Random(seed);double[] ratios={1,1.5,2,1.25,2.5,3,1.125,4,5,6};int n=4+(int)Math.round(complex*6);double[] phase=new double[n],orbit=new double[n],speed=new double[n],offset=new double[n],step=new double[n],left=new double[n],right=new double[n];for(int i=0;i<n;i++){orbit[i]=rand.nextDouble()*6.2831853;speed[i]=.004+rand.nextDouble()*.012;offset[i]=rand.nextDouble()*6.2831853;}
 double pl=0,pr=0,wind=0,rain=0,amp=0,panMotion=0; boolean started=false;
 while(running&&!completed()){
 if(!playing){if(started){track.pause();track.flush();started=false;}amp=0;try{Thread.sleep(30);}catch(InterruptedException ignored){}continue;}
 if(!started){track.play();started=true;}
 double t=frames/(double)SR,u=t/duration,fade=Math.max(0,Math.min(1,Math.min(t/Math.min(18,duration*.15),(duration-t)/Math.min(24,duration*.2))));double converge=Math.pow(Math.sin(Math.PI*u),4);
 panMotion+=.08*((motion?orientation:0)-panMotion);
 for(int i=0;i<n;i++){double theta=orbit[i]+6.2831853*speed[i]*t;double a=fade*(.55+.45*Math.sin(theta+offset[i]))*(.5+.5*Math.sin(Math.PI*u))*(i==0?1:.65)/n;double pan=Math.max(-1,Math.min(1,space*(1-.65*converge)*Math.sin(theta)+panMotion*.35));left[i]=a*Math.sqrt((1-pan)/2);right[i]=a*Math.sqrt((1+pan)/2);step[i]=6.2831853*BASE[theme]*ratios[i]*Math.pow(2,(i==0?0:10*Math.sin(theta)*(1-converge))/1200)/SR;}
 double delta=frequency+(theme==0&&Math.abs(frequency-7.83)<.001?.18*Math.sin(t*.021)+.08*Math.sin(t*.057):0);double dl=6.2831853*(200-delta/2)/SR,dr=6.2831853*(200+delta/2)/SR;
 int samples=(int)Math.min(BLOCK,duration*(long)SR-frames);
 for(int j=0;j<samples;j++){double l=0,r=0;for(int i=0;i<n;i++){double s=Math.sin(phase[i]);if(i>6)s=2/Math.PI*Math.asin(s);l+=s*left[i];r+=s*right[i];phase[i]=(phase[i]+step[i])%6.2831853;}wind=.985*wind+.015*(rand.nextDouble()*2-1);rain=.83*rain+.17*(rand.nextDouble()*2-1);l+=fade*nature*(wind*.22+rain*.05);r+=fade*nature*(wind*.12+rain*.10);if(beat>0){l+=Math.sin(pl)*fade*beat*.16;r+=Math.sin(pr)*fade*beat*.16;}pl=(pl+dl)%6.2831853;pr=(pr+dr)%6.2831853;amp+=.002*((playing?volume*.38:0)-amp);out[j*2]=(short)(Math.max(-1,Math.min(1,l*amp))*32767);out[j*2+1]=(short)(Math.max(-1,Math.min(1,r*amp))*32767);}
 if(!running||!playing)continue;int written=track.write(out,0,samples*2,AudioTrack.WRITE_BLOCKING);if(written<0)throw new IllegalStateException("Audio write "+written);frames+=written/2;
 }
 }catch(Exception e){NovaService.record("AUDIO_ERROR",e.toString());NovaService.audioError=e.toString();}finally{running=false;if(track!=null){try{track.pause();track.flush();}catch(Exception ignored){}track.release();}}}
}