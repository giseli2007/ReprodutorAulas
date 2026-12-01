package com.example.reprodutoraulas;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private LinearLayout layoutSelecao, layoutReproducao;
    private RadioGroup radioGroupAulas;
    private RadioButton rbAula1, rbAula2;
    private Button btnReproduzir, btnEncerrar;
    private TextView txtTituloAulaAtual, txtTempo;
    private ProgressBar progressBarAula;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable atualizadorUI;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        solicitarPermissaoNotificacao();
        inicializarViews();
        configurarEventos();
        configurarAtualizadorProgresso();
    }

    private void solicitarPermissaoNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }
    }

    private void inicializarViews() {
        layoutSelecao = findViewById(R.id.layoutSelecao);
        layoutReproducao = findViewById(R.id.layoutReproducao);
        radioGroupAulas = findViewById(R.id.radioGroupAulas);
        rbAula1 = findViewById(R.id.rbAula1);
        rbAula2 = findViewById(R.id.rbAula2);
        btnReproduzir = findViewById(R.id.btnReproduzir);
        btnEncerrar = findViewById(R.id.btnEncerrar);
        txtTituloAulaAtual = findViewById(R.id.txtTituloAulaAtual);
        txtTempo = findViewById(R.id.txtTempo);
        progressBarAula = findViewById(R.id.progressBarAula);
    }

    private void configurarEventos() {
        btnReproduzir.setOnClickListener(v -> {
            int selectedId = radioGroupAulas.getCheckedRadioButtonId();
            if (selectedId == -1) {
                Toast.makeText(this, "Selecione uma aula primeiro", Toast.LENGTH_SHORT).show();
                return;
            }

            int audioResId;
            String titulo;

            if (selectedId == R.id.rbAula1) {
                audioResId = R.raw.aula_service;
                titulo = "O que é um Service?";
            } else {
                audioResId = R.raw.aula_notificacoes;
                titulo = "Notificações no Android";
            }

            // Envia Intent para iniciar o Foreground Service
            Intent intent = new Intent(this, AudioService.class);
            intent.setAction(AudioService.ACTION_PLAY);
            intent.putExtra(AudioService.EXTRA_AUDIO_RES, audioResId);
            intent.putExtra(AudioService.EXTRA_TITULO, titulo);

            ContextCompat.startForegroundService(this, intent);

            // Atualiza imediatamente a interface para o modo reprodução
            txtTituloAulaAtual.setText(titulo);
            mostrarTelaReproducao();
            handler.post(atualizadorUI);
        });

        btnEncerrar.setOnClickListener(v -> {
            Intent intent = new Intent(this, AudioService.class);
            intent.setAction(AudioService.ACTION_STOP);
            startService(intent);

            handler.removeCallbacks(atualizadorUI);
            mostrarTelaSelecao();
        });
    }

    private void configurarAtualizadorProgresso() {
        atualizadorUI = new Runnable() {
            @Override
            public void run() {
                if (AudioService.isPlaying) {
                    int atual = AudioService.getPosicaoAtual();
                    int total = AudioService.getDuracaoTotal();

                    if (total > 0) {
                        progressBarAula.setMax(total);
                        progressBarAula.setProgress(atual);
                        txtTempo.setText(String.format(Locale.getDefault(),
                                "%s de %s", formatarTempo(atual), formatarTempo(total)));
                    }
                    // Continua atualizando a cada meio segundo
                    handler.postDelayed(this, 500);
                } else {
                    // Caso o áudio tenha encerrado automaticamente em segundo plano
                    mostrarTelaSelecao();
                }
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Requisito 4: Ao retornar ao app, verifica se há aula em andamento
        if (AudioService.isPlaying) {
            txtTituloAulaAtual.setText(AudioService.tituloAtual);
            mostrarTelaReproducao();
            handler.post(atualizadorUI);
        } else {
            mostrarTelaSelecao();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Pausa apenas a atualização visual enquanto a tela não está visível (o Service continua)
        handler.removeCallbacks(atualizadorUI);
    }

    private void mostrarTelaReproducao() {
        layoutSelecao.setVisibility(View.GONE);
        layoutReproducao.setVisibility(View.VISIBLE);
    }

    private void mostrarTelaSelecao() {
        progressBarAula.setProgress(0);
        txtTempo.setText("00:00 de 00:00");
        layoutReproducao.setVisibility(View.GONE);
        layoutSelecao.setVisibility(View.VISIBLE);
    }

    private String formatarTempo(int milissegundos) {
        int totalSegundos = milissegundos / 1000;
        int minutos = totalSegundos / 60;
        int segundos = totalSegundos % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutos, segundos);
    }
}