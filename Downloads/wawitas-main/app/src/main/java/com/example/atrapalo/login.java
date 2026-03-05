package com.example.atrapalo;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import okhttp3.*;

import java.io.IOException;

public class login extends AppCompatActivity {

    private static final String SUPABASE_URL = "https://xunlpquubrbnwqfcebbr.supabase.co";
    private static final String SUPABASE_KEY = "sb_publishable_2HywmS4WZpOwkKsqMIOHkA_vTDzUC-_";

    TextView registrarse;
    Button btnLogin;
    EditText correo, contra;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        registrarse = findViewById(R.id.textView2);
        btnLogin = findViewById(R.id.btnLogin);

        correo = findViewById(R.id.etUsuario);
        contra = findViewById(R.id.etPassword);

        registrarse.setOnClickListener(v -> {

            Intent intent = new Intent(login.this, Registro.class);
            startActivity(intent);

        });

        btnLogin.setOnClickListener(v -> {

            String correoTxt = correo.getText().toString().trim();
            String contraTxt = contra.getText().toString().trim();

            // Validar campos vacíos
            if(correoTxt.isEmpty() || contraTxt.isEmpty()){

                Toast.makeText(login.this,
                        "Complete todos los campos",
                        Toast.LENGTH_SHORT).show();
                return;

            }

            verificarLogin(correoTxt, contraTxt);

        });
    }

    public void verificarLogin(String correoTxt, String contraTxt) {

        OkHttpClient client = new OkHttpClient();

        String url = SUPABASE_URL + "/rest/v1/registro?correo=eq." +
                correoTxt + "&contra=eq." + contraTxt;

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Content-Type","application/json")
                .get()
                .build();

        client.newCall(request).enqueue(new Callback() {

            @Override
            public void onFailure(Call call, IOException e) {

                runOnUiThread(() ->
                        Toast.makeText(login.this,
                                "Error de conexión",
                                Toast.LENGTH_LONG).show()
                );

            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {

                String respuesta = response.body().string();

                Log.d("SUPABASE", respuesta);

                runOnUiThread(() -> {

                    if(respuesta.equals("[]")){

                        Toast.makeText(login.this,
                                "Usuario o contraseña incorrectos",
                                Toast.LENGTH_LONG).show();

                    }else{

                        Toast.makeText(login.this,
                                "Login correcto",
                                Toast.LENGTH_SHORT).show();

                        Intent intent = new Intent(login.this, MainActivity.class);
                        startActivity(intent);
                        finish();

                    }

                });
            }
        });
    }
}