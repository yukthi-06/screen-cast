package com.vypeensoft.screencast;

import android.app.Application;
import com.vypeensoft.screencast.utils.Logger;

public class ScreenCastApplication extends Application {
    
    @Override
    public void onCreate() {
        super.onCreate();
        Logger.init();
    }
}
