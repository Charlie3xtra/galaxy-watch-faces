package local.artist.engine;

import android.app.Activity;
import local.artist.watchface.R;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.Gravity;
import android.widget.*;
import com.google.wear.Sdk;
import com.google.wear.services.watchfaces.watchfacepush.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.function.Consumer;

final class Registration {
    private final android.content.Context context;
    private final Consumer<WatchFaceSlot> success;
    private final Consumer<Throwable> error;
    private WatchFacePushManager manager;
    private ParcelFileDescriptor upload;
    Registration(android.content.Context context, Consumer<WatchFaceSlot> success, Consumer<Throwable> error) {
        this.context=context; this.success=face->{close();success.accept(face);}; this.error=error;
    }
    private void close(){if(upload!=null){try{upload.close();}catch(IOException ignored){} upload=null;}}
    private void fail(Throwable err){close();error.accept(err);}
    private <T,E extends Throwable> OutcomeReceiver<T,E> callback(Consumer<T> ok) {
        return new OutcomeReceiver<T,E>() {
            public void onResult(T value){try{ok.accept(value);}catch(RuntimeException err){fail(err);}}
            public void onError(E err){fail(err);}
        };
    }
    static void finishSetup(android.content.Context context) {
        android.content.ComponentName alias=new android.content.ComponentName(context,"local.artist.engine"+".FirstRun");
        PackageManager pm=context.getPackageManager();
        if(pm.getComponentEnabledSetting(alias)!=PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            pm.setComponentEnabledSetting(alias,PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
    }
    void run(){
        try {
            manager=Sdk.getWearManager(context,WatchFacePushManager.class);
            if(manager==null){fail(new IllegalStateException("Watch Face Push unavailable"));return;}
        manager.listWatchFaceSlots(context.getMainExecutor(),callback((ListWatchFaceSlotsResponse response)->{
            for(WatchFaceSlot face:response.getInstalledWatchFaceSlots()){
                if(face.getPackageName().equals(context.getPackageName()+".watchfacepush.portrait") && face.getVersionCode()>=9){success.accept(face);return;}
                if(face.getPackageName().equals(context.getPackageName()+".watchfacepush.artist") || face.getPackageName().equals(context.getPackageName()+".watchfacepush.portrait")){

                    push(face.getSlotId());return;
                }
            }
            push(null);
        }));
        } catch(RuntimeException err){fail(err);}
    }
    private void push(String id) {
        try {
            File file=File.createTempFile("watchface-", ".apk", context.getCacheDir());
            try(InputStream in=context.getAssets().open("default_watchface.apk")){Files.copy(in,file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
            String token;
            try(BufferedReader in=new BufferedReader(new InputStreamReader(context.getAssets().open("push-token.txt"),StandardCharsets.UTF_8))){token=in.readLine().trim();}
            { upload=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY); file.delete();
                if(id==null)manager.addWatchFace(upload,token,context.getMainExecutor(),callback(success));
                else manager.updateWatchFace(id,upload,token,context.getMainExecutor(),callback(success));
            }
        }catch(Exception err){fail(err);}
    }
}
