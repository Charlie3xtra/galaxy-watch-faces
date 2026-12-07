package local.hermes.maritime;
import android.app.job.*;
import android.content.*;
import android.util.Log;

public final class Upgrade extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) return;
        JobInfo job=new JobInfo.Builder(1,new ComponentName(context,Repair.class))
            .setOverrideDeadline(1000).build();
        context.getSystemService(JobScheduler.class).schedule(job);
    }
    public static final class Repair extends JobService {
        @Override public boolean onStartJob(JobParameters params) {
            new Registration(this,face->jobFinished(params,false),err->{
                Log.w("FaceUpgrade","Registration failed",err);
                jobFinished(params,true);
            }).run();
            return true;
        }
        @Override public boolean onStopJob(JobParameters params){return true;}
    }
}
