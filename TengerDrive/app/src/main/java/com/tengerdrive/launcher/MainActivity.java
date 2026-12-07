package com.tengerdrive.launcher;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.media.session.*;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.provider.Settings;
import android.view.KeyEvent;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    Dashboard dashboard;
    MediaSessionManager mediaManager;
    MediaController activeController;
    Bitmap albumArt;
    String currentTrack = "No music playing", currentArtist = "Start playback in your music app";
    boolean isPlaying = false;
    final MediaController.Callback mediaCallback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata metadata) { updateMetadata(metadata); }
        @Override public void onPlaybackStateChanged(PlaybackState state) { isPlaying = state != null && state.getState() == PlaybackState.STATE_PLAYING; if (dashboard != null) dashboard.invalidate(); }
        @Override public void onSessionDestroyed() { refreshMedia(); }
    };
    @Override public void onCreate(Bundle b) { super.onCreate(b); getWindow().getDecorView().setSystemUiVisibility( View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE ); dashboard = new Dashboard(this); setContentView(dashboard); mediaManager = (MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE); }
    @Override protected void onResume() { super.onResume(); refreshMedia(); }
    void requestMediaAccess() {
        try { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }
    void refreshMedia() {
        if (mediaManager == null) return;
        try {
            List<MediaController> sessions = mediaManager.getActiveSessions(new ComponentName(this, MediaAccessService.class));
            MediaController chosen = null;
            for (MediaController mc : sessions) { PlaybackState st = mc.getPlaybackState(); if (st != null && st.getState() == PlaybackState.STATE_PLAYING) { chosen = mc; break; } }
            if (chosen == null && !sessions.isEmpty()) chosen = sessions.get(0);
            if (activeController != chosen) {
                if (activeController != null) try { activeController.unregisterCallback(mediaCallback); } catch (Exception ignored) { }
                activeController = chosen;
                if (activeController != null) activeController.registerCallback(mediaCallback);
            }
            if (activeController != null) {
                updateMetadata(activeController.getMetadata());
                PlaybackState st = activeController.getPlaybackState();
                isPlaying = st != null && st.getState() == PlaybackState.STATE_PLAYING;
            } else { currentTrack = "No music playing"; currentArtist = "Enable media access in Settings"; albumArt = null; isPlaying = false; }
        } catch (SecurityException denied) {
            currentTrack = "Connect your music"; currentArtist = "Tap Settings to enable media access";
        }
        if (dashboard != null) dashboard.invalidate();
    }
    void updateMetadata(MediaMetadata md) {
        if (md == null) return;
        String title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (artist == null) artist = md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        currentTrack = title == null ? "Unknown track" : title;
        currentArtist = artist == null ? "Unknown artist" : artist;
        Bitmap art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        albumArt = art;
    }
    void openMaps() { try { Intent i=new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("google.navigation:q=")); i.setPackage("com.google.android.apps.maps"); startActivity(i); } catch(Exception e) { try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=navigation"))); } catch(Exception ignored) {} } }
    void openApp(String pkg) { try { Intent i=getPackageManager().getLaunchIntentForPackage(pkg); if(i!=null) startActivity(i); else showApps(); } catch(Exception e) { showApps(); } }
    void showApps() {
        PackageManager pm=getPackageManager(); Intent query=new Intent(Intent.ACTION_MAIN,null); query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=pm.queryIntentActivities(query,0); Collections.sort(apps,(a,b)->a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        String[] names=new String[apps.size()]; for(int n=0;n<apps.size();n++) names[n]=apps.get(n).loadLabel(pm).toString();
        new AlertDialog.Builder(this).setTitle("Your apps").setItems(names,(d,w)->{ ResolveInfo r=apps.get(w); Intent i=new Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_LAUNCHER); i.setClassName(r.activityInfo.packageName,r.activityInfo.name); startActivity(i); }).setNegativeButton("Close",null).show();
    }
    void media(int key) {
        if (activeController != null) {
            MediaController.TransportControls t = activeController.getTransportControls();
            if (key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) { if (isPlaying) t.pause(); else t.play(); }
            else if (key == KeyEvent.KEYCODE_MEDIA_NEXT) t.skipToNext();
            else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) t.skipToPrevious();
            return;
        }
        Intent i=new Intent(Intent.ACTION_MEDIA_BUTTON); i.putExtra(Intent.EXTRA_KEY_EVENT,new KeyEvent(KeyEvent.ACTION_DOWN,key)); sendBroadcast(i); i.putExtra(Intent.EXTRA_KEY_EVENT,new KeyEvent(KeyEvent.ACTION_UP,key)); sendBroadcast(i); }

    String clip(String value, int max) { if (value == null) return ""; return value.length() > max ? value.substring(0,max-1) + "…" : value; }

    class Dashboard extends View {
        Paint p=new Paint(3); Canvas c; float sx,sy; long downAt; String track="Your music", artist="Open your music app"; RectF music=new RectF(), map=new RectF();
        Dashboard(Context ctx){super(ctx); setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        int col(String s){return Color.parseColor(s);} void fill(float x,float y,float w,float h,int color,float rad){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(x,y,x+w,y+h,rad,rad,p);} void txt(String s,float x,float y,float size,int color,boolean bold){p.setColor(color);p.setTextSize(size);p.setTypeface(bold?Typeface.create("sans-serif",1):Typeface.create("sans-serif",0));p.setStyle(Paint.Style.FILL);c.drawText(s,x,y,p);} void line(float x,float y,float x2,float y2,int color,float sw){p.setColor(color);p.setStrokeWidth(sw);p.setStyle(Paint.Style.STROKE);c.drawLine(x,y,x2,y2,p);p.setStyle(Paint.Style.FILL);}
        @Override protected void onDraw(Canvas canvas){ super.onDraw(canvas); c=canvas; sx=getWidth()/1024f; sy=getHeight()/600f; c.save(); c.scale(sx,sy);
            p.setShader(new LinearGradient(0,0,1024,600,col("#050912"),col("#101d32"),Shader.TileMode.CLAMP)); c.drawRect(0,0,1024,600,p); p.setShader(null);
            // subtle horizon
            p.setColor(col("#14233a")); Path hill=new Path(); hill.moveTo(0,500);hill.lineTo(180,435);hill.lineTo(300,480);hill.lineTo(470,390);hill.lineTo(610,470);hill.lineTo(780,410);hill.lineTo(1024,465);hill.lineTo(1024,600);hill.lineTo(0,600);hill.close();c.drawPath(hill,p);
            txt("◈",28,49,30,col("#eaf1ff"),true); line(88,20,88,565,col("#33425a"),1);
            txt("➤",31,145,29,col("#dce7f8"),true); txt("♫",29,229,34,col("#dce7f8"),true); txt("▣",30,312,28,col("#dce7f8"),true); txt("⚙",28,397,30,col("#dce7f8"),true);
            txt("BT  •  WI-FI  •  MEDIA",725,43,13,col("#9aaac2"),true); txt(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),900,48,25,col("#f4f7ff"),true);
            music.set(105,70,555,385); map.set(675,70,1005,385);
            fill(105,70,555,315,col("#e8141b29"),24); fill(675,70,330,315,col("#e8141b29"),24);
            fill(125,92,160,160,col("#253b58"),18); if (albumArt != null) { p.setColor(Color.WHITE); c.drawBitmap(albumArt, null, new RectF(125,92,285,252), p); }
            else { txt("♫",177,184,66,col("#9bb3d6"),true); txt("TENGER",151,225,15,col("#f1f5ff"),true); }
            txt(clip(currentTrack, 34),310,130,27,col("#f5f7ff"),true); txt(clip(currentArtist, 38),310,165,18,col("#aab8ce"),false); txt(activeController == null ? "Media session unavailable" : "LIVE MEDIA SESSION",310,199,14,col("#7f91ad"),false);
            fill(125,278,510,4,col("#43516a"),3); fill(125,278,180,4,col("#dce7fa"),3); txt("--:--",125,305,14,col("#aab8ce"),false); txt("--:--",595,305,14,col("#aab8ce"),false);
            txt("⤨",145,354,30,col("#dce7fa"),true); txt("|◀",245,354,28,col("#f4f7ff"),true); fill(335,315,66,66,col("#24344d"),36); txt(isPlaying ? "Ⅱ" : "▶",357,358,28,col("#ffffff"),true); txt("▶|",445,354,28,col("#f4f7ff"),true); txt("↻",555,354,29,col("#dce7fa"),true);
            // Navigation card
            for(int i=0;i<5;i++){ line(675,125+i*48,1005,95+i*48,col("#263750"),2); }
            line(700,360,950,105,col("#347cff"),6); fill(820,260,55,55,col("#2469d8"),30); txt("▲",833,297,27,col("#ffffff"),true);
            fill(692,88,205,76,col("#123f3a"),15); txt("↑  NAVIGATION",710,119,18,col("#effffb"),true); txt("Tap to open Maps",710,145,14,col("#b7d8d0"),false);
            txt(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),112,485,70,col("#f5f7ff"),true); txt(new SimpleDateFormat("EEE, dd MMM",Locale.getDefault()).format(new Date()),115,523,23,col("#aab8ce"),false);
            String[] labels={"Maps","YouTube","Spotify","Music","Apps"}; String[] icons={"➤","▶","≋","♫","•••"}; int[] xs={420,535,650,765,880};
            for(int i=0;i<5;i++){fill(xs[i],415,100,115,col("#dc172337"),18);txt(icons[i],xs[i]+32,468,30,col("#edf4ff"),true);txt(labels[i],xs[i]+20,505,16,col("#d8e2f2"),true);}
            txt("TENGER DRIVE  •  ANDROID HOME",108,574,11,col("#63748f"),true);
            c.restore(); postInvalidateDelayed(1000);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){ if(e.getAction()!=MotionEvent.ACTION_UP)return true; float x=e.getX()/sx,y=e.getY()/sy;
            if(x<90){if(y<75){} else if(y<165)openMaps(); else if(y<250)openApp("com.spotify.music"); else if(y<330)openApp("com.android.dialer"); else requestMediaAccess(); return true;}
            if(y>415){if(x<520)openMaps(); else if(x<635)openApp("com.google.android.youtube"); else if(x<750)openApp("com.spotify.music"); else if(x<865)openApp("com.google.android.music"); else showApps(); return true;}
            if(x>675&&y<385){openMaps();return true;} if(x<660&&y>310){ if(x<220)media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); else if(x<325)media(KeyEvent.KEYCODE_MEDIA_PREVIOUS); else if(x<420)media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); else if(x<520)media(KeyEvent.KEYCODE_MEDIA_NEXT); else media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); return true;} return true;
        }
    }
}
