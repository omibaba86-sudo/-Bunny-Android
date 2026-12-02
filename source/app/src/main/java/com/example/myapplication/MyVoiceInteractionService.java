
package com.example.myapplication;

import android.service.voice.VoiceInteractionService;

public class MyVoiceInteractionService extends VoiceInteractionService {

    @Override
    public void onReady() {
        super.onReady();

        // Bunny Voice Assistant ready
    }

    @Override
    public void onShutdown() {
        super.onShutdown();

        // Bunny Voice Assistant shutdown
    }
}
