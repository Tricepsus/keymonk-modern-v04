package com.keymonkmodern.dualswipe;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.*;

public class DualSwipeKeyboardView extends View {
    private static class Key {
        String label; float x,y,w,h;
        Key(String label, float x, float y, float w, float h){this.label=label;this.x=x;this.y=y;this.w=w;this.h=h;}
        boolean hit(float px,float py){return px>=x&&px<=x+w&&py>=y&&py<=y+h;}
        float cx(){return x+w/2f;} float cy(){return y+h/2f;}
    }
    private static class Sample { char c; long t; Sample(char c,long t){this.c=c;this.t=t;} }
    private static class Finger { Path path=new Path(); ArrayList<Sample> samples=new ArrayList<>(); boolean moved=false; float downX,downY,lastX,lastY; long downT; }

    private final DualSwipeImeService service;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Key> keys = new ArrayList<>();
    private final HashMap<Integer,Finger> fingers = new HashMap<>();
    private final ArrayList<Sample> gestureSamples = new ArrayList<>();
    private String status = "v0.4 swipe a word, release to predict";
    private int barH;
    private final String[] rows = {"qwertyuiop","asdfghjkl","zxcvbnm"};
    private final String[] words = new String[]{
        "the","be","to","of","and","a","in","that","have","i","it","for","not","on","with","he","as","you","do","at","this","but","his","by","from","they","we","say","her","she","or","an","will","my","one","all","would","there","their","what","so","up","out","if","about","who","get","which","go","me","when","make","can","like","time","no","just","him","know","take","people","into","year","your","good","some","could","them","see","other","than","then","now","look","only","come","its","over","think","also","back","after","use","two","how","our","work","first","well","way","even","new","want","because","any","these","give","day","most","us",
        "hello","help","test","testing","keyboard","keymonk","modern","android","pixel","swipe","dual","finger","fingers","type","typing","word","words","candidate","predict","prediction","space","delete","message","chat","text","phone","thanks","thank","yes","no","ok","okay","please","today","tomorrow","tonight","home","house","work","call","email","send","done","later","right","left","quick","brown","fox","jump","lazy","dog","computer","project","personal","build","install","github","actions","version","debug","useful","useless","better","again","really","still","very","bad","good","great","fix","fixed","issue","problem","trace","tracing","letters","letter"
    };

    public DualSwipeKeyboardView(Context ctx){ super(ctx); service=(DualSwipeImeService)ctx; setFocusable(true); }

    @Override protected void onDraw(Canvas c){ super.onDraw(c); layoutKeys(getWidth(),getHeight()); c.drawColor(Color.rgb(18,18,22));
        p.setStyle(Paint.Style.FILL); p.setColor(Color.rgb(45,42,54)); c.drawRect(0,0,getWidth(),barH,p);
        p.setColor(Color.WHITE); p.setTextSize(34); p.setFakeBoldText(false); c.drawText(status,18,barH-22,p);
        for(Key k:keys){ p.setStyle(Paint.Style.FILL); p.setColor(Color.rgb(62,62,75)); RectF r=new RectF(k.x+4,k.y+4,k.x+k.w-4,k.y+k.h-4); c.drawRoundRect(r,18,18,p); p.setColor(Color.WHITE); p.setTextSize(k.label.length()>1?32:44); p.setTextAlign(Paint.Align.CENTER); c.drawText(k.label,k.cx(),k.cy()+15,p); }
        p.setTextAlign(Paint.Align.LEFT); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7); p.setColor(Color.argb(210,160,200,255)); for(Finger f:fingers.values()) c.drawPath(f.path,p);
    }

    private void layoutKeys(int W,int H){ keys.clear(); barH=Math.max(58,H/8); float gap=3; float y=barH+4; float rowH=(H-barH-8)/4f; float keyW=W/10f;
        for(int r=0;r<3;r++){ String row=rows[r]; float offset=(W-keyW*row.length())/2f; for(int i=0;i<row.length();i++) keys.add(new Key(String.valueOf(row.charAt(i)), offset+i*keyW, y+r*rowH, keyW, rowH-gap)); }
        float y4=y+3*rowH; keys.add(new Key("⌫",0,y4,W*.18f,rowH-gap)); keys.add(new Key("space",W*.18f,y4,W*.57f,rowH-gap)); keys.add(new Key("↵",W*.75f,y4,W*.25f,rowH-gap)); }

    @Override public boolean onTouchEvent(MotionEvent e){ int action=e.getActionMasked(); int idx=e.getActionIndex(); int pid=e.getPointerId(idx);
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){ Finger f=new Finger(); f.downX=e.getX(idx); f.downY=e.getY(idx); f.lastX=f.downX; f.lastY=f.downY; f.downT=e.getEventTime(); f.path.moveTo(f.downX,f.downY); addSample(f,f.downX,f.downY,e.getEventTime()); if (fingers.isEmpty()) gestureSamples.clear(); fingers.put(pid,f); invalidate(); return true; }
        if(action==MotionEvent.ACTION_MOVE){ for(int i=0;i<e.getPointerCount();i++){ Finger f=fingers.get(e.getPointerId(i)); if(f!=null){ float x=e.getX(i), y=e.getY(i); if(dist(f.downX,f.downY,x,y)>22) f.moved=true; f.path.lineTo(x,y); f.lastX=x; f.lastY=y; addSample(f,x,y,e.getEventTime()); }} invalidate(); return true; }
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){ Finger f=fingers.get(pid); if(f!=null){ float x=e.getX(idx), y=e.getY(idx); addSample(f,x,y,e.getEventTime()); f.lastX=x; f.lastY=y; if(!f.moved && dist(f.downX,f.downY,x,y)<28) { tap(x,y); fingers.remove(pid); } else { gestureSamples.addAll(f.samples); fingers.remove(pid); if(fingers.isEmpty()) finishGesture(); } } invalidate(); return true; }
        if(action==MotionEvent.ACTION_CANCEL){ fingers.clear(); invalidate(); return true; } return true; }

    private void finishGesture(){ String raw=collapse(gestureSamples); gestureSamples.clear(); if(raw.length()<2){ status="tap"; return; } String best=predict(raw); service.commitText(best+" "); status="raw:"+raw+" -> "+best; }

    private void tap(float x,float y){ Key k=keyAt(x,y); if(k==null) return; if(k.label.equals("⌫")){ service.deleteOne(); status="delete"; } else if(k.label.equals("space")){ service.commitText(" "); status="space"; } else if(k.label.equals("↵")){ service.enter(); status="enter"; } else { service.commitText(k.label); status="typed: "+k.label; } }

    private void addSample(Finger f,float x,float y,long t){ Key k=keyAt(x,y); if(k!=null && k.label.length()==1) f.samples.add(new Sample(k.label.charAt(0),t)); }
    private Key keyAt(float x,float y){ for(Key k:keys) if(k.hit(x,y)) return k; return null; }
    private float dist(float a,float b,float c,float d){ float dx=a-c, dy=b-d; return (float)Math.sqrt(dx*dx+dy*dy); }
    private String collapse(List<Sample> ss){ Collections.sort(ss, Comparator.comparingLong(s->s.t)); StringBuilder b=new StringBuilder(); char last=0; for(Sample s:ss){ if(s.c!=last){ b.append(s.c); last=s.c; }} return b.toString(); }

    private String predict(String raw){ String best=raw; int bestScore=9999; for(String w:words){ int score=score(raw,w); if(score<bestScore){ bestScore=score; best=w; }} if(bestScore>Math.max(5,raw.length())) return raw; return best; }
    private int score(String raw,String word){ String a=raw, b=word; int[][] dp=new int[a.length()+1][b.length()+1]; for(int i=0;i<=a.length();i++) dp[i][0]=i*2; for(int j=0;j<=b.length();j++) dp[0][j]=j*2; for(int i=1;i<=a.length();i++) for(int j=1;j<=b.length();j++){ int sub=(a.charAt(i-1)==b.charAt(j-1))?0: keyDistancePenalty(a.charAt(i-1),b.charAt(j-1)); dp[i][j]=Math.min(Math.min(dp[i-1][j]+2, dp[i][j-1]+2), dp[i-1][j-1]+sub); } int s=dp[a.length()][b.length()]; if(b.startsWith(a)||a.startsWith(b)) s-=2; return s; }
    private int keyDistancePenalty(char a,char b){ if(a==b) return 0; Key ka=null,kb=null; for(Key k:keys){ if(k.label.length()==1&&k.label.charAt(0)==a) ka=k; if(k.label.length()==1&&k.label.charAt(0)==b) kb=k; } if(ka==null||kb==null) return 3; float d=dist(ka.cx(),ka.cy(),kb.cx(),kb.cy()); float kw=getWidth()/10f; return d<kw*1.2f?1:3; }
}
