package br.zecnero.miner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

/**
 * Início automático opcional (desligado por padrão): se o usuário
 * ligou "Iniciar ao ligar o celular" em Ajustes e a mineração estava
 * ativa, retoma ao reiniciar o aparelho com a última configuração
 * salva (endereço, núcleos, pool e modo leve lidos pelo serviço).
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        SharedPreferences prefs =
                context.getSharedPreferences(Strings.PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(MinerService.PREF_BOOT_START, false)) return;
        if (!prefs.getBoolean(MinerService.PREF_MINING_ACTIVE, false)) return;
        if (!Config.isValidAddress(prefs.getString("address", null))) return;

        Intent start = new Intent(context, MinerService.class)
                .setAction(MinerService.ACTION_START);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(start);
            } else {
                context.startService(start);
            }
        } catch (Exception ignored) {
            // Android ou o fabricante recusou o início em segundo plano
            // (ForegroundServiceStartNotAllowedException e equivalentes).
            // Não derruba o processo: o usuário abre o app e toca em Minerar.
        }
    }
}
