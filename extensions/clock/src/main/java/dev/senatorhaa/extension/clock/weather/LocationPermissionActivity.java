package dev.senatorhaa.extension.clock.weather;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** Asks for the approximate location for the local weather, then asks the app to reload it. */
public final class LocationPermissionActivity extends Activity {
    /** The Clock's own action for "local weather changed". */
    static final String LOCAL_WEATHER_UPDATE = "com.android.deskclock.action.WEATHER_LOCAL_RUNTIME_DATA_UPDATE";
    private static final int REQUEST = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (LocalLocation.isPermitted(this)) {
            refreshWeather();
            setResult(RESULT_OK);
            finish();
            return;
        }
        requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (LocalLocation.isPermitted(this)) {
            refreshWeather();
            setResult(RESULT_OK);
        } else if (grantResults.length > 0 && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            // Android no longer shows the dialog, so open the app's system settings.
            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)));
        }
        finish();
    }

    private void refreshWeather() {
        sendBroadcast(new Intent(LOCAL_WEATHER_UPDATE).setPackage(getPackageName()));
    }
}
