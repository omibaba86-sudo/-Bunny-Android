
package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.service.voice.VoiceInteractionSession;
import android.service.voice.VoiceInteractionSessionService;

public class MyVoiceInteractionSessionService
        extends VoiceInteractionSessionService {

    @Override
    public VoiceInteractionSession onNewSession(Bundle args) {

        return new VoiceInteractionSession(this) {

            @Override
            public void onShow(Bundle args, int showFlags) {
                super.onShow(args, showFlags);

                Intent intent = new Intent(
                        getContext(),
                        MainActivity.class
                );

                intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);

                startAssistantActivity(intent);
            }
        };
    }
}
