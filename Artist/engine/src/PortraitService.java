package local.artist.engine;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.support.wearable.complications.*;

public final class PortraitService extends ComplicationProviderService {
    @Override public void onComplicationUpdate(int id,int type,ComplicationManager manager) {
        Registration.finishSetup(this);
        if(type!=ComplicationData.TYPE_LONG_TEXT) { manager.noUpdateRequired(id); return; }
        ArtistApp app=(ArtistApp)getApplication();
        app.prepare();
        PortraitFrame frame=app.frame();
        manager.updateComplicationData(id,new ComplicationData.Builder(type)
            .setLongText(ComplicationText.plainText(frame.marker))
            .setContentDescription(ComplicationText.plainText(getString(local.artist.watchface.R.string.tap_description)))
            .setSmallImage(frame.image).setImageStyle(ComplicationData.IMAGE_STYLE_PHOTO)
            .setBurnInProtectionSmallImage(frame.image).setTapAction(frame.tap).build());
    }
    @Override public void onComplicationDeactivated(int id) { ((ArtistApp)getApplication()).deactivate(); }
}
