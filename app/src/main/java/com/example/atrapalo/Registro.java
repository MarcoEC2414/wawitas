package com.example.atrapalo;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class Registro extends AppCompatActivity {

    private static final String SUPABASE_URL = "https://xunlpquubrbnwqfcebbr.supabase.co";
    private static final String SUPABASE_PUBLISHABLE_KEY = "sb_publishable_2HywmS4WZpOwkKsqMIOHkA_vTDzUC-_";
    private static final String SUPABASE_TABLE = "registro";

    EditText nombre, distrito, correo, contra;
    Button aceptar, irLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        // Vincular vistas
        nombre = findViewById(R.id.nombre);
        distrito = findViewById(R.id.distrito);
        correo = findViewById(R.id.correo);
        contra = findViewById(R.id.contra);

        aceptar = findViewById(R.id.aceptar);
        irLogin = findViewById(R.id.irLogin);

        // BOTÓN REGISTRARSE
        aceptar.setOnClickListener(v -> {
            String nombreTxt = nombre.getText().toString().trim();
            String distritoTxt = distrito.getText().toString().trim();
            String correoTxt = correo.getText().toString().trim();
            String contraTxt = contra.getText().toString().trim();

            // VALIDACIONES
            if (nombreTxt.isEmpty()) {
                nombre.setError("Ingresa tu nombre");
                nombre.requestFocus();
                return;
            }

            if (distritoTxt.isEmpty()) {
                distrito.setError("Ingresa tu distrito");
                distrito.requestFocus();
                return;
            }

            if (correoTxt.isEmpty()) {
                correo.setError("Ingresa tu correo");
                correo.requestFocus();
                return;
            }

            if (!correoTxt.contains("@")) {
                correo.setError("El correo debe contener '@'");
                correo.requestFocus();
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(correoTxt).matches()) {
                correo.setError("Correo inválido");
                correo.requestFocus();
                return;
            }

            if (contraTxt.isEmpty()) {
                contra.setError("Ingresa una contraseña");
                contra.requestFocus();
                return;
            }

            Toast.makeText(Registro.this, "Enviando datos a Supabase...", Toast.LENGTH_SHORT).show();

            registrarUsuario(nombreTxt, distritoTxt, correoTxt, contraTxt);
        });

        // BOTÓN PARA VOLVER AL LOGIN
        irLogin.setOnClickListener(v -> {
            Intent intent = new Intent(Registro.this, login.class);
            startActivity(intent);
            finish();
        });
    }

    // MÉTODO PARA REGISTRAR USUARIO EN SUPABASE
    private void registrarUsuario(String nombre, String distrito, String correo, String contra) {

        OkHttpClient client = new OkHttpClient();

        try {
            JSONObject json = new JSONObject();
            json.put("nombre", nombre);
            json.put("distrito", distrito);
            json.put("correo", correo);
            json.put("contra", contra);

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(SUPABASE_URL + "/rest/v1/" + SUPABASE_TABLE)
                    .addHeader("apikey", SUPABASE_PUBLISHABLE_KEY)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(Call call, IOException e) {
                    Log.d("SUPABASE", "ERROR: " + e.getMessage());
                    runOnUiThread(() ->
                            Toast.makeText(Registro.this,
                                    "Error de conexión: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show()
                    );
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String respuesta = response.body().string();
                    Log.d("SUPABASE", "CODIGO: " + response.code());
                    Log.d("SUPABASE", "RESPUESTA: " + respuesta);

                    runOnUiThread(() ->
                            Toast.makeText(Registro.this,
                                    "Usuario registrado correctamente",
                                    Toast.LENGTH_LONG).show()
                    );
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}