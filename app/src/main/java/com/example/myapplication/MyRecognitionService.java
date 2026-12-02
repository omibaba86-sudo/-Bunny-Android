package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionService;

public class MyRecognitionService extends RecognitionService {

    @Override
    protected void onStartListening(Intent recognizerIntent, Callback listener) {
        // Speech recognition will be connected later.
    }

    @Override
    protected void onStopListening(Callback listener) {
    }

    @Override
    protected void onCancel(Callback listener) {
    }
}