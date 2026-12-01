package com.example.reprodutoraulas;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AudioService extends Service {

    public static final String CHANNEL_ID = "CanalAulasAudio";
    public static final int NOTIFICATION_ID = 101;
    public static final String ACTION_PLAY = "ACTION_PLAY";
    public static final String ACTION_STOP = "ACTION_STOP";
    public static final String EXTRA_AUDIO_RES = "EXTRA_AUDIO_RES";
    public static final String EXTRA_TITULO = "EXTRA_TITULO";

    // Variáveis de estado consultadas pela Activity para sincronizar a UI
    public static boolean isPlaying = false;
    public static String tituloAtual = "";
    private static MediaPlayer mediaPlayer;

    @Override
    public void onCreate() {
        super.onCreate();
        criarCanalNotificacao();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_PLAY.equals(action)) {
            // Requisito 1: Toques repetidos mantêm apenas uma reprodução em andamento
            if (isPlaying && mediaPlayer != null && mediaPlayer.isPlaying()) {
                return START_NOT_STICKY;
            }

            int audioResId = intent.getIntExtra(EXTRA_AUDIO_RES, 0);
            String titulo = intent.getStringExtra(EXTRA_TITULO);

            if (audioResId != 0) {
                iniciarReproducao(audioResId, titulo);
            }
        } else if (ACTION_STOP.equals(action)) {
            // Requisito 5: Encerrar manualmente
            encerrarServico();
        }

        return START_NOT_STICKY;
    }

    private void iniciarReproducao(int audioResId, String titulo) {
        liberarMediaPlayer();

        tituloAtual = titulo;
        mediaPlayer = MediaPlayer.create(this, audioResId);

        if (mediaPlayer != null) {
            // Requisito 6: Concluir automaticamente ao término da gravação
            mediaPlayer.setOnCompletionListener(mp -> encerrarServico());

            mediaPlayer.start();
            isPlaying = true;

            Notification notification = criarNotificacao(titulo);
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void encerrarServico() {
        isPlaying = false;
        tituloAtual = "";
        liberarMediaPlayer();

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void liberarMediaPlayer() {
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    // Métodos auxiliares para a Activity ler o progresso real do MediaPlayer
    public static int getPosicaoAtual() {
        if (isPlaying && mediaPlayer != null) {
            return mediaPlayer.getCurrentPosition();
        }
        return 0;
    }

    public static int getDuracaoTotal() {
        if (isPlaying && mediaPlayer != null) {
            return mediaPlayer.getDuration();
        }
        return 0;
    }

    private Notification criarNotificacao(String tituloAula) {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Aulas em áudio")
                .setContentText("Reproduzindo: " + tituloAula)
                .setSmallIcon(R.drawable.ic_headphone) // Seu ícone na barra de notificações
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void criarCanalNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Reprodução de Aulas",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Notificação persistente enquanto a aula está tocando");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        isPlaying = false;
        liberarMediaPlayer();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}