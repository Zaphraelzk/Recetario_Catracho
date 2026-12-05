package com.ucenm.recetario_catracho.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.ucenm.recetario_catracho.R;
import com.ucenm.recetario_catracho.model.Receta;
import com.ucenm.recetario_catracho.network.RetrofitClient;
import com.ucenm.recetario_catracho.repository.RecetaRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetalleActivity extends AppCompatActivity {

    private static final int REQUEST_EDITAR_RECETA = 2001;

    private ImageView imgDetalle;
    private TextView txtNombre;
    private TextView txtCategoria;
    private TextView txtDificultad;
    private TextView txtTiempo;
    private TextView txtPorciones;
    private TextView txtIngredientes;
    private TextView txtPasos;
    private TextView txtVideoEstado;

    private Button btnEditar;
    private Button btnEliminar;
    private Button btnEscucharIngredientes;
    private Button btnEscucharPasos;
    private Button btnModoCocina;
    private Button btnDetenerVoz;
    private Spinner spVelocidadVoz;
    private VideoView videoViewReceta;

    private int recetaId;
    private RecetaRepository repository;

    private TextToSpeech textToSpeech;
    private boolean ttsDisponible;
    private AlertDialog dialogModoCocina;
    private TextView txtPasoActualDialogo;
    private TextView txtContadorPasosDialogo;
    private Button btnAnteriorDialogo;
    private Button btnSiguienteDialogo;
    private Button btnRepetirDialogo;
    private List<String> pasosCocina = new ArrayList<>();
    private int indicePasoActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle);

        repository = new RecetaRepository();
        inicializarVistas();
        configurarBotones();
        configurarVelocidadVoz();
        inicializarTextoAVoz();

        recetaId = getIntent().getIntExtra("RECETA_ID", -1);
        if (recetaId <= 0) {
            Toast.makeText(
                    this,
                    "No se recibió un ID válido de la receta.",
                    Toast.LENGTH_LONG
            ).show();
            finish();
            return;
        }

        cargarDetalle();
    }

    private void inicializarVistas() {
        imgDetalle = findViewById(R.id.imgDetalle);
        txtNombre = findViewById(R.id.txtNombreDetalle);
        txtCategoria = findViewById(R.id.txtCategoriaDetalle);
        txtDificultad = findViewById(R.id.txtDificultadDetalle);
        txtTiempo = findViewById(R.id.txtTiempoDetalle);
        txtPorciones = findViewById(R.id.txtPorcionesDetalle);
        txtIngredientes = findViewById(R.id.txtIngredientesDetalle);
        txtPasos = findViewById(R.id.txtPasosDetalle);
        txtVideoEstado = findViewById(R.id.txtVideoEstado);
        videoViewReceta = findViewById(R.id.videoViewReceta);

        btnEditar = findViewById(R.id.btnEditarReceta);
        btnEliminar = findViewById(R.id.btnEliminarReceta);
        btnEscucharIngredientes = findViewById(R.id.btnEscucharIngredientes);
        btnEscucharPasos = findViewById(R.id.btnEscucharPasos);
        btnModoCocina = findViewById(R.id.btnModoCocina);
        btnDetenerVoz = findViewById(R.id.btnDetenerVoz);
        spVelocidadVoz = findViewById(R.id.spVelocidadVoz);

        Button btnVolver = findViewById(R.id.btnVolverDetalle);
        btnVolver.setOnClickListener(v -> finish());
    }

    private void configurarBotones() {
        btnEditar.setOnClickListener(v -> abrirFormularioEdicion());
        btnEliminar.setOnClickListener(v -> confirmarEliminacion());
        btnEscucharIngredientes.setOnClickListener(v -> escucharIngredientes());
        btnEscucharPasos.setOnClickListener(v -> escucharPasos());
        btnModoCocina.setOnClickListener(v -> abrirModoCocina());
        btnDetenerVoz.setOnClickListener(v -> detenerLectura());
    }

    private void configurarVelocidadVoz() {
        String[] velocidades = {"Lenta", "Normal", "Rápida"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                velocidades
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spVelocidadVoz.setAdapter(adapter);
        spVelocidadVoz.setSelection(1);
        spVelocidadVoz.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                aplicarVelocidadVoz();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // La velocidad normal es el valor predeterminado.
            }
        });
    }

    private void inicializarTextoAVoz() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || textToSpeech == null) {
                ttsDisponible = false;
                Toast.makeText(
                        this,
                        "No se pudo iniciar el lector de voz del dispositivo.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            int resultadoIdioma = textToSpeech.setLanguage(new Locale("es", "HN"));
            if (resultadoIdioma < TextToSpeech.LANG_AVAILABLE) {
                resultadoIdioma = textToSpeech.setLanguage(new Locale("es", "ES"));
            }

            ttsDisponible = resultadoIdioma >= TextToSpeech.LANG_AVAILABLE;
            if (ttsDisponible) {
                textToSpeech.setPitch(1.0f);
                aplicarVelocidadVoz();
            } else {
                Toast.makeText(
                        this,
                        "El dispositivo no tiene instalada una voz en español. Instala los datos de voz en Ajustes.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void aplicarVelocidadVoz() {
        if (textToSpeech == null || !ttsDisponible || spVelocidadVoz == null) {
            return;
        }

        int seleccion = spVelocidadVoz.getSelectedItemPosition();
        float velocidad;
        if (seleccion == 0) {
            velocidad = 0.75f;
        } else if (seleccion == 2) {
            velocidad = 1.25f;
        } else {
            velocidad = 1.0f;
        }
        textToSpeech.setSpeechRate(velocidad);
    }

    private boolean comprobarLectorDisponible() {
        if (!ttsDisponible || textToSpeech == null) {
            Toast.makeText(
                    this,
                    "El lector de voz todavía no está disponible. Comprueba los datos de voz en español.",
                    Toast.LENGTH_LONG
            ).show();
            return false;
        }
        return true;
    }

    private void hablar(String texto) {
        if (!comprobarLectorDisponible()) {
            return;
        }
        if (texto == null || texto.trim().isEmpty()) {
            Toast.makeText(this, "No hay texto para leer.", Toast.LENGTH_SHORT).show();
            return;
        }

        aplicarVelocidadVoz();
        textToSpeech.speak(
                texto.trim(),
                TextToSpeech.QUEUE_FLUSH,
                null,
                "recetario-" + System.currentTimeMillis()
        );
    }

    private void escucharIngredientes() {
        String ingredientes = txtIngredientes.getText().toString().trim();
        if (ingredientes.isEmpty() || "No disponible".equalsIgnoreCase(ingredientes)) {
            Toast.makeText(this, "Esta receta no tiene ingredientes para leer.", Toast.LENGTH_SHORT).show();
            return;
        }
        hablar("Ingredientes de " + txtNombre.getText().toString() + ". " + ingredientes);
    }

    private void escucharPasos() {
        List<String> pasos = obtenerPasos();
        if (pasos.isEmpty()) {
            Toast.makeText(this, "Esta receta no tiene pasos para leer.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!comprobarLectorDisponible()) {
            return;
        }

        aplicarVelocidadVoz();
        textToSpeech.speak(
                "Preparación de " + txtNombre.getText().toString(),
                TextToSpeech.QUEUE_FLUSH,
                null,
                "recetario-preparacion"
        );
        for (int i = 0; i < pasos.size(); i++) {
            textToSpeech.speak(
                    "Paso " + (i + 1) + " de " + pasos.size() + ". " + pasos.get(i),
                    TextToSpeech.QUEUE_ADD,
                    null,
                    "recetario-paso-" + (i + 1)
            );
        }
    }

    private void detenerLectura() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            Toast.makeText(this, "Lectura detenida.", Toast.LENGTH_SHORT).show();
        }
    }

    private List<String> obtenerPasos() {
        List<String> resultado = new ArrayList<>();
        String texto = txtPasos.getText() == null ? "" : txtPasos.getText().toString();
        String[] lineas = texto.split("\\r?\\n");

        for (String linea : lineas) {
            String paso = linea.trim().replaceFirst("^(?:\\d+\\s*[.)-]\\s*|[-•*]\\s*)", "");
            if (!paso.isEmpty() && !"No disponible".equalsIgnoreCase(paso)) {
                resultado.add(paso);
            }
        }

        return resultado;
    }

    private void abrirModoCocina() {
        pasosCocina = obtenerPasos();
        if (pasosCocina.isEmpty()) {
            Toast.makeText(this, "Esta receta no tiene pasos para leer.", Toast.LENGTH_SHORT).show();
            return;
        }

        indicePasoActual = 0;
        LinearLayout contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        contenido.setPadding(padding, dp(8), padding, padding);

        txtContadorPasosDialogo = new TextView(this);
        txtContadorPasosDialogo.setTextColor(getColor(R.color.catracho_terracota));
        txtContadorPasosDialogo.setTextSize(12);
        txtContadorPasosDialogo.setGravity(Gravity.CENTER);

        txtPasoActualDialogo = new TextView(this);
        txtPasoActualDialogo.setTextColor(getColor(R.color.catracho_marron));
        txtPasoActualDialogo.setTextSize(19);
        txtPasoActualDialogo.setLineSpacing(dp(4), 1.0f);
        txtPasoActualDialogo.setPadding(0, dp(14), 0, dp(18));

        contenido.addView(txtContadorPasosDialogo);
        contenido.addView(txtPasoActualDialogo);

        LinearLayout filaBotones = new LinearLayout(this);
        filaBotones.setOrientation(LinearLayout.HORIZONTAL);
        filaBotones.setGravity(Gravity.CENTER);

        btnAnteriorDialogo = new Button(this);
        btnAnteriorDialogo.setText("Anterior");
        btnAnteriorDialogo.setAllCaps(false);
        btnRepetirDialogo = new Button(this);
        btnRepetirDialogo.setText("Repetir");
        btnRepetirDialogo.setAllCaps(false);
        btnSiguienteDialogo = new Button(this);
        btnSiguienteDialogo.setText("Siguiente");
        btnSiguienteDialogo.setAllCaps(false);

        filaBotones.addView(btnAnteriorDialogo, new LinearLayout.LayoutParams(0, dp(48), 1));
        filaBotones.addView(btnRepetirDialogo, new LinearLayout.LayoutParams(0, dp(48), 1));
        filaBotones.addView(btnSiguienteDialogo, new LinearLayout.LayoutParams(0, dp(48), 1));
        contenido.addView(filaBotones);

        dialogModoCocina = new AlertDialog.Builder(this)
                .setTitle("Modo cocina")
                .setView(contenido)
                .setNegativeButton("Cerrar", (dialog, which) -> detenerLecturaSilenciosamente())
                .create();

        dialogModoCocina.setOnShowListener(dialog -> {
            btnAnteriorDialogo.setOnClickListener(v -> {
                if (indicePasoActual > 0) {
                    indicePasoActual--;
                    mostrarPasoCocina(true);
                }
            });
            btnRepetirDialogo.setOnClickListener(v -> mostrarPasoCocina(true));
            btnSiguienteDialogo.setOnClickListener(v -> {
                if (indicePasoActual < pasosCocina.size() - 1) {
                    indicePasoActual++;
                    mostrarPasoCocina(true);
                }
            });
            mostrarPasoCocina(true);
        });

        dialogModoCocina.setOnDismissListener(dialog -> detenerLecturaSilenciosamente());
        dialogModoCocina.show();
    }

    private void mostrarPasoCocina(boolean leer) {
        if (pasosCocina.isEmpty() || txtPasoActualDialogo == null || txtContadorPasosDialogo == null) {
            return;
        }

        int numeroPaso = indicePasoActual + 1;
        int totalPasos = pasosCocina.size();
        txtContadorPasosDialogo.setText("PASO " + numeroPaso + " DE " + totalPasos);
        txtPasoActualDialogo.setText(pasosCocina.get(indicePasoActual));
        btnAnteriorDialogo.setEnabled(indicePasoActual > 0);
        btnSiguienteDialogo.setEnabled(indicePasoActual < totalPasos - 1);

        if (leer) {
            hablar("Paso " + numeroPaso + " de " + totalPasos + ". " + pasosCocina.get(indicePasoActual));
        }
    }

    private void detenerLecturaSilenciosamente() {
        if (textToSpeech != null) {
            textToSpeech.stop();
        }
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private void abrirFormularioEdicion() {
        Intent intent = new Intent(DetalleActivity.this, AgregarRecetaActivity.class);
        intent.putExtra("MODO_EDICION", true);
        intent.putExtra("RECETA_ID", recetaId);
        startActivityForResult(intent, REQUEST_EDITAR_RECETA);
    }

    private void cargarDetalle() {
        repository.obtenerReceta(recetaId, new Callback<Receta>() {
            @Override
            public void onResponse(Call<Receta> call, Response<Receta> response) {
                if (response.isSuccessful() && response.body() != null) {
                    mostrarReceta(response.body());
                } else {
                    Toast.makeText(
                            DetalleActivity.this,
                            "No se encontró la receta. HTTP " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<Receta> call, Throwable t) {
                Toast.makeText(
                        DetalleActivity.this,
                        "Error de conexión: " + mensajeError(t),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void mostrarReceta(Receta receta) {
        txtNombre.setText(textoSeguro(receta.getNombre()));
        txtCategoria.setText("Categoría: " + textoSeguro(receta.getCategoriaNombre()));
        txtDificultad.setText("Dificultad: " + nombreDificultad(receta.getDificultad()));
        txtTiempo.setText("Tiempo: " + receta.getTiempoPreparacionMin() + " minutos");
        txtPorciones.setText("Porciones: " + receta.getPorciones());
        txtIngredientes.setText(textoSeguro(receta.getIngredientes()));
        txtPasos.setText(textoSeguro(receta.getPasos()));

        cargarImagen();
        cargarVideo(receta);
    }

    private void cargarImagen() {
        String urlImagen = RetrofitClient.getImagenUrl(recetaId);
        Glide.with(this)
                .load(urlImagen)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .placeholder(R.drawable.ic_launcher_background)
                .error(R.drawable.ic_launcher_background)
                .centerCrop()
                .into(imgDetalle);
    }

    private void cargarVideo(Receta receta) {
        String rutaVideo = receta.getVideoRuta();
        if (rutaVideo == null || rutaVideo.trim().isEmpty()) {
            videoViewReceta.setVisibility(View.GONE);
            txtVideoEstado.setVisibility(View.VISIBLE);
            txtVideoEstado.setText("Esta receta todavía no tiene un video.");
            return;
        }

        txtVideoEstado.setVisibility(View.VISIBLE);
        txtVideoEstado.setText("Cargando video...");
        videoViewReceta.setVisibility(View.VISIBLE);

        MediaController controles = new MediaController(this);
        controles.setAnchorView(videoViewReceta);
        videoViewReceta.setMediaController(controles);
        videoViewReceta.setOnPreparedListener(mediaPlayer -> {
            txtVideoEstado.setVisibility(View.GONE);
            controles.show(0);
        });
        videoViewReceta.setOnErrorListener((mediaPlayer, what, extra) -> {
            videoViewReceta.setVisibility(View.GONE);
            txtVideoEstado.setVisibility(View.VISIBLE);
            txtVideoEstado.setText("No se pudo reproducir el video. Comprueba la conexión con la API y que el archivo sea MP4.");
            return true;
        });

        String urlVideo = RetrofitClient.getVideoUrl(recetaId);
        videoViewReceta.setVideoURI(Uri.parse(urlVideo));
    }

    private void confirmarEliminacion() {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar receta")
                .setMessage("¿Estás seguro de que deseas eliminar esta receta? Esta acción no se puede deshacer.")
                .setNegativeButton("CANCELAR", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("ELIMINAR", (dialog, which) -> eliminarReceta())
                .show();
    }

    private void eliminarReceta() {
        btnEliminar.setEnabled(false);
        btnEliminar.setText("ELIMINANDO...");

        repository.eliminarReceta(recetaId, new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(
                            DetalleActivity.this,
                            "Receta eliminada correctamente.",
                            Toast.LENGTH_LONG
                    ).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    restaurarBotonEliminar();
                    Toast.makeText(
                            DetalleActivity.this,
                            "No se pudo eliminar la receta. HTTP " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                restaurarBotonEliminar();
                Toast.makeText(
                        DetalleActivity.this,
                        "Error de conexión al eliminar: " + mensajeError(t),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void restaurarBotonEliminar() {
        btnEliminar.setEnabled(true);
        btnEliminar.setText("ELIMINAR");
    }

    private String nombreDificultad(int dificultad) {
        switch (dificultad) {
            case 1:
                return "Fácil";
            case 2:
                return "Media";
            case 3:
                return "Difícil";
            default:
                return "No disponible";
        }
    }

    private String textoSeguro(String valor) {
        return valor == null || valor.trim().isEmpty() ? "No disponible" : valor;
    }

    private String mensajeError(Throwable t) {
        return t == null || t.getMessage() == null ? "Error desconocido" : t.getMessage();
    }

    @Override
    protected void onPause() {
        if (videoViewReceta != null && videoViewReceta.isPlaying()) {
            videoViewReceta.pause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }
        if (videoViewReceta != null) {
            videoViewReceta.stopPlayback();
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EDITAR_RECETA && resultCode == RESULT_OK) {
            cargarDetalle();
        }
    }
}
