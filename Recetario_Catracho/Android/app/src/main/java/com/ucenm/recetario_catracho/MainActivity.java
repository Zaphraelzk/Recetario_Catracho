package com.ucenm.recetario_catracho;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ScrollView;

import androidx.appcompat.app.AppCompatActivity;

import com.ucenm.recetario_catracho.activities.RecetasActivity;

public class MainActivity extends AppCompatActivity {

    private Button btnNavInicio;
    private Button btnNavMenu;
    private Button btnVerRecetas;
    private ScrollView scrollInicio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inicializar navegación y botones de la pantalla de inicio.
        btnNavInicio = findViewById(R.id.btnNavInicio);
        btnNavMenu = findViewById(R.id.btnNavMenu);
        btnVerRecetas = findViewById(R.id.btnVerRecetas);
        scrollInicio = findViewById(R.id.scrollInicio);

        // Inicio mantiene al usuario en la pantalla principal y vuelve arriba.
        btnNavInicio.setOnClickListener(v -> scrollInicio.smoothScrollTo(0, 0));

        // Menú abre la lista de recetas.
        btnNavMenu.setOnClickListener(v -> abrirMenu());

        // Abrir la lista de recetas
        btnVerRecetas.setOnClickListener(v -> abrirMenu());

    }

    private void abrirMenu() {
        Intent intent = new Intent(MainActivity.this, RecetasActivity.class);
        startActivity(intent);
    }
}
