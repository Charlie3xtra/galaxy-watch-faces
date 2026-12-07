package local.artist.engine;
import android.app.PendingIntent;
import android.content.*;
import android.graphics.drawable.Icon;
import com.google.wear.services.complications.*;

final class PortraitFrame {
    final Icon image;
    final PendingIntent tap;
    final String marker;
    PortraitFrame(Icon image, PendingIntent tap, String marker) {
        this.image=image;
        this.tap=tap;
        this.marker=marker;
    }
    ComplicationData data(Context context,ComponentName provider) {
        return new ComplicationData.Builder(android.support.wearable.complications.ComplicationData.TYPE_LONG_TEXT)
            .setDataSource(provider).setLongText(new PlainComplicationText(marker))
            .setContentDescription(new PlainComplicationText(context.getString(local.artist.watchface.R.string.tap_description)))
            .setSmallImage(image).setSmallImageStyle(ComplicationData.IMAGE_STYLE_PHOTO)
            .setBurnInProtectionSmallImage(image).setTapAction(tap).build();
    }
}
