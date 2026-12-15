package com.anup.insecurebankv2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Deliberately exported receiver for the local security lab.
 * It accepts only a harmless ping and never performs account actions.
 */
public class LabPingReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && "com.anup.insecurebankv2.LAB_PING".equals(intent.getAction())) {
            Log.i("InsecureBankLab", "LAB_PING received (demo event only)");
        }
    }
}
