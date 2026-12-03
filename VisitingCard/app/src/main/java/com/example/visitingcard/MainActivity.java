package com.example.visitingcard;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Main Activity for the USIU-Africa digital visiting card.
 * The whole card is defined in res/layout/activity_main.xml.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
