package local.artist.engine;

import android.app.*;
import android.graphics.drawable.Icon;
import android.content.*;
import android.os.PowerManager;
import java.util.Random;

public final class ArtistApp extends Application {
    private SharedPreferences prefs;
    boolean listening;
    private final Random rng=new java.security.SecureRandom();

    static final long HOUR=3600000L;
    static String encode(int[] cfg) {
        StringBuilder b=new StringBuilder();
        for(int value:cfg) b.append((char)('A'+value));
        return b.toString();
    }
    static int[] decode(String key) {
        int[] cfg=new int[8];
        for(int i=0;i<cfg.length;i++) cfg[i]=key.charAt(i)-'A';
        return cfg;
    }
    @Override public void onCreate() {
        super.onCreate();
        prefs=getSharedPreferences("morph",MODE_PRIVATE);
        registerReceiver(new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i) {
                if(prefs.getBoolean("active",false) && expired()) {
                    android.util.Log.i("ArtistMorph","expired wake"); advance(); requestUpdate();
                }
            }
        },new IntentFilter(Intent.ACTION_SCREEN_ON),Context.RECEIVER_NOT_EXPORTED);
    }
    private boolean expired() {
        long now=android.os.SystemClock.elapsedRealtime();
        int boot=android.provider.Settings.Global.getInt(getContentResolver(),"boot_count",-1);
        if(boot!=prefs.getInt("boot",boot)) return true;
        long deadline=prefs.getLong("deadline",Long.MAX_VALUE);
        return now>deadline;
    }
    void prepare() {
        prefs.edit().putBoolean("active",true).apply();
        if(!prefs.contains("deadline")) markDeadline(prefs.edit()).apply();
        // Only a wake notification or a tap advances the current portrait.
    }
    void deactivate() { prefs.edit().putBoolean("active",false).apply(); }
    String current() { return prefs.getString("current",encode(Morph.FIRST)); }
    String previous() { return prefs.getString("previous",current()); }
    boolean forward() { return prefs.getBoolean("forward",false); }
    private SharedPreferences.Editor markDeadline(SharedPreferences.Editor edit) {
        return edit.putLong("deadline",android.os.SystemClock.elapsedRealtime()+HOUR)
            .putInt("boot",android.provider.Settings.Global.getInt(getContentResolver(),"boot_count",-1));
    }
    void advance() {
        String old=current();
        markDeadline(prefs.edit()).putString("previous",old)
            .putString("current",encode(Morph.next(rng,decode(old))))
            .putBoolean("forward",!forward()).commit();
    }
    private String cachedKey="";
    private byte[] cachedAtlas;
    private Portrait painter;
    PortraitFrame frame() {
        ArtistApp app=this;
        String prev=app.previous(), next=app.current();
        boolean forward=app.forward();
        String key=prev+next+forward;
        try {
            if(!key.equals(cachedKey)) {
                if(painter==null) painter=new Portrait(app);
                cachedAtlas=painter.atlas(ArtistApp.decode(prev),ArtistApp.decode(next),forward);
                cachedKey=key;
            }
        } catch(java.io.IOException err) { throw new IllegalStateException(err); }
        PendingIntent tap=PendingIntent.getBroadcast(app,0,new Intent(app,Tap.class).setAction("local.artist.NEXT"),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Icon image=Icon.createWithData(cachedAtlas,0,cachedAtlas.length);
        return new PortraitFrame(image,tap,forward?"A":"B");
    }
    void requestUpdate() {
        try {
            com.google.wear.services.complications.ComplicationsManager manager=com.google.wear.Sdk.getWearManager(
                this,com.google.wear.services.complications.ComplicationsManager.class);
            if(manager==null){legacyUpdate();return;}
            ComponentName provider=new ComponentName(this,PortraitService.class);
            manager.getActiveComplicationConfigsAsync(getMainExecutor(),new android.os.OutcomeReceiver<java.util.List<com.google.wear.services.complications.ActiveComplicationConfig>,Throwable>(){
                public void onResult(java.util.List<com.google.wear.services.complications.ActiveComplicationConfig> configs){
                    boolean found=false;
                    for(com.google.wear.services.complications.ActiveComplicationConfig entry:configs){
                        com.google.wear.services.complications.ComplicationSlotConfig slot=entry.getConfig();
                        if(!provider.equals(slot.getProviderComponent()) || slot.getDataType()!=android.support.wearable.complications.ComplicationData.TYPE_LONG_TEXT)continue;
                        found=true;
                        manager.updateComplication(slot.getId(),frame().data(ArtistApp.this,provider),getMainExecutor(),new android.os.OutcomeReceiver<Void,Throwable>(){
                            public void onResult(Void result){}
                            public void onError(Throwable error){legacyUpdate();}
                        });
                    }
                    if(!found)legacyUpdate();
                }
                public void onError(Throwable error){legacyUpdate();}
            });
        } catch(RuntimeException | LinkageError error){legacyUpdate();}
    }
    private void legacyUpdate() {
        String prefix="android.support.wearable.complications.";
        Intent refresh=new Intent(prefix+"ACTION_REQUEST_UPDATE_ALL").setPackage("com.google.android.wearable.app");
        refresh.putExtra(prefix+"EXTRA_PROVIDER_COMPONENT",new ComponentName(this,PortraitService.class));
        PendingIntent identity=PendingIntent.getBroadcast(this,1,new Intent(this,Tap.class).setAction("identity"),
            PendingIntent.FLAG_IMMUTABLE);
        refresh.putExtra(prefix+"EXTRA_PENDING_INTENT",identity);
        sendBroadcast(refresh);
    }
}





